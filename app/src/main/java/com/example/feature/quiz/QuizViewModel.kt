package com.example.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.feature.beautyprofile.data.remote.BeautyProfileApi
import com.example.feature.beautyprofile.data.remote.StoreBeautyProfileDto
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.repository.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val QUIZ_STEPS = 3
const val ALLERGIES_MAX = 200
private const val PREVIEW_COUNT = 4
private const val AUTO_ADVANCE_MS = 260L

/**
 * The backend keeps skin, hair and lip concerns in one list. A skin quiz shows only the skin ones,
 * most common first; anything else would be asking about eyeliner and split ends.
 */
private val SKIN_CONCERN_IDS = listOf(1, 19, 4, 5, 6, 7, 2, 15, 13, 18, 10, 29, 37, 34)
private val SKIN_TYPE_NAME = Regex("(Dry|Oily|Combination|Normal|Sensitive) Skin", RegexOption.IGNORE_CASE)

data class QuizOptions(
    val skinTypes: List<FilterOption>,
    val concerns: List<FilterOption>,
    val ingredients: List<FilterOption>
)

data class QuizAnswers(
    val skinTypeId: Int? = null,
    val concernIds: Set<Int> = emptySet(),
    val preferredIds: Set<Int> = emptySet(),
    val avoidedIds: Set<Int> = emptySet(),
    val allergies: String = ""
) {
    /** The first two steps need an answer; ingredients are optional. */
    fun canLeave(step: Int): Boolean = when (step) {
        0 -> skinTypeId != null
        1 -> concernIds.isNotEmpty()
        else -> true
    }
}

sealed interface QuizMatches {
    data object Loading : QuizMatches
    data object Failed : QuizMatches

    /** [filters] is what produced [products], so "see all" shows the same set in the catalog. */
    data class Ready(
        val products: List<Product>,
        val total: Int,
        val filters: CatalogFilters,
        /** No product had both the skin type and a concern, so only the concerns were used. */
        val relaxed: Boolean
    ) : QuizMatches
}

data class QuizUiState(
    val options: QuizOptions? = null,
    val loadFailed: Boolean = false,
    val step: Int = 0,
    val answers: QuizAnswers = QuizAnswers(),
    val showResults: Boolean = false,
    val saved: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val matches: QuizMatches = QuizMatches.Loading
)

class QuizViewModel(
    private val productRepository: ProductRepository,
    private val profileApi: BeautyProfileApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var matchJob: Job? = null

    fun loadOptions() {
        if (_uiState.value.options != null) return
        _uiState.update { it.copy(loadFailed = false) }
        viewModelScope.launch {
            // The public filter lists, not /beauty-questionnaire, which guests are refused.
            productRepository.getFilterOptions()
                .onSuccess { all ->
                    val skinTypes = all.skinTypes.filter { SKIN_TYPE_NAME.matches(it.nameEn.trim()) }
                    val byId = all.skinConcerns.associateBy { it.id }
                    val concerns = SKIN_CONCERN_IDS.mapNotNull(byId::get)
                    _uiState.update {
                        it.copy(
                            options = QuizOptions(
                                skinTypes = skinTypes.ifEmpty { all.skinTypes },
                                concerns = concerns.ifEmpty { all.skinConcerns },
                                ingredients = all.activeIngredients
                            )
                        )
                    }
                }
                .onFailure { _uiState.update { it.copy(loadFailed = true) } }
        }
    }

    fun selectSkinType(id: Int) {
        answer { it.copy(skinTypeId = id) }
        // Wait a beat so the choice is seen before the next question.
        viewModelScope.launch {
            delay(AUTO_ADVANCE_MS)
            _uiState.update { if (it.step == 0) it.copy(step = 1) else it }
        }
    }

    fun toggleConcern(id: Int) = answer { it.copy(concernIds = it.concernIds.toggle(id)) }

    /** An ingredient is either wanted or avoided, never both. */
    fun togglePreferred(id: Int) =
        answer { it.copy(preferredIds = it.preferredIds.toggle(id), avoidedIds = it.avoidedIds - id) }

    fun toggleAvoided(id: Int) =
        answer { it.copy(avoidedIds = it.avoidedIds.toggle(id), preferredIds = it.preferredIds - id) }

    fun setAllergies(text: String) = answer { it.copy(allergies = text.take(ALLERGIES_MAX)) }

    fun goToStep(step: Int) =
        _uiState.update { it.copy(step = step.coerceIn(0, QUIZ_STEPS - 1), saveFailed = false) }

    /** Saves the profile for a signed-in shopper, then shows the matching products. */
    fun finish(isLoggedIn: Boolean) {
        val answers = _uiState.value.answers
        val skinTypeId = answers.skinTypeId ?: return goToStep(0)
        if (answers.concernIds.isEmpty()) return goToStep(1)
        if (_uiState.value.saving) return

        if (!isLoggedIn) {
            _uiState.update { it.copy(showResults = true, saved = false) }
            loadMatches()
            return
        }
        _uiState.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            runCatching {
                profileApi.storeProfile(
                    StoreBeautyProfileDto(
                        skinTypeId = skinTypeId,
                        skinConcernIds = answers.concernIds.toList(),
                        allergies = answers.allergies.trim().ifBlank { null },
                        preferredIngredientIds = answers.preferredIds.toList(),
                        avoidedIngredientIds = answers.avoidedIds.toList()
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(saving = false, saved = true, showResults = true) }
                loadMatches()
            }.onFailure {
                _uiState.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }

    fun loadMatches() {
        val state = _uiState.value
        val skinTypeId = state.answers.skinTypeId ?: return
        matchJob?.cancel()
        _uiState.update { it.copy(matches = QuizMatches.Loading) }
        matchJob = viewModelScope.launch {
            val both = CatalogFilters(skinTypeIds = setOf(skinTypeId), concernIds = state.answers.concernIds)
            // A saved profile also ranks by ingredients; try that first, then plainer matches.
            val attempts = buildList {
                if (state.saved) add(both.copy(recommended = true))
                add(both)
                add(both.copy(skinTypeIds = emptySet()))
            }
            var result: QuizMatches = QuizMatches.Failed
            for (filters in attempts) {
                val page = productRepository.getProducts(filters.toQuery(1, PREVIEW_COUNT, null)).getOrNull()
                if (page == null) {
                    result = QuizMatches.Failed
                    break
                }
                result = QuizMatches.Ready(page.products, page.total, filters, relaxed = filters.skinTypeIds.isEmpty())
                if (page.total > 0) break
            }
            _uiState.update { it.copy(matches = result) }
        }
    }

    fun retake() {
        matchJob?.cancel()
        _uiState.update { QuizUiState(options = it.options) }
    }

    private fun answer(change: (QuizAnswers) -> QuizAnswers) =
        _uiState.update { it.copy(answers = change(it.answers), saveFailed = false) }

    private fun Set<Int>.toggle(id: Int) = if (id in this) this - id else this + id

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                QuizViewModel(app.container.productRepository, app.container.beautyProfileApi)
            }
        }
    }
}

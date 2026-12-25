package com.example.feature.quiz

import com.example.core.Telemetry
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.session.SessionManager
import com.example.feature.beautyprofile.data.remote.BeautyProfileApi
import com.example.feature.beautyprofile.data.remote.StoreBeautyProfileDto
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.repository.ProductRepository
import com.example.feature.routine.data.RoutineRepository
import com.example.feature.routine.domain.RoutineSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val QUIZ_STEPS = 3
const val ALLERGIES_MAX = 200
private const val PREVIEW_COUNT = 4
private const val ROUTINE_PREVIEW_COUNT = 3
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
    /** Enough to match products: a skin type and at least one concern. */
    fun isComplete(): Boolean = skinTypeId != null && concernIds.isNotEmpty()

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
    val matches: QuizMatches = QuizMatches.Loading,
    /** Routines that suit the answers; empty while loading, when none fit, or when the request fails. */
    val routines: List<RoutineSummary> = emptyList()
)

class QuizViewModel(
    private val productRepository: ProductRepository,
    private val profileApi: BeautyProfileApi,
    private val routineRepository: RoutineRepository,
    private val draftStore: QuizDraftStore,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(restoreDraft())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var matchJob: Job? = null
    private var advanceJob: Job? = null

    init {
        if (_uiState.value.showResults) loadMatches()
        // A guest's finished quiz waits on the phone; the moment they sign in or register it goes
        // to their account (and again on the next launch, if the first try failed).
        viewModelScope.launch {
            sessionManager.authState.map { it.isLoggedIn }.distinctUntilChanged().collect { loggedIn ->
                val state = _uiState.value
                if (loggedIn && state.showResults && !state.saved && state.answers.isComplete()) finish()
            }
        }
    }

    /** The answers a guest left on the phone, if any: a finished quiz reopens on its results. */
    private fun restoreDraft(): QuizUiState {
        val draft = draftStore.read() ?: return QuizUiState()
        return QuizUiState(answers = draft.answers, step = draft.step, showResults = draft.finished)
    }

    private fun persistDraft() {
        val state = _uiState.value
        draftStore.write(QuizDraft(state.answers, state.step, finished = state.showResults))
    }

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
                .onFailure { err ->
                    Telemetry.captureError(err, "quiz_load")
                    _uiState.update { it.copy(loadFailed = true) }
                }
        }
    }

    fun selectSkinType(id: Int) {
        answer { it.copy(skinTypeId = id) }
        // Wait a beat so the choice is seen before the next question.
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            delay(AUTO_ADVANCE_MS)
            _uiState.update { if (it.step == 0) it.copy(step = 1) else it }
            persistDraft()
        }
    }

    fun toggleConcern(id: Int) = answer { it.copy(concernIds = it.concernIds.toggle(id)) }

    /** An ingredient is either wanted or avoided, never both. */
    fun togglePreferred(id: Int) =
        answer { it.copy(preferredIds = it.preferredIds.toggle(id), avoidedIds = it.avoidedIds - id) }

    fun toggleAvoided(id: Int) =
        answer { it.copy(avoidedIds = it.avoidedIds.toggle(id), preferredIds = it.preferredIds - id) }

    fun setAllergies(text: String) = answer { it.copy(allergies = text.take(ALLERGIES_MAX)) }

    fun goToStep(step: Int) {
        _uiState.update { it.copy(step = step.coerceIn(0, QUIZ_STEPS - 1), saveFailed = false) }
        persistDraft()
    }

    /**
     * Shows the matching products. A signed-in shopper's answers are saved to their profile first;
     * a guest's stay on the phone until they sign in.
     */
    fun finish() {
        val answers = _uiState.value.answers
        val skinTypeId = answers.skinTypeId ?: return goToStep(0)
        if (answers.concernIds.isEmpty()) return goToStep(1)
        if (_uiState.value.saving) return

        if (!sessionManager.isLoggedIn) {
            _uiState.update { it.copy(showResults = true, saved = false) }
            persistDraft()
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
                // The account has the answers now; nothing is left to wait on.
                draftStore.clear()
                loadMatches()
            }.onFailure {
                Telemetry.captureError(it, "quiz_save")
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
        // Routines are a bonus under the products: a failure just leaves them out.
        viewModelScope.launch {
            val routines = routineRepository.list(
                target = RoutineSummary.TARGET_SKIN,
                skinTypeIds = setOf(skinTypeId),
                skinConcernIds = state.answers.concernIds,
                limit = ROUTINE_PREVIEW_COUNT
            ).getOrDefault(emptyList())
            _uiState.update { it.copy(routines = routines) }
        }
    }

    fun retake() {
        matchJob?.cancel()
        advanceJob?.cancel()
        draftStore.clear()
        _uiState.update { QuizUiState(options = it.options) }
    }

    /** Forgets everything, e.g. when the shopper signs out of the phone. */
    fun reset() = retake()

    private fun answer(change: (QuizAnswers) -> QuizAnswers) {
        _uiState.update { it.copy(answers = change(it.answers), saveFailed = false) }
        persistDraft()
    }

    private fun Set<Int>.toggle(id: Int) = if (id in this) this - id else this + id

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                QuizViewModel(
                    productRepository = app.container.productRepository,
                    profileApi = app.container.beautyProfileApi,
                    routineRepository = app.container.routineRepository,
                    draftStore = app.container.quizDraftStore,
                    sessionManager = app.container.sessionManager
                )
            }
        }
    }
}

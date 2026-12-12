package com.example.feature.beautyprofile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.feature.beautyprofile.domain.model.BeautyProfile
import com.example.feature.beautyprofile.domain.usecase.GetBeautyProfileUseCase
import com.example.feature.beautyprofile.domain.usecase.SaveBeautyProfileUseCase
import com.example.feature.beautyprofile.domain.usecase.SyncBeautyProfileUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class BeautyProfileUiState(
    val profile: BeautyProfile = BeautyProfile(),
    val isSaved: Boolean = false
)

class BeautyProfileViewModel(
    private val getBeautyProfileUseCase: GetBeautyProfileUseCase,
    private val saveBeautyProfileUseCase: SaveBeautyProfileUseCase,
    private val syncBeautyProfileUseCase: SyncBeautyProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BeautyProfileUiState())
    val uiState: StateFlow<BeautyProfileUiState> = _uiState.asStateFlow()

    init {
        // Pull any server-side profile into the local cache before observing it.
        viewModelScope.launch { syncBeautyProfileUseCase() }
        viewModelScope.launch {
            getBeautyProfileUseCase().collectLatest { profile ->
                _uiState.value = _uiState.value.copy(profile = profile)
            }
        }
    }

    fun updateSkinType(skinType: String) {
        val current = _uiState.value.profile
        _uiState.value = _uiState.value.copy(
            profile = current.copy(skinType = skinType),
            isSaved = false
        )
    }

    fun toggleConcern(concern: String) {
        val currentProfile = _uiState.value.profile
        val currentConcerns = currentProfile.concerns.toMutableList()
        if (currentConcerns.contains(concern)) {
            currentConcerns.remove(concern)
        } else {
            currentConcerns.add(concern)
        }
        _uiState.value = _uiState.value.copy(
            profile = currentProfile.copy(concerns = currentConcerns),
            isSaved = false
        )
    }

    fun toggleIngredient(ingredient: String) {
        val currentProfile = _uiState.value.profile
        val currentIngredients = currentProfile.favoriteIngredients.toMutableList()
        if (currentIngredients.contains(ingredient)) {
            currentIngredients.remove(ingredient)
        } else {
            currentIngredients.add(ingredient)
        }
        _uiState.value = _uiState.value.copy(
            profile = currentProfile.copy(favoriteIngredients = currentIngredients),
            isSaved = false
        )
    }

    fun saveProfile() {
        viewModelScope.launch {
            saveBeautyProfileUseCase(_uiState.value.profile)
            _uiState.value = _uiState.value.copy(isSaved = true)
        }
    }

    fun resetSaved() {
        _uiState.value = _uiState.value.copy(isSaved = false)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                BeautyProfileViewModel(
                    getBeautyProfileUseCase = application.container.getBeautyProfileUseCase,
                    saveBeautyProfileUseCase = application.container.saveBeautyProfileUseCase,
                    syncBeautyProfileUseCase = application.container.syncBeautyProfileUseCase
                )
            }
        }
    }
}

package com.example.feature.routine.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.feature.routine.data.RoutineRepository
import com.example.feature.routine.domain.RoutineDetail
import com.example.feature.routine.domain.RoutineSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class RoutineListState(
    /** "skin", "hair", or null for every routine. */
    val target: String? = null,
    val routines: List<RoutineSummary> = emptyList(),
    val isLoading: Boolean = true,
    val failed: Boolean = false
)

sealed interface RoutineDetailState {
    data object Loading : RoutineDetailState
    data object Failed : RoutineDetailState
    data object NotFound : RoutineDetailState
    data class Ready(val routine: RoutineDetail) : RoutineDetailState
}

class RoutineViewModel(private val repository: RoutineRepository) : ViewModel() {

    private val _list = MutableStateFlow(RoutineListState())
    val list: StateFlow<RoutineListState> = _list.asStateFlow()

    private val _detail = MutableStateFlow<RoutineDetailState>(RoutineDetailState.Loading)
    val detail: StateFlow<RoutineDetailState> = _detail.asStateFlow()

    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var loadedTarget: String? = NOT_LOADED

    /** Loads the list the first time, or again for another [target]. */
    fun loadList(target: String? = _list.value.target, force: Boolean = false) {
        if (!force && target == loadedTarget && !_list.value.failed) return
        loadedTarget = target
        listJob?.cancel()
        _list.update { it.copy(target = target, isLoading = true, failed = false) }
        listJob = viewModelScope.launch {
            repository.list(target = target)
                .onSuccess { routines -> _list.update { it.copy(routines = routines, isLoading = false) } }
                .onFailure { _list.update { it.copy(isLoading = false, failed = true) } }
        }
    }

    fun selectTarget(target: String?) = loadList(target)

    fun openDetail(slug: String) {
        detailJob?.cancel()
        _detail.value = RoutineDetailState.Loading
        detailJob = viewModelScope.launch {
            _detail.value = repository.details(slug).fold(
                onSuccess = { RoutineDetailState.Ready(it) },
                onFailure = { if (it is HttpException && it.code() == 404) RoutineDetailState.NotFound else RoutineDetailState.Failed }
            )
        }
    }

    companion object {
        /** Not a real target, so the first load always runs. */
        private const val NOT_LOADED = "\u0000"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                RoutineViewModel(app.container.routineRepository)
            }
        }
    }
}

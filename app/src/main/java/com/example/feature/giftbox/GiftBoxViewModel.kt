package com.example.feature.giftbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.Telemetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GiftBoxState(
    val boxes: List<GiftBox> = emptyList(),
    val meta: BoxMeta = BoxMeta(),
    val isLoading: Boolean = true,
    val failed: Boolean = false
)

/** The boxes on sale. The home page uses it to decide whether to mention gifts at all. */
class GiftBoxViewModel(private val api: BoxApi) : ViewModel() {

    private val _state = MutableStateFlow(GiftBoxState())
    val state: StateFlow<GiftBoxState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = true, failed = false) }
        viewModelScope.launch {
            try {
                val response = api.getBoxes()
                _state.value = GiftBoxState(response.data, response.meta, isLoading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Telemetry.captureError(e, "gift_boxes")
                _state.update { it.copy(isLoading = false, failed = true) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                GiftBoxViewModel(app.container.boxApi)
            }
        }
    }
}

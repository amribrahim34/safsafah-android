package com.example.feature.giftwheel

import com.example.core.Telemetry
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.AppLanguage
import com.example.core.network.toUserMessage
import com.example.core.session.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GiftWheelUiState(
    val prizes: List<WheelPrizeDto> = emptyList(),
    val isOpen: Boolean = false,
    val isSubmitting: Boolean = false,
    val result: SpinResultDto? = null,
    val message: String? = null,
    val error: String? = null
) {
    /** Hidden until the server has the wheel and an admin left it switched on. */
    val isAvailable: Boolean get() = prizes.isNotEmpty()
}

class GiftWheelViewModel(
    private val api: GiftWheelApi,
    private val codeStore: WonCodeStore,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(GiftWheelUiState())
    val uiState: StateFlow<GiftWheelUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            runCatching { api.prizes() }.onSuccess { response ->
                val prizes = if (response.meta?.enabled == true) response.data else emptyList()
                _uiState.update { it.copy(prizes = prizes) }
            }
        }
    }

    /** False when the signed-in account already has a real email. */
    fun needsEmail(): Boolean {
        val email = sessionManager.authState.value.user?.email.orEmpty()
        return email.isBlank() || email.endsWith("@guest.safsafah.com")
    }

    fun open() = _uiState.update { it.copy(isOpen = true, error = null) }

    fun close() = _uiState.update { it.copy(isOpen = false, result = null, message = null, error = null) }

    fun spin(email: String, mobile: String) {
        if (_uiState.value.isSubmitting) return
        if (needsEmail() && !email.contains("@")) {
            _uiState.update {
                it.copy(error = AppLanguage.text("اكتبي بريدك الإلكتروني عشان تلفي العجلة.", "Enter your email to spin."))
            }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            runCatching {
                api.spin(SpinRequestDto(email = email.trim().ifBlank { null }, mobile = mobile.trim().ifBlank { null }))
            }.onSuccess { response ->
                response.data.code?.let { codeStore.code = it }
                // Don't keep offering a code at checkout that no longer works.
                if (response.data.codeStatus == "used" || response.data.codeStatus == "expired") codeStore.code = null
                _uiState.update { it.copy(isSubmitting = false, result = response.data, message = response.message) }
            }.onFailure { err ->
                Telemetry.captureError(err, "gift_wheel")
                _uiState.update { it.copy(isSubmitting = false, error = err.toUserMessage()) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                GiftWheelViewModel(app.container.giftWheelApi, app.container.wonCodeStore, app.container.sessionManager)
            }
        }
    }
}

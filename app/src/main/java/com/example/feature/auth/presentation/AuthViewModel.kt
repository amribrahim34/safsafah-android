package com.example.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.network.toUserMessage
import com.example.core.session.AuthState
import com.example.core.session.SessionManager
import com.example.feature.auth.domain.usecase.LoginUseCase
import com.example.feature.auth.domain.usecase.LogoutUseCase
import com.example.feature.auth.domain.usecase.RegisterUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AuthMode { LOGIN, REGISTER }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val justAuthenticated: Boolean = false
)

class AuthViewModel(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val logoutUseCase: LogoutUseCase,
    sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /** Session state, observed by the UI to decide whether to show auth or app content. */
    val authState: StateFlow<AuthState> = sessionManager.authState

    fun switchMode(mode: AuthMode) {
        _uiState.value = _uiState.value.copy(mode = mode, error = null)
    }

    fun login(identifier: String, password: String) {
        if (!validateLogin(identifier, password)) return
        submit { loginUseCase(identifier, password) }
    }

    fun register(name: String, email: String, phone: String, password: String) {
        if (!validateRegister(name, email, phone, password)) return
        submit { registerUseCase(name, email, phone, password) }
    }

    fun logout() {
        logoutUseCase()
        _uiState.value = AuthUiState()
    }

    fun consumeAuthenticatedEvent() {
        _uiState.value = _uiState.value.copy(justAuthenticated = false)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private fun submit(block: suspend () -> Result<*>) {
        _uiState.value = _uiState.value.copy(isSubmitting = true, error = null)
        viewModelScope.launch {
            block()
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        justAuthenticated = true,
                        error = null
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        error = err.toUserMessage()
                    )
                }
        }
    }

    private fun validateLogin(identifier: String, password: String): Boolean {
        val message = when {
            identifier.isBlank() -> "Please enter your email or mobile number."
            password.isBlank() -> "Please enter your password."
            else -> null
        }
        if (message != null) _uiState.value = _uiState.value.copy(error = message)
        return message == null
    }

    private fun validateRegister(
        name: String,
        email: String,
        phone: String,
        password: String
    ): Boolean {
        val message = when {
            name.isBlank() -> "Please enter your name."
            !email.contains("@") -> "Please enter a valid email address."
            phone.isBlank() -> "Please enter your mobile number."
            password.length < 6 -> "Password must be at least 6 characters."
            else -> null
        }
        if (message != null) _uiState.value = _uiState.value.copy(error = message)
        return message == null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                AuthViewModel(
                    loginUseCase = app.container.loginUseCase,
                    registerUseCase = app.container.registerUseCase,
                    logoutUseCase = app.container.logoutUseCase,
                    sessionManager = app.container.sessionManager
                )
            }
        }
    }
}

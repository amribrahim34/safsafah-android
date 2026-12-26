package com.example.feature.auth.domain.usecase

import com.example.core.session.AuthUser
import com.example.feature.auth.domain.repository.AuthRepository

class LoginUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(identifier: String, password: String): Result<AuthUser> =
        repository.login(identifier, password)
}

class RegisterUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(
        name: String,
        email: String,
        phone: String,
        password: String
    ): Result<AuthUser> = repository.register(name, email, phone, password)
}

class LogoutUseCase(private val repository: AuthRepository) {
    operator fun invoke() = repository.logout()

    suspend fun deleteAccount(): Result<Unit> = repository.deleteAccount()
}

class GoogleLoginUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(idToken: String): Result<Boolean> = repository.loginWithGoogle(idToken)
    suspend fun isAvailable(): Boolean = repository.isGoogleSignInAvailable()
}

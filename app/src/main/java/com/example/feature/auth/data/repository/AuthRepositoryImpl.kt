package com.example.feature.auth.data.repository

import com.example.core.Telemetry
import com.example.core.session.AuthUser
import com.example.core.session.SessionManager
import com.example.feature.auth.data.remote.AuthApi
import com.example.feature.auth.data.remote.GoogleLoginRequestDto
import com.example.feature.auth.data.remote.LoginRequestDto
import com.example.feature.auth.data.remote.RegisterRequestDto
import com.example.feature.auth.domain.repository.AuthRepository

class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager
) : AuthRepository {

    override suspend fun login(identifier: String, password: String): Result<AuthUser> =
        runCatching {
            val request = if (identifier.looksLikeEmail()) {
                LoginRequestDto(email = identifier.trim(), password = password)
            } else {
                LoginRequestDto(mobile = identifier.trim(), password = password)
            }
            val response = authApi.login(request)
            val user = response.user.toDomain()
            sessionManager.saveSession(response.token, user)
            user
        }.onFailure { Telemetry.captureError(it, "login") }

    override suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String
    ): Result<AuthUser> = runCatching {
        val response = authApi.register(
            RegisterRequestDto(
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                password = password
            )
        )
        val user = response.user.toDomain()
        sessionManager.saveSession(response.token, user)
        user
    }.onFailure { Telemetry.captureError(it, "register") }

    override suspend fun loginWithGoogle(idToken: String): Result<Boolean> = runCatching {
        val response = authApi.google(GoogleLoginRequestDto(idToken))
        sessionManager.saveSession(response.token, response.user.toDomain())
        response.isNewUser
    }.onFailure { Telemetry.captureError(it, "google_login") }

    override suspend fun isGoogleSignInAvailable(): Boolean = runCatching {
        authApi.probeGoogle(emptyMap()).code() == 422
    }.getOrDefault(false)

    override suspend fun deleteAccount(): Result<Unit> = runCatching {
        val response = authApi.deleteAccount()
        if (!response.isSuccessful) throw retrofit2.HttpException(response)
        sessionManager.clear()
    }.onFailure { Telemetry.captureError(it, "delete_account") }

    override fun logout() {
        sessionManager.clear()
    }

    private fun String.looksLikeEmail(): Boolean = contains("@")
}

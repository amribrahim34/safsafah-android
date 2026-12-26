package com.example.feature.auth.domain.repository

import com.example.core.session.AuthUser

interface AuthRepository {
    /** Logs in with email-or-mobile + password, persisting the session on success. */
    suspend fun login(identifier: String, password: String): Result<AuthUser>

    /** Registers a new account and persists the session on success. */
    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String
    ): Result<AuthUser>

    /** Signs in or up with a Google ID token. The value says whether the account is new. */
    suspend fun loginWithGoogle(idToken: String): Result<Boolean>

    /** Whether the server has Google sign-in. */
    suspend fun isGoogleSignInAvailable(): Boolean

    /** Deletes the account on the server, then clears the local session. */
    suspend fun deleteAccount(): Result<Unit>

    /** Clears the local session. */
    fun logout()
}

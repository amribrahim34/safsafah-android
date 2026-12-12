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

    /** Clears the local session. */
    fun logout()
}

package com.example.core.session

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for the authenticated session.
 *
 * Persists the Sanctum bearer token and a lightweight snapshot of the signed-in
 * user in [android.content.SharedPreferences], and exposes the current
 * authentication state as a [StateFlow] so the UI can react to login/logout.
 */
class SessionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _authState = MutableStateFlow(readSnapshot())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    /** Current bearer token, or null when signed out. Read synchronously by the interceptor. */
    val token: String? get() = _authState.value.token

    val isLoggedIn: Boolean get() = _authState.value.token != null

    fun saveSession(token: String, user: AuthUser) {
        prefs.edit {
            putString(KEY_TOKEN, token)
            putInt(KEY_USER_ID, user.id)
            putString(KEY_USER_NAME, user.name)
            putString(KEY_USER_EMAIL, user.email)
            putString(KEY_USER_MOBILE, user.mobile)
            putInt(KEY_USER_POINTS, user.points)
        }
        _authState.value = AuthState(token = token, user = user)
    }

    fun clear() {
        prefs.edit { clear() }
        _authState.value = AuthState()
    }

    private fun readSnapshot(): AuthState {
        val token = prefs.getString(KEY_TOKEN, null) ?: return AuthState()
        val user = AuthUser(
            id = prefs.getInt(KEY_USER_ID, 0),
            name = prefs.getString(KEY_USER_NAME, "").orEmpty(),
            email = prefs.getString(KEY_USER_EMAIL, "").orEmpty(),
            mobile = prefs.getString(KEY_USER_MOBILE, "").orEmpty(),
            points = prefs.getInt(KEY_USER_POINTS, 0)
        )
        return AuthState(token = token, user = user)
    }

    private companion object {
        const val PREFS_NAME = "safsafah_session"
        const val KEY_TOKEN = "token"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_EMAIL = "user_email"
        const val KEY_USER_MOBILE = "user_mobile"
        const val KEY_USER_POINTS = "user_points"
    }
}

data class AuthState(
    val token: String? = null,
    val user: AuthUser? = null
) {
    val isLoggedIn: Boolean get() = token != null
}

data class AuthUser(
    val id: Int,
    val name: String,
    val email: String,
    val mobile: String,
    val points: Int = 0
)

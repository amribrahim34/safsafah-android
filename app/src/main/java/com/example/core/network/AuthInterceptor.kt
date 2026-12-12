package com.example.core.network

import com.example.core.AppLanguage
import com.example.core.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the standard JSON headers and, when a session is active, the Sanctum
 * bearer token to every outgoing request. A rejected token ends the session.
 */
class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("Accept-Language", AppLanguage.code)

        val token = sessionManager.token
        token?.let { builder.header("Authorization", "Bearer $it") }

        val response = chain.proceed(builder.build())
        if (response.code == 401 && token != null && sessionManager.token == token) {
            sessionManager.clear()
        }
        return response
    }
}

package com.example.core.network

import com.example.core.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the standard JSON headers and, when a session is active, the Sanctum
 * bearer token to every outgoing request.
 */
class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .header("Accept", "application/json")

        sessionManager.token?.let { token ->
            builder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(builder.build())
    }
}

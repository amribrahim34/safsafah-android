package com.example.core.network

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        
        // Add Authorization header if a token is present (e.g. for user accounts in the future)
        // For guest checkout, we can just proceed.
        val builder = originalRequest.newBuilder()
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
        
        return chain.proceed(builder.build())
    }
}

package com.example.core.network

import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

/**
 * Extracts a human-readable message from a thrown API error.
 *
 * Laravel returns `{ "message": "...", "errors": { field: [..] } }` for
 * validation/business failures; we surface the most specific message available.
 */
fun Throwable.toUserMessage(fallback: String = "Something went wrong. Please try again."): String {
    return when (this) {
        is HttpException -> parseHttpError(this) ?: fallback
        is IOException -> "Network error. Check your connection and try again."
        else -> localizedMessage ?: fallback
    }
}

private fun parseHttpError(exception: HttpException): String? {
    val raw = runCatching { exception.response()?.errorBody()?.string() }.getOrNull()
    if (raw.isNullOrBlank()) return null
    return runCatching {
        val json = JSONObject(raw)
        json.optJSONObject("errors")?.let { errors ->
            val firstField = errors.keys().asSequence().firstOrNull()
            if (firstField != null) {
                val arr = errors.optJSONArray(firstField)
                if (arr != null && arr.length() > 0) return@runCatching arr.getString(0)
            }
        }
        json.optString("message").takeIf { it.isNotBlank() }
    }.getOrNull()
}

package com.example.core.network

import com.example.core.AppLanguage
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

/**
 * Extracts a human-readable message from a thrown API error.
 *
 * Laravel returns `{ "message": "...", "errors": { field: [..] } }` for
 * validation/business failures; we surface the most specific message available.
 */
fun Throwable.toUserMessage(
    fallback: String = AppLanguage.text("حدث خطأ، حاولي مرة أخرى.", "Something went wrong. Please try again.")
): String {
    return when (this) {
        // 5xx bodies hold server internals, never show them to the shopper.
        is HttpException -> if (code() >= 500) fallback else parseHttpError(this) ?: fallback
        is IOException -> AppLanguage.text(
            "تعذّر الاتصال. تأكدي من الإنترنت وحاولي مرة أخرى.",
            "Network error. Check your connection and try again."
        )
        else -> fallback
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

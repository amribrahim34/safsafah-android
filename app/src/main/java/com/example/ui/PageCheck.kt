package com.example.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Whether a website page is live, so the app never links to a 404. */
suspend fun pageExists(url: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        OkHttpClient().newCall(Request.Builder().url(url).head().build()).execute().use { it.isSuccessful }
    }.getOrDefault(false)
}

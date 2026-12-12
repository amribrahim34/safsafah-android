package com.example.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** The in-app language. Arabic is the default, like the website, and the choice is remembered. */
object AppLanguage {
    private const val PREFS = "safsafah_settings"
    private const val KEY_ARABIC = "arabic"

    private var save: (Boolean) -> Unit = {}
    private var state by mutableStateOf(true)

    var isArabic: Boolean
        get() = state
        set(value) {
            state = value
            save(value)
        }

    val code: String get() = if (isArabic) "ar" else "en"

    fun text(ar: String, en: String): String = if (isArabic) ar else en

    /** Restores the saved choice. Must run before the first composition. */
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        state = prefs.getBoolean(KEY_ARABIC, true)
        save = { value -> prefs.edit { putBoolean(KEY_ARABIC, value) } }
    }
}

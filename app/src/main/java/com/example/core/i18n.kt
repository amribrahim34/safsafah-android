package com.example.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The in-app language. Arabic is the default, like the website. */
object AppLanguage {
    var isArabic: Boolean by mutableStateOf(true)

    val code: String get() = if (isArabic) "ar" else "en"

    fun text(ar: String, en: String): String = if (isArabic) ar else en
}

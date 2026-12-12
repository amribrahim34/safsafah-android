package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.core.AppLanguage
import java.util.Locale

/** Makes string resources and layout direction follow the in-app language, not the phone's. */
@Composable
fun Localized(content: @Composable () -> Unit) {
    val base = LocalContext.current
    val code = AppLanguage.code
    val localized = remember(base, code) {
        val config = Configuration(base.resources.configuration).apply { setLocale(Locale(code)) }
        val resources = base.createConfigurationContext(config).resources
        object : ContextWrapper(base) {
            override fun getResources(): Resources = resources
        }
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
        LocalLayoutDirection provides if (AppLanguage.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content
    )
}

/** The Activity behind a (possibly wrapped) context, for APIs that need one. */
fun Context.findActivity(): Context {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return this
}

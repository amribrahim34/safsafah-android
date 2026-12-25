package com.example.feature.onboarding

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Whether to show the onboarding pages: once, and only to someone who has just installed the app. */
class OnboardingStore(private val prefs: SharedPreferences, private val isNewInstall: Boolean) {

    constructor(context: Context) : this(
        context.getSharedPreferences("safsafah_settings", Context.MODE_PRIVATE),
        context.packageManager.getPackageInfo(context.packageName, 0)
            .let { it.firstInstallTime == it.lastUpdateTime }
    )

    /** The first answer is kept, so updating before finishing onboarding does not lose it. */
    fun isDue(): Boolean {
        if (!prefs.contains(KEY_DUE)) prefs.edit { putBoolean(KEY_DUE, isNewInstall) }
        return prefs.getBoolean(KEY_DUE, false)
    }

    fun markSeen() = prefs.edit { putBoolean(KEY_DUE, false) }

    private companion object {
        const val KEY_DUE = "onboarding_due"
    }
}

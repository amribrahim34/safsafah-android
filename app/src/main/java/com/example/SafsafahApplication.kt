package com.example

import android.app.Application
import com.example.core.Analytics
import com.example.core.AppLanguage
import com.example.di.AppContainer

class SafsafahApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        // Create the language state now: first touching it during composition crashes Compose.
        AppLanguage.isArabic = true
        Analytics.init(this)
        container = AppContainer(this)
    }
}

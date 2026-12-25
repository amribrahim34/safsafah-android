package com.example.core

import com.google.firebase.crashlytics.FirebaseCrashlytics
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.core.content.edit
import com.example.core.session.AuthState
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.posthog.PostHog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Google Analytics for Firebase. Without app/google-services.json events are only logged. */
private class FirebaseSink(private val firebase: FirebaseAnalytics?) : AnalyticsSink {
    override fun event(name: String, params: Map<String, Any>) {
        Log.d("Analytics", name)
        firebase?.logEvent(name, params.toBundle())
    }

    override fun screen(name: String) = event(
        FirebaseAnalytics.Event.SCREEN_VIEW,
        mapOf(FirebaseAnalytics.Param.SCREEN_NAME to name, FirebaseAnalytics.Param.SCREEN_CLASS to "MainActivity")
    )

    override fun user(id: String?) {
        firebase?.setUserId(id)
    }

    private fun Map<*, *>.toBundle(): Bundle = Bundle().also { bundle ->
        forEach { (key, value) ->
            val name = key as String
            when (value) {
                is String -> bundle.putString(name, value)
                is Int -> bundle.putLong(name, value.toLong())
                is Double -> bundle.putDouble(name, value)
                is List<*> -> bundle.putParcelableArray(name, value.map { (it as Map<*, *>).toBundle() }.toTypedArray())
            }
        }
    }
}

/** Crashlytics only learns whose crash it was: the account id, nothing else. */
private class CrashlyticsSink(private val crashlytics: FirebaseCrashlytics?) : AnalyticsSink {
    override fun event(name: String, params: Map<String, Any>) = Unit
    override fun screen(name: String) = Unit
    override fun user(id: String?) {
        crashlytics?.setUserId(id.orEmpty())
    }
}

/** PostHog. Set up only in release builds (see [Telemetry]); elsewhere these calls do nothing. */
private class PostHogSink : AnalyticsSink {
    private var identified = false

    override fun event(name: String, params: Map<String, Any>) = PostHog.capture(name, properties = params)

    override fun screen(name: String) = PostHog.screen(name)

    override fun user(id: String?) {
        if (id != null) {
            PostHog.identify(id)
        } else if (identified) {
            // Only after a sign-out: resetting on every guest start would make each launch a new person.
            PostHog.reset()
        }
        identified = id != null
    }
}

/**
 * Connects the tracker to Firebase and PostHog, and keeps the user id in step with the session,
 * so every way in (password, Google, sign-up, a restored session) and every way out (log out,
 * expired token) is covered. Call after [Telemetry.init].
 */
fun startAnalytics(app: Application, authState: Flow<AuthState>) {
    val firebase = runCatching { FirebaseAnalytics.getInstance(app) }.getOrNull()
        .takeIf { FirebaseApp.getApps(app).isNotEmpty() }
    val sentOrders = app.getSharedPreferences("safsafah_analytics", Context.MODE_PRIVATE)
    val crashlytics = runCatching { FirebaseCrashlytics.getInstance() }.getOrNull()
    AnalyticsTracker.start(listOf(FirebaseSink(firebase), CrashlyticsSink(crashlytics), PostHogSink())) { orderId ->
        !sentOrders.getBoolean("purchase_$orderId", false)
            .also { sentOrders.edit { putBoolean("purchase_$orderId", true) } }
    }
    CoroutineScope(Dispatchers.Main.immediate).launch {
        authState.map { state -> state.user?.id?.takeIf { state.isLoggedIn && it > 0 }?.toString() }
            .distinctUntilChanged()
            .collect(AnalyticsTracker::setUser)
    }
}

package com.example.core

import android.app.Application
import com.example.BuildConfig
import com.example.core.session.AuthState
import com.posthog.PostHog
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig
import com.squareup.moshi.JsonEncodingException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * PostHog error tracking and session replay. Only release builds with a token set it up; every
 * other call to the SDK is then a no-op.
 */
object Telemetry {

    fun init(app: Application, authState: Flow<AuthState>) {
        if (BuildConfig.BUILD_TYPE != "release" || BuildConfig.POSTHOG_TOKEN.isBlank()) return

        val config = PostHogAndroidConfig(BuildConfig.POSTHOG_TOKEN, host = BuildConfig.POSTHOG_HOST).apply {
            errorTrackingConfig.autoCapture = true
            sessionReplay = true
            sessionReplayConfig.maskAllTextInputs = true
            sessionReplayConfig.maskAllImages = false
            sessionReplayConfig.captureLogcat = false
            // One activity, so automatic screen views would all be "MainActivity"; MainScreen reports them.
            captureScreenViews = false
        }
        PostHogAndroid.setup(app, config)

        // Follows the session, so every way in (password, Google, sign-up, a restored session) and
        // every way out (log out, expired token) is covered.
        CoroutineScope(Dispatchers.Main.immediate).launch {
            var identified = false
            authState.map { state -> state.user?.id?.takeIf { state.isLoggedIn && it > 0 } }
                .distinctUntilChanged()
                .collect { id ->
                    if (id != null) {
                        PostHog.identify(id.toString())
                    } else if (identified) {
                        PostHog.reset()
                    }
                    identified = id != null
                }
        }
    }

    /**
     * Reports a caught error that points at a bug or a broken server. Being offline, cancelling, and
     * answers like "wrong password" or "invalid code" (4xx) are normal and are not reported.
     */
    fun captureError(error: Throwable, area: String) {
        if (error is CancellationException) return
        if (error is IOException && error !is JsonEncodingException) return
        if (error is HttpException && error.code() < 500) return
        PostHog.captureException(error, mapOf("area" to area))
    }
}

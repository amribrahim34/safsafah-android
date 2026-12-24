package com.example.core.push

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.core.AppLanguage
import com.example.core.session.SessionManager
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the backend's record of this device current: sends the FCM token on app start, when FCM
 * rotates it, when the shopper signs in or out (the bearer token decides whose device it is) and
 * when the language changes. The backend handles every topic subscription from there.
 */
class PushRegistrar(
    private val context: Context,
    private val sessionManager: SessionManager,
    private val deviceApi: DeviceApi
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    @Volatile private var fcmToken: String? = null

    /** This device's FCM token, once Firebase has given one. */
    val currentToken: String? get() = fcmToken

    /** What was last sent successfully in this process, so repeats are skipped. */
    private var lastSent: Triple<String, String?, String>? = null

    private val enabled: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    fun start() {
        if (!enabled) {
            Log.i(TAG, "Firebase is not set up (no google-services.json), so push is off.")
            return
        }
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token -> onNewToken(token) }
            .addOnFailureListener { Log.w(TAG, "Couldn't get the FCM token", it) }

        // Signing in or out changes who the device belongs to; the first value is covered above.
        scope.launch {
            sessionManager.authState
                .map { it.token }
                .distinctUntilChanged()
                .drop(1)
                .collect { sync() }
        }
        AppLanguage.onChange { scope.launch { sync() } }
    }

    fun onNewToken(token: String) {
        fcmToken = token
        scope.launch { sync() }
    }

    private suspend fun sync() {
        mutex.withLock {
            val token = fcmToken ?: return
            val key = Triple(token, sessionManager.token, AppLanguage.code)
            if (key == lastSent) return
            try {
                val response = deviceApi.register(
                    RegisterDeviceDto(token = token, locale = AppLanguage.code, appVersion = BuildConfig.VERSION_NAME)
                )
                if (response.isSuccessful) lastSent = key
                else Log.w(TAG, "Device registration failed: HTTP ${response.code()}")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.w(TAG, "Device registration failed", e)
            }
        }
    }

    private companion object {
        const val TAG = "PushRegistrar"
    }
}

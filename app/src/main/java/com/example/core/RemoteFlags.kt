package com.example.core

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The two Remote Config switches. The defaults leave the app open, so a first launch with no
 * network (or no Firebase) is never blocked. Everything here is asynchronous.
 */
object RemoteFlags {
    private const val MIN_VERSION = "min_supported_version_code"
    private const val MAINTENANCE = "maintenance_mode"
    private const val TAG = "RemoteFlags"

    private val defaults: Map<String, Any> = mapOf(MIN_VERSION to 0L, MAINTENANCE to false)

    private val _gate = MutableStateFlow(AppGate.OPEN)
    val gate: StateFlow<AppGate> = _gate.asStateFlow()

    private var config: FirebaseRemoteConfig? = null
    private var versionCode = 0

    fun start(versionCode: Int) {
        this.versionCode = versionCode
        runCatching {
            val remote = FirebaseRemoteConfig.getInstance()
            config = remote
            val settings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(if (BuildConfig.DEBUG) 0 else 3_600)
                .build()
            remote.setConfigSettingsAsync(settings)
            // The values fetched last time apply straight away, then fresh ones.
            remote.setDefaultsAsync(defaults).addOnCompleteListener {
                publish()
                refresh()
            }
            // A change in the console reaches open apps without waiting for the next fetch.
            remote.addOnConfigUpdateListener(object : ConfigUpdateListener {
                override fun onUpdate(configUpdate: ConfigUpdate) {
                    remote.activate().addOnCompleteListener { publish() }
                }

                override fun onError(error: FirebaseRemoteConfigException) {
                    Log.w(TAG, "Live updates unavailable: ${error.code}")
                }
            })
        }.onFailure { Log.w(TAG, "Remote Config is unavailable", it) }
    }

    /** Also the "try again" button. */
    fun refresh() {
        config?.fetchAndActivate()?.addOnCompleteListener { publish() }
    }

    private fun publish() {
        val remote = config ?: return
        _gate.value = appGate(versionCode, remote.getLong(MIN_VERSION), remote.getBoolean(MAINTENANCE))
    }
}

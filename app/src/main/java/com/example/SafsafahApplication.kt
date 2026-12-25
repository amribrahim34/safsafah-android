package com.example

import com.example.core.RemoteFlags
import com.example.core.startAnalytics
import com.example.core.Telemetry
import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.core.AppLanguage
import com.example.core.push.PushNotifications
import com.example.di.AppContainer

class SafsafahApplication : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        // Create the language state now: first touching it during composition crashes Compose.
        AppLanguage.init(this)
        container = AppContainer(this)
        // A monitoring SDK that fails to start must not stop the app from opening.
        runCatching { Telemetry.init(this) }
        startAnalytics(this, container.sessionManager.authState)
        PushNotifications.createChannel(this)
        container.pushRegistrar.start()
        RemoteFlags.start(BuildConfig.VERSION_CODE)
    }

    /**
     * One shared, tuned Coil loader for every AsyncImage: decoded bitmaps are kept in memory so
     * scrolling back never re-decodes, product photos are cached on disk, opaque images use the
     * half-size RGB_565 format, and images fade in instead of popping.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(150)
            .respectCacheHeaders(false)
            .build()
}

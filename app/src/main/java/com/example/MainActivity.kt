package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.content.edit
import com.example.core.push.PushLinks
import com.example.core.push.PushNotifications
import com.example.ui.MainScreen
import com.example.ui.theme.SafsafahTheme

class MainActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        // A tap on a notification starts (or reopens) the app with the link to follow.
        if (savedInstanceState == null) handleNotificationTap(intent)
        askForNotificationsOnce()
        setContent {
            SafsafahTheme {
                MainScreen(
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationTap(intent)
    }

    private fun handleNotificationTap(intent: Intent?) {
        val link = intent?.getStringExtra(PushNotifications.EXTRA_LINK) ?: return
        PushLinks.offer(link)
        intent?.removeExtra(PushNotifications.EXTRA_LINK)
    }

    /** Android 13+ needs the shopper's OK to show notifications. Asked once, on the first open. */
    private fun askForNotificationsOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (PushNotifications.canPost(this)) return
        val prefs = getSharedPreferences("safsafah_settings", MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ASKED, false)) return
        prefs.edit { putBoolean(KEY_ASKED, true) }
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private companion object {
        const val KEY_ASKED = "asked_notifications"
    }
}

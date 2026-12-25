package com.example

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.core.AppGate
import com.example.core.RemoteFlags
import com.example.ui.GateScreen
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.core.push.PushLinks
import com.example.core.push.PushNotifications
import com.example.feature.onboarding.OnboardingStore
import com.example.ui.AppRoot
import com.example.ui.MainScreen
import com.example.ui.theme.SafsafahTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        // A tap on a notification starts (or reopens) the app with the link to follow.
        if (savedInstanceState == null) handleNotificationTap(intent)
        val onboardingStore = OnboardingStore(this)
        setContent {
            SafsafahTheme {
                val gate by RemoteFlags.gate.collectAsState()
                if (gate == AppGate.OPEN) {
                    AppRoot(onboardingStore) { startScreen ->
                        MainScreen(modifier = Modifier.fillMaxSize(), startScreen = startScreen)
                    }
                } else {
                    GateScreen(gate, onRetry = RemoteFlags::refresh)
                }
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
}

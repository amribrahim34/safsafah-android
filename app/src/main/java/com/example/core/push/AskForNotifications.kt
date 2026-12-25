package com.example.core.push

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

/**
 * Android 13+ needs the shopper's OK to show notifications. Asked once, when [orderPlaced]: by then
 * there is something worth hearing about.
 */
@Composable
fun AskForNotificationsAfterOrder(orderPlaced: Boolean) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(orderPlaced) {
        if (!orderPlaced || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@LaunchedEffect
        if (PushNotifications.canPost(context)) return@LaunchedEffect
        val prefs = context.getSharedPreferences("safsafah_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("asked_notifications", false)) return@LaunchedEffect
        prefs.edit { putBoolean("asked_notifications", true) }
        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

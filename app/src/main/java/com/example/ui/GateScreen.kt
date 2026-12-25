package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppGate
import com.example.core.AppLanguage
import com.example.ui.theme.TextSecondary

/** Takes the app's place while it needs an update or the shop is under maintenance. */
@Composable
fun GateScreen(gate: AppGate, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val update = gate == AppGate.UPDATE_REQUIRED
    Localized {
        Surface(modifier.fillMaxSize().testTag("gate_screen")) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (update) AppLanguage.text("حدّثي التطبيق", "Update the app")
                    else AppLanguage.text("بنعمل صيانة سريعة", "We're doing some maintenance"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (update) AppLanguage.text(
                        "النسخة دي ما بقتش مدعومة. حدّثي من Google Play علشان تكملي.",
                        "This version is no longer supported. Update from Google Play to continue."
                    ) else AppLanguage.text("هنرجع بعد شوية.", "We'll be back shortly."),
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(onClick = { if (update) openPlayStore(context) else onRetry() }) {
                    Text(
                        if (update) AppLanguage.text("تحديث", "Update")
                        else AppLanguage.text("إعادة المحاولة", "Try again"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** The Play app, or the web page where there is no Play app. */
private fun openPlayStore(context: Context) {
    val id = context.packageName
    fun open(url: String) = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    if (open("market://details?id=$id").isFailure) open("https://play.google.com/store/apps/details?id=$id")
}

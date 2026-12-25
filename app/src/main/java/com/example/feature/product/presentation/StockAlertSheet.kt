package com.example.feature.product.presentation

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Primary
import kotlinx.coroutines.launch

/**
 * The bottom button of a sold-out product: one tap when signed in, a short sheet for guests.
 *
 * @param request sends the request and returns the HTTP status, or null when it never got there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifyWhenAvailableButton(
    isArabic: Boolean,
    signedIn: Boolean,
    request: suspend (email: String?, mobile: String?) -> Int?,
    modifier: Modifier = Modifier
) {
    var done by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun text(ar: String, en: String) = if (isArabic) ar else en

    fun send() {
        sending = true
        error = null
        scope.launch {
            val status = request(email, mobile)
            sending = false
            when {
                status != null && status in 200..299 -> {
                    done = true
                    sheetOpen = false
                }
                status == 422 -> {
                    // Signed in with an expired session counts as a guest, so ask for the email.
                    sheetOpen = true
                    error = text("اكتبي بريد إلكتروني ورقم موبايل صحيح", "Enter a valid email and mobile number")
                }
                else -> error = text("حصلت مشكلة، حاولي تاني", "Something went wrong, please try again")
            }
        }
    }

    Column(modifier = modifier) {
        Button(
            onClick = { if (signedIn) send() else sheetOpen = true },
            enabled = !done && !sending,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("details_notify_me"),
            colors = ButtonDefaults.buttonColors(containerColor = Primary),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(if (done) Icons.Default.CheckCircle else Icons.Default.Notifications, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (done) text("هنبلغك أول ما يتوفر", "We'll let you know")
                else text("أبلغيني عند التوفر", "Notify me when available"),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        if (!sheetOpen) error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
    }

    if (sheetOpen) {
        ModalBottomSheet(onDismissRequest = { sheetOpen = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp).imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(text("البريد الإلكتروني", "Email")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().postHogMask()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text(text("رقم الموبايل (اختياري)", "Mobile number (optional)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().postHogMask()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                Button(
                    onClick = { send() },
                    enabled = !sending && email.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    shape = RoundedCornerShape(8.dp)
                ) { Text(text("أبلغيني عند التوفر", "Notify me when available"), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

package com.example.feature.giftwheel

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.AppLanguage
import com.example.ui.theme.Accent
import com.example.ui.theme.Ink
import com.example.ui.theme.Divider
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.TextSecondary

@Composable
fun GiftWheelDialog(
    state: GiftWheelUiState,
    needsEmail: Boolean,
    isLoggedIn: Boolean,
    onSpin: (email: String, mobile: String) -> Unit,
    onClose: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    val angle = remember { Animatable(0f) }
    var landed by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val result = state.result

    LaunchedEffect(result) {
        if (result == null) return@LaunchedEffect
        val index = result.sliceIndex
        if (index != null && !result.alreadySpun) {
            val sweep = 360f / state.prizes.size
            angle.animateTo(
                targetValue = 360f * 5 - (index + 0.5f) * sweep,
                animationSpec = tween(4200, easing = CubicBezierEasing(0.15f, 0.6f, 0.1f, 1f))
            )
        }
        landed = true
    }

    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .testTag("gift_wheel_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        AppLanguage.text("لفّي واكسبي هديتك 🎁", "Spin and win 🎁"),
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Primary
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = AppLanguage.text("إغلاق", "Close"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Wheel(state.prizes, angle.value)
                Spacer(Modifier.height(16.dp))

                if (result != null && landed) {
                    Text(state.message.orEmpty(), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    result.code?.let { code ->
                        Spacer(Modifier.height(12.dp))
                        Surface(color = PrimaryLight, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                code,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Primary
                            )
                        }
                        TextButton(onClick = { clipboard.setText(AnnotatedString(code)) }) {
                            Text(AppLanguage.text("نسخ الكود", "Copy code"), color = Accent, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            buildString {
                                result.expiresAt?.take(10)?.let {
                                    append(AppLanguage.text("صالح حتى $it. ", "Valid until $it. "))
                                }
                                append(
                                    if (isLoggedIn) {
                                        AppLanguage.text("استخدميه في صفحة إتمام الطلب.", "Use it at checkout.")
                                    } else {
                                        AppLanguage.text("سجّلي الدخول علشان تستخدميه.", "Sign in to use it.")
                                    }
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    if (needsEmail) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(AppLanguage.text("البريد الإلكتروني", "Email")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("wheel_email").postHogMask()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it },
                            label = { Text(AppLanguage.text("رقم الموبايل (اختياري)", "Mobile (optional)")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth().postHogMask()
                        )
                    }
                    state.error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(12.dp))
                    val spinning = state.isSubmitting || result != null
                    Button(
                        onClick = { onSpin(email, mobile) },
                        enabled = !spinning,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("wheel_spin"),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text(
                            if (spinning) AppLanguage.text("العجلة بتلف...", "Spinning...")
                            else AppLanguage.text("لفّي العجلة", "Spin the wheel"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Wheel(prizes: List<WheelPrizeDto>, angle: Float) {
    if (prizes.isEmpty()) return
    val sweep = 360f / prizes.size
    val fallback = listOf(Primary, Accent, Color(0xFF1A8077), Color(0xFFD35E4E))
    Canvas(Modifier.size(260.dp)) {
        val radius = size.minDimension / 2
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.White.toArgb()
            textSize = 12.sp.toPx()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        rotate(angle) {
            prizes.forEachIndexed { index, prize ->
                val start = -90f + index * sweep
                val color = runCatching { Color(android.graphics.Color.parseColor(prize.color)) }
                    .getOrDefault(fallback[index % fallback.size])
                drawArc(color, start, sweep, useCenter = true)
                val label = AppLanguage.text(prize.labelAr.orEmpty(), prize.labelEn.orEmpty())
                rotate(start + sweep / 2) {
                    // Long labels ("better luck next time") shrink to fit their slice instead of being cut.
                    val fit = (radius * 0.74f / paint.measureText(label)).coerceAtMost(1f)
                    // The admin picks slice colours, including very pale ones: white text would vanish on them.
                    val labelPaint = Paint(paint).apply {
                        textSize = paint.textSize * fit
                        if (color.luminance() > 0.6f) this.color = Ink.toArgb()
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        label, center.x + radius * 0.57f, center.y + labelPaint.textSize / 3, labelPaint
                    )
                }
            }
        }
        // Outlines the wheel where a white slice meets the white dialog.
        drawCircle(Divider, radius, style = Stroke(2.dp.toPx()))
        drawCircle(Color.White, radius * 0.12f)
        drawPath(
            Path().apply {
                moveTo(center.x - 12.dp.toPx(), 0f)
                lineTo(center.x + 12.dp.toPx(), 0f)
                lineTo(center.x, 24.dp.toPx())
                close()
            },
            Color(0xFF1A1A1A)
        )
        drawCircle(Primary, radius * 0.07f, Offset(center.x, center.y))
    }
}

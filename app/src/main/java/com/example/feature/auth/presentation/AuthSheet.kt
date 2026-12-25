package com.example.feature.auth.presentation

import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.ui.findActivity
import com.example.ui.theme.Divider
import com.example.ui.theme.Ink
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryDark
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/** Why the shopper is being asked to sign in; it sets the words at the top of the sheet. */
enum class AuthReason(private val emoji: String) {
    /** The shopper chose to sign in. */
    General("👋"),

    /** A guest finished the skin quiz and their answers are waiting on the phone. */
    SaveQuiz("✨"),

    /** Promo codes and points need an account. */
    Promo("🎟️"),

    /** Applying to the collaboration programme needs an account. */
    Collaborate("🤝");

    val icon: String get() = emoji

    val title: String
        get() = when (this) {
            General -> AppLanguage.text("أهلاً بك في صفصافة", "Welcome to Safsafah")
            SaveQuiz -> AppLanguage.text("احفظي ملف بشرتك", "Save your skin profile")
            Promo -> AppLanguage.text("سجّلي الدخول لاستخدام الكود", "Sign in to use your code")
            Collaborate -> AppLanguage.text("سجّلي الدخول لتقديم طلبك", "Sign in to apply")
        }

    val subtitle: String
        get() = when (this) {
            General -> AppLanguage.text(
                "سجّلي الدخول أو أنشئي حسابًا لمتابعة طلباتك ومفضلتك ونقاطك.",
                "Sign in or create an account to keep your orders, favorites and points."
            )
            SaveQuiz -> AppLanguage.text(
                "إجاباتك محفوظة على هذا الهاتف. سجّلي الدخول أو أنشئي حسابًا وسنحفظها في ملفك ونرشح لك منتجات تناسبك.",
                "Your answers are safe on this phone. Sign in or create an account and we'll save them to your profile and recommend products for you."
            )
            Promo -> AppLanguage.text(
                "أكواد الخصم والنقاط للحسابات المسجلة. بعد الدخول سنطبّق الكود تلقائيًا.",
                "Promo codes and points need an account. We'll apply your code as soon as you're in."
            )
            Collaborate -> AppLanguage.text(
                "الانضمام لبرنامج التعاون يتم من خلال حسابك.",
                "Joining the collaboration programme is done through your account."
            )
        }
}

/**
 * Sign in or register without leaving the screen the shopper is on: a bottom sheet that says why
 * an account is needed. Closing it (or "Not now") puts them back exactly where they were.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthSheet(
    reason: AuthReason,
    uiState: AuthUiState,
    onLogin: (identifier: String, password: String) -> Unit,
    onRegister: (name: String, email: String, phone: String, password: String) -> Unit,
    onSwitchMode: (AuthMode) -> Unit,
    onGoogleToken: (String) -> Unit,
    onGoogleError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        AuthSheetContent(reason, uiState, onLogin, onRegister, onSwitchMode, onGoogleToken, onGoogleError, onDismiss)
    }
}

@Composable
private fun AuthSheetContent(
    reason: AuthReason,
    uiState: AuthUiState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onSwitchMode: (AuthMode) -> Unit,
    onGoogleToken: (String) -> Unit,
    onGoogleError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var identifier by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    val isLogin = uiState.mode == AuthMode.LOGIN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Primary,
        unfocusedBorderColor = Color.Gray,
        focusedLabelColor = Primary
    )

    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp)
            .testTag("auth_sheet"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(64.dp).background(PrimaryLight, CircleShape), contentAlignment = Alignment.Center) {
            Text(reason.icon, fontSize = 30.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            reason.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("auth_sheet_title")
        )
        Spacer(Modifier.height(6.dp))
        Text(reason.subtitle, color = TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))

        if (uiState.isGoogleAvailable) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        when (val result = requestGoogleIdToken(context.findActivity())) {
                            is GoogleSignInResult.Token -> onGoogleToken(result.idToken)
                            is GoogleSignInResult.Failed -> onGoogleError(result.message)
                            GoogleSignInResult.Cancelled -> Unit
                        }
                    }
                },
                enabled = !uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_sign_in"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Divider)
            ) {
                Box(Modifier.size(24.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Text("G", fontWeight = FontWeight.ExtraBold, color = Color(0xFF4285F4), fontSize = 16.sp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    AppLanguage.text("المتابعة بحساب جوجل", "Continue with Google"),
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = Divider)
                Text(AppLanguage.text("أو", "or"), color = TextSecondary, modifier = Modifier.padding(horizontal = 12.dp))
                HorizontalDivider(Modifier.weight(1f), color = Divider)
            }
        }

        // Sign in / create account.
        Row(
            Modifier.fillMaxWidth().background(PrimaryLight, RoundedCornerShape(14.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ModeTab(AppLanguage.text("تسجيل الدخول", "Sign in"), isLogin, Modifier.weight(1f).testTag("auth_mode_login")) {
                onSwitchMode(AuthMode.LOGIN)
            }
            ModeTab(AppLanguage.text("إنشاء حساب", "Create account"), !isLogin, Modifier.weight(1f).testTag("auth_mode_register")) {
                onSwitchMode(AuthMode.REGISTER)
            }
        }
        Spacer(Modifier.height(16.dp))

        if (!isLogin) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(AppLanguage.text("الاسم", "Full name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().postHogMask(),
                colors = fieldColors
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(AppLanguage.text("البريد الإلكتروني", "Email")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().postHogMask(),
                colors = fieldColors
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(AppLanguage.text("رقم الموبايل", "Mobile number")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth().postHogMask(),
                colors = fieldColors
            )
        } else {
            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(AppLanguage.text("البريد الإلكتروني أو الموبايل", "Email or mobile")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().postHogMask(),
                colors = fieldColors
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(AppLanguage.text("كلمة المرور", "Password")) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().postHogMask(),
            colors = fieldColors
        )

        if (uiState.error != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                uiState.error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().postHogMask()
            )
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { if (isLogin) onLogin(identifier, password) else onRegister(name, email, phone, password) },
            enabled = !uiState.isSubmitting,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_submit"),
            colors = ButtonDefaults.buttonColors(containerColor = Primary),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    if (isLogin) AppLanguage.text("تسجيل الدخول", "Sign in") else AppLanguage.text("إنشاء حساب", "Create account"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.testTag("auth_not_now")) {
            Text(AppLanguage.text("ليس الآن", "Not now"), color = TextSecondary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ModeTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PrimaryDark else TextSecondary
            )
        }
    }
}

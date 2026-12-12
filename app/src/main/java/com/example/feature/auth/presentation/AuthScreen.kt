package com.example.feature.auth.presentation

import com.example.R
import com.example.ui.components.LanguageSwitch
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ui.findActivity
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Accent
import com.example.ui.theme.Primary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    uiState: AuthUiState,
    isArabic: Boolean,
    onLogin: (identifier: String, password: String) -> Unit,
    onRegister: (name: String, email: String, phone: String, password: String) -> Unit,
    onSwitchMode: (AuthMode) -> Unit,
    onContinueAsGuest: () -> Unit,
    onGoogleToken: (String) -> Unit,
    onGoogleError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val isLogin = uiState.mode == AuthMode.LOGIN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Primary,
        unfocusedBorderColor = Color.Gray,
        focusedLabelColor = Primary
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LanguageSwitch(Modifier.align(Alignment.End).width(220.dp))
        Spacer(Modifier.height(20.dp))
        Image(
            painterResource(R.drawable.logo_brand),
            contentDescription = "SAFSAFAH",
            modifier = Modifier.width(200.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isLogin) {
                if (isArabic) "سجّلي الدخول لمتابعة التسوق" else "Sign in to continue shopping"
            } else {
                if (isArabic) "أنشئي حسابك الجديد" else "Create your new account"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))

        if (!isLogin) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (isArabic) "الاسم" else "Full name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(if (isArabic) "البريد الإلكتروني" else "Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(if (isArabic) "رقم الموبايل" else "Mobile number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
        } else {
            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(if (isArabic) "البريد الإلكتروني أو الموبايل" else "Email or mobile") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(if (isArabic) "كلمة المرور" else "Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors
        )

        if (uiState.error != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = uiState.error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                if (isLogin) onLogin(identifier, password)
                else onRegister(name, email, phone, password)
            },
            enabled = !uiState.isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary),
            shape = RoundedCornerShape(8.dp)
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text(
                    text = if (isLogin) {
                        if (isArabic) "تسجيل الدخول" else "Sign in"
                    } else {
                        if (isArabic) "إنشاء حساب" else "Create account"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        if (uiState.isGoogleAvailable) {
            Spacer(Modifier.height(12.dp))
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
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isArabic) "المتابعة بحساب جوجل" else "Continue with Google",
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        TextButton(
            onClick = { onSwitchMode(if (isLogin) AuthMode.REGISTER else AuthMode.LOGIN) }
        ) {
            Text(
                text = if (isLogin) {
                    if (isArabic) "ليس لديك حساب؟ سجّلي الآن" else "No account? Create one"
                } else {
                    if (isArabic) "لديك حساب بالفعل؟ سجّلي الدخول" else "Already have an account? Sign in"
                },
                color = Accent,
                fontWeight = FontWeight.SemiBold
            )
        }

        TextButton(onClick = onContinueAsGuest) {
            Text(
                text = if (isArabic) "المتابعة كزائر" else "Continue as guest",
                color = TextSecondary
            )
        }
    }
}

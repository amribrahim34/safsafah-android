package com.example.feature.auth.presentation

import com.example.core.Telemetry
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.core.AppLanguage
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

sealed interface GoogleSignInResult {
    data class Token(val idToken: String) : GoogleSignInResult
    data class Failed(val message: String) : GoogleSignInResult
    object Cancelled : GoogleSignInResult
}

/**
 * Asks Android's Credential Manager for a Google ID token addressed to the website's web client ID,
 * which is what the backend checks. [activity] must be an Activity context.
 */
suspend fun requestGoogleIdToken(activity: Context): GoogleSignInResult {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build())
        .build()
    val generic = AppLanguage.text("تعذّر تسجيل الدخول بجوجل.", "Could not sign in with Google.")
    return try {
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            GoogleSignInResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleSignInResult.Failed(generic)
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled
    } catch (e: NoCredentialException) {
        GoogleSignInResult.Failed(
            AppLanguage.text("أضيفي حساب جوجل على الجهاز أولاً.", "Add a Google account to this device first.")
        )
    } catch (e: GetCredentialException) {
        Telemetry.captureError(e, "google_credential")
        Log.w("GoogleSignIn", "${e.type}: ${e.message}")
        GoogleSignInResult.Failed(generic)
    }
}

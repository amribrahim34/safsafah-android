# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep line numbers for readable crash reports, but hide source file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Networking (Retrofit + Moshi codegen) ---
# Retrofit and Moshi ship their own consumer rules; these keep the app's API models and
# envelopes intact as a safety net (they are tiny, and a stripped field would break parsing).
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
-keep class com.example.core.network.** { *; }
-keep class com.example.feature.**.data.remote.** { *; }
-keep class com.example.feature.giftwheel.*Dto { *; }

-keep @com.squareup.moshi.JsonClass class * { *; }

# --- Credential Manager / Google Sign-In (per androidx.credentials docs) ---
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}

-keep class com.google.android.libraries.identity.googleid.** { *; }

# Analytics reports screens by class name (Screen.Home -> "Home"); keep those names readable.
-keepnames class com.example.ui.Screen
-keepnames class com.example.ui.Screen$*

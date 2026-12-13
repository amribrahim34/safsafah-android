import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.safsafah.cloudbusiness"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // Laravel backend (mobile "app" namespace). Production by default; for a local backend run
    // ./gradlew installDebug -PAPI_BASE_URL=http://10.0.2.2:8000/api/app/
    val apiBaseUrl = (project.findProperty("API_BASE_URL") as String?)
      ?: "https://api.safsafah.com/api/app/"
    val siteUrl = (project.findProperty("SITE_URL") as String?) ?: "https://safsafah.com"
    // Public OAuth "Web application" client ID, the same one the website uses. Not a secret.
    val googleWebClientId = (project.findProperty("GOOGLE_WEB_CLIENT_ID") as String?)
      ?: "400502889629-q4lrdcndusthbif91nn3rcm3t0i4rn03.apps.googleusercontent.com"
    buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    buildConfigField("String", "SITE_URL", "\"$siteUrl\"")
    buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
  }

  // Only ship the app's own languages (Arabic default + English); drops the dozens of
  // translations bundled by AndroidX/Material/Play services.
  androidResources {
    localeFilters += listOf("ar", "en")
  }

  packaging {
    resources {
      excludes += listOf(
        "/META-INF/{AL2.0,LGPL2.1}",
        "/META-INF/*.kotlin_module",
        "DebugProbesKt.bin",
        "kotlin-tooling-metadata.json"
      )
    }
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
  }

  buildTypes {
    release {
      // R8 full-mode shrinking/optimization: removes unused code (and kotlin/compose debug paths)
      // and makes Compose noticeably faster; shrinkResources then drops unreferenced resources.
      isMinifyEnabled = true
      isShrinkResources = true
      isDebuggable = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Uses the default auto-generated debug keystore (~/.android/debug.keystore)
    }
    // For trying the app on a phone: as fast as a release (not debuggable, R8), but signed with
    // the debug key, so it installs without the upload keystore. ./gradlew assemblePreview
    create("preview") {
      initWith(getByName("release"))
      signingConfig = signingConfigs.getByName("debug")
      matchingFallbacks += "release"
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  // The activity is a ComponentActivity, not a Fragment one; this check only sees the old
  // fragment library that a dependency pulls in.
  lint { disable += "InvalidFragmentVersionForActivityResult" }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
}

googleServices {
  missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN
}


// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  // Installs the bundled (library + app) baseline profiles on release installs (AOT-compiles hot code).
  implementation(libs.androidx.profileinstaller)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // Product videos in the details gallery (players are created lazily, one at a time).
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.androidx.paging.runtime)
  implementation(libs.androidx.paging.compose)
  implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.analytics)
  // Push notifications (topics are managed by the backend; the app only registers its token).
  implementation(libs.firebase.messaging)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  // All DTOs use Moshi codegen (@JsonClass(generateAdapter = true)), so the reflective
  // moshi-kotlin adapter (and kotlin-reflect, ~3 MB) is only needed by the contract tests.
  testImplementation(libs.moshi.kotlin)
  implementation(libs.moshi)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

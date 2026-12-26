# SAFSAFAH — Android app

The Android app for **Safsafah** (صفصافة), a skincare, haircare and beauty store in Egypt. Bilingual (Arabic by default, English) with right-to-left layout, built with Jetpack Compose and backed by the [Safsafah Laravel API](../safsafah-laravel) (`/api/app`).

---

## Features

- **Home** — a main banner, shortcuts, shop by skin type or concern, then the website's sections as swipeable rows with banners between them.
- **Catalog** — search, one-tap filter chips and full filters (skin and hair types and concerns listed separately), in stock only, recommended highlight.
- **Product page** — image and video gallery, share, similar products.
- **Notify me when available** — on a sold-out product; one tap when signed in, email for guests.
- **Cart and checkout** — cart drawer, promo codes, loyalty points, cash on delivery.
- **Gift boxes** — pick a box, write its card, choose the date and where it goes; ordered with the rest of the cart.
- **Accounts** — sign in (including Google), favorites/wishlist, my orders, delete account.
- **Skin and hair quiz** and **routines** (add a routine's products to the cart).
- **Gift wheel**, **collaborator programme**.
- **Push notifications** — registers the FCM token with the backend and opens notification links.

---

## Tech Stack

| Area | Technology |
|------|-----------|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (Material 3) |
| Architecture | Clean Architecture + MVVM |
| Async | Kotlin Coroutines & Flow |
| Local storage | Room |
| Networking | Retrofit + OkHttp + Moshi |
| Images | Coil |
| Serialization | kotlinx.serialization |
| Dependency Injection | Manual (`AppContainer`) |
| AI | Firebase AI (Gemini) |
| Testing | JUnit, Robolectric, Roborazzi (screenshot tests) |
| Build | Gradle (Kotlin DSL) + version catalog |

**Requirements:** `minSdk 24`, `targetSdk 36`, `compileSdk 36`, JDK 17+, Gradle 9.3.1+, AGP 9.1.1.

---

## Architecture

Organized by feature, with `data`, `domain` and `presentation` layers where a feature needs them; dependencies are wired by hand in `di/AppContainer.kt`.

```
app/src/main/java/com/example/
├── MainActivity.kt, SafsafahApplication.kt
├── core/       network (Retrofit), database (Room), session, push, money, links, analytics
├── di/         AppContainer
├── feature/    auth, beautyprofile, cart, collaborator, giftwheel, product, quiz, routine
└── ui/         MainScreen (navigation), home, account, shared components, theme
```

The app is single-activity: `ui/MainScreen.kt` hosts a sealed `Screen` hierarchy.

---

## Getting Started

### Prerequisites
- [Android Studio](https://developer.android.com/studio) (latest stable) — bundles a compatible JDK and Gradle.
- Android SDK with API level 36.
- A Gemini API key (for the Firebase AI capability).

### Setup
1. Open Android Studio → **Open** → select this project directory.
2. Let Android Studio import and run **Gradle Sync**; it downloads all dependencies automatically.
3. Create a `.env` file in the project root and set your key (see [.env.example](.env.example)):
   ```
   GEMINI_API_KEY=your_api_key_here
   ```
4. Run the app on an emulator or a physical device (API 24+).

> **Note:** Debug builds use Android's default auto-generated debug keystore (`~/.android/debug.keystore`), so no signing setup is needed for local development.

### API address

Production (`https://api.safsafah.com/api/app/`) is the default. For a local backend:

```bash
./gradlew installDebug -PAPI_BASE_URL=http://10.0.2.2:8000/api/app/
```

`./gradlew assemblePreview` builds a release-speed APK signed with the debug key, for trying on a phone.

### Configuration & secrets
Secrets are loaded via the **Secrets Gradle Plugin** from `.env` (with `.env.example` as the fallback/template). Never commit `.env`, keystores (`*.jks`, `*.keystore`), or `google-services.json` — these are git-ignored.

---

### Analytics
Screens and view models report to `core/AnalyticsTracker.kt`, which sends the same GA4 events to Firebase and PostHog. No names, phones, emails or addresses. To watch events live in Firebase DebugView:
```
adb shell setprop debug.firebase.analytics.app safsafah.app   # off: ... .none.   (release build only)
```

### Monitoring
Analytics, Crashlytics, Performance Monitoring and PostHog collect in the `release` build type only. Release builds upload the R8 mapping to Crashlytics by themselves.

Remote Config keys (Firebase console):

| Key | Type | Default | Effect |
|---|---|---|---|
| `min_supported_version_code` | number | `0` | Older builds show an update screen that opens Google Play |
| `maintenance_mode` | boolean | `false` | The app shows a maintenance screen |

### PostHog (errors and session replay)
Only the `release` build type sends anything, and only when `.env` has a token:
```
POSTHOG_TOKEN=phc_...        # the website's NEXT_PUBLIC_POSTHOG_KEY
POSTHOG_HOST=https://us.i.posthog.com
```
`bundleRelease` / `assembleRelease` also upload the R8 mapping, which needs `hog auth login` once on the build machine.

## Building & Testing

```bash
# Build a debug APK
./gradlew assembleDebug

# Build a release APK (requires signing env vars; see below)
./gradlew assembleRelease

# Run unit + Robolectric tests
./gradlew test

# Run instrumented tests (needs a connected device/emulator)
./gradlew connectedAndroidTest
```

### Release signing
The release build reads signing credentials from environment variables:

| Variable | Purpose |
|----------|---------|
| `KEYSTORE_PATH` | Path to the upload keystore (defaults to `<root>/my-upload-key.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password (key alias: `upload`) |

---

## License

Proprietary — © SAFSAFAH. All rights reserved.

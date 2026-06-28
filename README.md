# SAFSAFAH

**SAFSAFAH** is an Egyptian Korean-beauty e-commerce Android app, specialized in Korean skincare and beauty products with a custom **skin-matching** experience. The app is fully bilingual (Arabic / English) with right-to-left (RTL) support and Arabic as the default language.

---

## Features

- **Product catalog** — browse Korean skincare products with images, ratings, prices, brands, and categories.
- **Bilingual UI (AR / EN)** — every product carries Arabic and English fields; the UI switches language and layout direction (RTL/LTR) at runtime. Arabic is the default.
- **Skin matching** — users build a *Beauty Profile* (skin type, concerns, favorite ingredients) and toggle "Skin Match" to filter products tailored to their skin.
- **Advanced filtering** — filter by brand, category, price range, skin type, skin concern, recommended-only, and discounts-only.
- **Favorites** — save products locally and view them in a dedicated favorites screen.
- **Cart & checkout** — add/update/remove items, automatic subtotal and delivery-fee calculation (free delivery over 2000 EGP), and a Cash-on-Delivery checkout flow.
- **Offline-friendly catalog** — ships with a curated local product set used as a fallback when the remote API is unavailable.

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

The project follows **Clean Architecture**, organized by feature. Each feature is split into three layers, with dependencies pointing inward toward `domain`:

```
presentation  ──►  domain  ◄──  data
 (Compose +        (models,       (Room DAOs,
  ViewModels)       use cases,     Retrofit API,
                    repository      DTOs, repo
                    interfaces)     implementations)
```

- **domain** — pure business models, repository *interfaces*, and use cases. No Android/framework dependencies.
- **data** — Room entities/DAOs, Retrofit API + DTOs, and repository *implementations* that map DTOs/entities to domain models.
- **presentation** — Jetpack Compose screens (stateless, state-hoisted) driven by `ViewModel`s that expose immutable `UiState` via `StateFlow`.

### Project structure

```
app/src/main/java/com/example/
├── MainActivity.kt              # Single-activity entry point (Compose)
├── SafsafahApplication.kt       # Application class; builds AppContainer
├── di/
│   └── AppContainer.kt          # Manual DI: wires repositories & use cases
├── core/
│   ├── database/                # Room AppDatabase + type converters
│   └── network/                 # Retrofit ApiClient + AuthInterceptor
├── ui/
│   ├── MainScreen.kt            # Top-level navigation & app scaffold
│   └── theme/                   # Compose theme (color, type)
└── feature/
    ├── product/                 # Catalog, details, favorites, filtering
    │   ├── domain/   (model, repository, usecase)
    │   ├── data/     (remote, local, repository)
    │   └── presentation/  (ProductViewModel, ProductScreens)
    ├── cart/                    # Cart & checkout
    │   ├── domain/ · data/ · presentation/
    └── beautyprofile/          # Skin profile for skin-matching
        ├── domain/ · data/ · presentation/
```

### Navigation
The app is single-activity. [`MainScreen`](app/src/main/java/com/example/ui/MainScreen.kt) hosts a sealed `Screen` hierarchy (`Home`, `Products`, `Favorites`, `BeautyProfile`, `Cart`, `Checkout`) and a modal navigation drawer for the cart.

### State management
Each `ViewModel` owns a private `MutableStateFlow<…UiState>` exposed as a read-only `StateFlow`. Composables collect it with `collectAsState()` and send events back through lambdas (unidirectional data flow). ViewModels are created via Compose `viewModelFactory`, reading dependencies from `AppContainer`.

### Data layer notes
- **Products** are currently served from a curated in-memory dataset in `ProductRepositoryImpl` (used as a fallback for previews). The Retrofit `ProductApi` / `ProductDto` define the intended remote contract (base URL `https://safsafah.com/api/`).
- **Cart**, **favorites**, and the **beauty profile** are persisted locally in Room (`safsafah_database`).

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

> **Note:** Debug builds are signed with a local `debug.keystore` (git-ignored). If you don't have one, either generate it or remove the line
> `signingConfig = signingConfigs.getByName("debugConfig")`
> from the `debug { }` block in [app/build.gradle.kts](app/build.gradle.kts).

### Configuration & secrets
Secrets are loaded via the **Secrets Gradle Plugin** from `.env` (with `.env.example` as the fallback/template). Never commit `.env`, keystores (`*.jks`, `*.keystore`), or `google-services.json` — these are git-ignored.

---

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

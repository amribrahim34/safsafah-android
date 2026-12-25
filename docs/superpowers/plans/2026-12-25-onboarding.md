# Onboarding Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Three skippable onboarding pages on first launch, ending at the skin quiz.

**Architecture:** `MainActivity` shows `OnboardingScreen` instead of `MainScreen` while `OnboardingStore` says it is due, so nothing in `MainScreen` (gift wheel, etc.) runs behind it. Finishing passes a start screen to `MainScreen`.

**Tech Stack:** Kotlin, Compose `HorizontalPager`, SharedPreferences, JUnit + Robolectric.

**Spec:** `docs/superpowers/specs/2026-12-25-onboarding-design.md`

## Global Constraints

- Three pages; Arabic (default) and English; right-to-left in Arabic.
- New installs only; skip or finish counts as seen.
- No sign-in, no permission requests, no new dependencies.
- Colors and type from `ui/theme`; do not use the `banner_*` images (baked-in text and buttons).
- No git commits unless the user asks; leave the existing edits to `README.md` and `app/build.gradle.kts` alone.

## Review Focus

- Phone rotated or process recreated on page 2 or 3: same page comes back.
- Small screen or large font: the text scrolls, the buttons stay reachable.
- Language switched on page 1: text, direction and swipe order update at once.
- System back on page 2 or 3: previous page, not exit.
- Cold start from a notification: no onboarding, the link opens.

---

### Task 1: When to show it

**Files:**
- Create: `app/src/main/java/com/example/feature/onboarding/OnboardingStore.kt`
- Test: `app/src/test/java/com/example/OnboardingStoreTest.kt`

**Interfaces:**
- Produces: `class OnboardingStore(prefs: SharedPreferences, isNewInstall: Boolean)` with `fun isDue(): Boolean` and `fun markSeen()`; a `constructor(context: Context)` using prefs `safsafah_settings` and `firstInstallTime == lastUpdateTime`.

- [ ] **Step 1: Write the failing tests** (Robolectric, real SharedPreferences, cleared per test)
  - `newInstallIsDue`: `assertTrue(OnboardingStore(prefs, true).isDue())`
  - `updateIsNotDue`: `assertFalse(OnboardingStore(prefs, false).isDue())`
  - `seenIsNotDue`: after `markSeen()`, a new `OnboardingStore(prefs, true).isDue()` is false
  - `unfinishedStaysDueAfterAnUpdate`: `OnboardingStore(prefs, true).isDue()`, then `OnboardingStore(prefs, false).isDue()` is true
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*OnboardingStoreTest'`; expect a compile failure.
- [ ] **Step 3:** Implement. The first `isDue()` records its answer under `onboarding_due`, so a later update cannot change it.
- [ ] **Step 4:** Run the same command; expect 4 passing.

### Task 2: The three pages

**Files:**
- Create: `app/src/main/java/com/example/feature/onboarding/OnboardingScreen.kt`
- Test: `app/src/test/java/com/example/OnboardingScreenTest.kt`

**Interfaces:**
- Produces: `@Composable fun OnboardingScreen(onStartQuiz: () -> Unit, onBrowse: () -> Unit, modifier: Modifier = Modifier)`
- Test tags: `onboarding_screen`, `onboarding_page_0..2`, `onboarding_next`, `onboarding_skip`, `onboarding_quiz`, `onboarding_browse`, existing `language_switch`.

**Layout:** wrapped in `Localized`. Skip at the top end on every page (calls `onBrowse`); `LanguageSwitch` at the top of page 1. Each page: picture, title, body, scrollable. Below: three dots, main button, and on page 3 the browse link. Make it colorful (user's preference): each page has its own tint, used for the picture circle, small decorative dots around it and the active page dot: page 1 `Primary`, page 2 `Terracotta`, page 3 `StarColor`. Pictures are drawn in Compose on a pale circle of that tint: `logo_brand` (page 1), `Icons.Default.Face` (page 2), `ic_check_circle` (page 3). Page 3 lists its three points with `ic_cash`, `ic_return`, `ic_check_circle`. Report `AnalyticsTracker.screen("Onboarding")` once.

**Copy:**

| | Arabic | English |
|---|---|---|
| 1 title | كل العناية في مكان واحد | All your care in one place |
| 1 body | منتجات للبشرة والشعر والجمال | Skincare, haircare and beauty products |
| 2 title | مش عارف إيه يناسب بشرتك؟ | Not sure what suits your skin? |
| 2 body | 3 أسئلة في حوالي 30 ثانية، وكمان روتينات عناية جاهزة | 3 questions, about 30 seconds, plus ready-made routines |
| 3 title | اتسوّق وانت مطمّن | Shop with peace of mind |
| 3 points | الدفع عند الاستلام · إرجاع خلال 14 يومًا · بنشتري من تجار موثوقين | Cash on delivery · 14-day returns · We buy from trusted merchants |
| buttons | التالي · تخطي · اعرف المناسب لبشرتك · تصفح المتجر | Next · Skip · Find what suits me · Browse the store |

- [ ] **Step 1: Write the failing tests**
  - `nextWalksToTheQuizButton`: click `onboarding_next` twice; `onboarding_quiz` shown; click it; `onStartQuiz` called once, `onBrowse` never
  - `skipBrowses`: click `onboarding_skip` on page 1; `onBrowse` called once
  - `languageSwitchChangesText`: click `language_en`; "All your care in one place" shown
  - `backReturnsToThePreviousPage`: after one Next, back press shows `onboarding_page_0`
  - `pageSurvivesRecreation`: `StateRestorationTester`; on page 2, restore; `onboarding_page_1` shown
  - `buttonsReachableOnASmallScreen`: `@Config(qualifiers = "w320dp-h480dp")`, font scale 1.5; `onboarding_next` is displayed
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*OnboardingScreenTest'`; expect a compile failure.
- [ ] **Step 3:** Implement with `rememberPagerState { 3 }` and `BackHandler(enabled = currentPage > 0)`.
- [ ] **Step 4:** Run the same command; expect 6 passing.

### Task 3: Wire it into launch

**Files:**
- Create: `app/src/main/java/com/example/ui/AppRoot.kt`
- Modify: `app/src/main/java/com/example/MainActivity.kt` (the `AppGate.OPEN` branch)
- Modify: `app/src/main/java/com/example/ui/MainScreen.kt` (add parameter `startScreen: Screen = Screen.Home`, initial value of `currentScreen`)
- Test: `app/src/test/java/com/example/AppRootTest.kt`

**Interfaces:**
- Consumes: `OnboardingStore`, `OnboardingScreen`, `PushLinks.pending`
- Produces: `@Composable fun AppRoot(store: OnboardingStore, main: @Composable (startScreen: Screen) -> Unit)`

- [ ] **Step 1: Write the failing tests** (`main` is a fake that records `startScreen`)
  - `dueShowsOnboardingNotMain`
  - `quizButtonStartsOnQuiz`: `startScreen == Screen.Quiz`, `store.isDue()` false
  - `skipStartsOnHome`: `startScreen == Screen.Home`, `store.isDue()` false
  - `notificationLinkSkipsOnboarding`: `PushLinks.offer("https://safsafah.com/quiz")` first; `main` runs, `store.isDue()` false
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*AppRootTest'`; expect a compile failure.
- [ ] **Step 3:** Implement and wire `MainActivity`; the gate check stays outside `AppRoot`.
- [ ] **Step 4:** Run `./gradlew testDebugUnitTest`; expect the whole suite to pass.

### Task 4: Check it on the phone

- [ ] **Step 1:** `./gradlew assemblePreview`; expect BUILD SUCCESSFUL.
- [ ] **Step 2:** Ask the user before installing. The installed copy updates in place and will not show onboarding, so seeing it needs the app's data cleared (`adb shell pm clear safsafah.app`), which signs them out and empties the cart.
- [ ] **Step 3:** Screenshot the three pages in Arabic and English; check direction, clipping and the quiz button.

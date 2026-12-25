package com.example

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.feature.onboarding.OnboardingScreen
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OnboardingScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var quiz = 0
    private var browse = 0

    @Before
    fun setUp() {
        AppLanguage.init(ApplicationProvider.getApplicationContext<Context>())
        AppLanguage.isArabic = true
    }

    private fun show() = compose.setContent { OnboardingScreen({ quiz++ }, { browse++ }) }

    private fun next() {
        compose.onNodeWithTag("onboarding_next").performClick()
        compose.waitForIdle()
    }

    @Test
    fun nextWalksToTheQuizButton() {
        show()
        next()
        next()
        compose.onNodeWithTag("onboarding_quiz").assertIsDisplayed().performClick()
        assertEquals(1, quiz)
        assertEquals(0, browse)
    }

    @Test
    fun skipBrowses() {
        show()
        compose.onNodeWithTag("onboarding_skip").performClick()
        assertEquals(1, browse)
        assertEquals(0, quiz)
    }

    @Test
    fun quickSecondTapDoesNotSkipTheLastPage() {
        show()
        next()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("onboarding_next").performClick()
        var frames = 0
        while (compose.onAllNodesWithTag("onboarding_quiz").fetchSemanticsNodes().isEmpty() && frames++ < 200) {
            compose.mainClock.advanceTimeByFrame()
        }
        compose.onNodeWithTag("onboarding_quiz").performClick()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(0, quiz)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun skipIsNotSqueezedByTheLanguageSwitch() {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                OnboardingScreen({}, {})
            }
        }
        fun skipWidth() = compose.onNodeWithTag("onboarding_skip").fetchSemanticsNode().size.width
        val onFirstPage = skipWidth()
        next()
        assertEquals(skipWidth(), onFirstPage)
    }

    @Test
    fun languageSwitchChangesText() {
        show()
        compose.onNodeWithTag("language_en").performClick()
        compose.onNodeWithText("All your care in one place").assertIsDisplayed()
    }

    @Test
    fun backReturnsToThePreviousPage() {
        show()
        next()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithTag("onboarding_page_0").assertIsDisplayed()
    }

    @Test
    fun pageSurvivesRecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { OnboardingScreen({}, {}) }
        next()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("onboarding_page_1").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp")
    fun buttonsReachableOnASmallScreen() {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.5f)) {
                OnboardingScreen({}, {})
            }
        }
        compose.onNodeWithTag("onboarding_next").assertIsDisplayed()
        next()
        next()
        compose.onNodeWithTag("onboarding_quiz").assertIsDisplayed()
        compose.onNodeWithTag("onboarding_browse").assertIsDisplayed()
    }
}

package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.push.PushLinks
import com.example.feature.onboarding.OnboardingStore
import com.example.ui.AppRoot
import com.example.ui.Screen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AppRootTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var store: OnboardingStore
    private var started: Screen? = null

    @Before
    fun setUp() {
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("app_root_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        store = OnboardingStore(prefs, isNewInstall = true)
        PushLinks.consume()
    }

    @After
    fun tearDown() = PushLinks.consume()

    private fun show() = compose.setContent { AppRoot(store) { started = it } }

    private fun click(tag: String) {
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    @Test
    fun dueShowsOnboardingNotMain() {
        show()
        compose.onNodeWithTag("onboarding_screen").assertExists()
        assertNull(started)
    }

    @Test
    fun quizButtonStartsOnQuiz() {
        show()
        click("onboarding_next")
        click("onboarding_next")
        click("onboarding_quiz")
        assertEquals(Screen.Quiz, started)
        assertFalse(store.isDue())
    }

    @Test
    fun recreationAfterTheQuizButtonDoesNotReopenTheQuiz() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { AppRoot(store) { started = it } }
        click("onboarding_next")
        click("onboarding_next")
        click("onboarding_quiz")
        started = null
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(Screen.Home, started)
    }

    @Test
    fun skipStartsOnHome() {
        show()
        click("onboarding_skip")
        assertEquals(Screen.Home, started)
        assertFalse(store.isDue())
    }

    @Test
    fun notificationLinkSkipsOnboarding() {
        PushLinks.offer("https://safsafah.com/quiz")
        show()
        compose.waitForIdle()
        assertEquals(Screen.Home, started)
        compose.onNodeWithTag("onboarding_screen").assertDoesNotExist()
        assertFalse(store.isDue())
    }
}

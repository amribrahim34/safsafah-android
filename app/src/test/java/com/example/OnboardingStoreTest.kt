package com.example

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.example.feature.onboarding.OnboardingStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class OnboardingStoreTest {
    private lateinit var prefs: SharedPreferences

    @Before
    fun setUp() {
        prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("onboarding_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    @Test
    fun newInstallIsDue() = assertTrue(OnboardingStore(prefs, isNewInstall = true).isDue())

    @Test
    fun updateIsNotDue() = assertFalse(OnboardingStore(prefs, isNewInstall = false).isDue())

    @Test
    fun seenIsNotDue() {
        OnboardingStore(prefs, isNewInstall = true).markSeen()
        assertFalse(OnboardingStore(prefs, isNewInstall = true).isDue())
    }

    @Test
    fun unfinishedStaysDueAfterAnUpdate() {
        OnboardingStore(prefs, isNewInstall = true).isDue()
        assertTrue(OnboardingStore(prefs, isNewInstall = false).isDue())
    }
}

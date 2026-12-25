package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AppGateTest {

    @Test
    fun theDefaultsKeepTheAppOpen() =
        assertEquals(AppGate.OPEN, appGate(versionCode = 1, minSupported = 0, maintenance = false))

    @Test
    fun aVersionBelowTheMinimumMustUpdate() =
        assertEquals(AppGate.UPDATE_REQUIRED, appGate(versionCode = 1, minSupported = 2, maintenance = false))

    @Test
    fun theMinimumVersionItselfIsSupported() =
        assertEquals(AppGate.OPEN, appGate(versionCode = 2, minSupported = 2, maintenance = false))

    @Test
    fun maintenanceWinsBecauseUpdatingWouldNotHelp() =
        assertEquals(AppGate.MAINTENANCE, appGate(versionCode = 1, minSupported = 2, maintenance = true))
}

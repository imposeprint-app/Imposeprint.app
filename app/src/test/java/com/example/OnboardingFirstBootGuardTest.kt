package com.example

import com.example.util.UserPreferencesManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingFirstBootGuardTest {

    @Test
    fun freshInstallHasIdenticalInstallAndUpdateTimestamps() {
        val now = 1_760_000_000_000L
        assertFalse(UserPreferencesManager.isUpdateInstallTimestamps(now, now))
    }

    @Test
    fun freshInstallWithinClockJitterToleranceIsNotTreatedAsUpdate() {
        val install = 1_760_000_000_000L
        assertFalse(UserPreferencesManager.isUpdateInstallTimestamps(install, install + 3_000L))
    }

    @Test
    fun appUpdateWithLaterUpdateTimestampSuppressesFirstBootTutorials() {
        val install = 1_760_000_000_000L
        val update = install + 60_000L
        assertTrue(UserPreferencesManager.isUpdateInstallTimestamps(install, update))
    }

    @Test
    fun zeroInstallTimestampIsSafelyIgnored() {
        assertFalse(UserPreferencesManager.isUpdateInstallTimestamps(0L, 1_760_000_000_000L))
    }
}

package com.example

import com.example.util.InAppUpdaterManager
import com.example.util.UpdateChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InAppUpdaterManagerTest {

    @Test
    fun testDefaultChannelIsNightlyAndVersionIs096() {
        assertEquals("0.96", InAppUpdaterManager.CURRENT_APP_VERSION)
        assertEquals("v0.96", InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY)
        assertEquals("v0.96", InAppUpdaterManager.CURRENT_APP_VERSION_FILE_SAFE)
        assertTrue(
            "v0.96 should be newer than 0.95",
            InAppUpdaterManager.compareVersions("v0.96", "0.95") > 0
        )
        assertTrue(
            "v1.00 should be newer than 0.96",
            InAppUpdaterManager.compareVersions("v1.00", "0.96") > 0
        )
        assertEquals(UpdateChannel.NIGHTLY, UpdateChannel.fromId(null))
        assertEquals(UpdateChannel.NIGHTLY, UpdateChannel.fromId("nightly"))
        assertEquals(UpdateChannel.STABLE, UpdateChannel.fromId("stable"))
        assertEquals(
            "https://github.com/adhirajsingh779-pixel/Page-Weaver-Nightly-.git",
            InAppUpdaterManager.NIGHTLY_GIT_URL
        )
        assertEquals(
            "https://github.com/adhirajsingh779-pixel/Page-Weaver.git",
            InAppUpdaterManager.STABLE_GIT_URL
        )
    }

    @Test
    fun testCompareVersions_PreReleaseVersioningAndUpgrades() {
        assertEquals(
            "v0.90-pre-release tag should equal 0.90 pre-release app version",
            0,
            InAppUpdaterManager.compareVersions("v0.90-pre-release", "0.90 pre-release")
        )
        assertEquals(
            "v0.90-prerelease should equal 0.90 pre-release",
            0,
            InAppUpdaterManager.compareVersions("v0.90-prerelease", "0.90 pre-release")
        )
        assertTrue(
            "v0.90-pre-release should be newer than 0.10.3",
            InAppUpdaterManager.compareVersions("v0.90-pre-release", "0.10.3") > 0
        )
        assertTrue(
            "v0.90 stable should supersede 0.90 pre-release",
            InAppUpdaterManager.compareVersions("v0.90", "0.90 pre-release") > 0
        )
        assertTrue(
            "v0.90 stable should supersede 0.90 pre-release fix 1",
            InAppUpdaterManager.compareVersions("v0.90", "0.90 pre-release fix 1") > 0
        )
        assertTrue(
            "v0.90-pre-release.2 should be newer than 0.90 pre-release",
            InAppUpdaterManager.compareVersions("v0.90-pre-release.2", "0.90 pre-release") > 0
        )
        assertTrue(
            "v0.90-rc1 should be newer than 0.90 pre-release",
            InAppUpdaterManager.compareVersions("v0.90-rc1", "0.90 pre-release") > 0
        )
        assertTrue(
            "v0.90-pre-release should be newer than 0.90 beta",
            InAppUpdaterManager.compareVersions("v0.90-pre-release", "0.90 beta") > 0
        )
        assertTrue(
            "v0.90-pre-release should be older than v0.90",
            InAppUpdaterManager.compareVersions("v0.90-pre-release", "0.90") < 0
        )
        assertTrue(
            "v0.10.3 should be older than 0.90 pre-release",
            InAppUpdaterManager.compareVersions("v0.10.3", "0.90 pre-release") < 0
        )
        assertTrue(
            "v1.00 should be newer than 0.90 pre-release",
            InAppUpdaterManager.compareVersions("v1.00", "0.90 pre-release") > 0
        )
    }

    @Test
    fun testCompareVersions_SequentialVersioning_NewerRelease() {
        val result = InAppUpdaterManager.compareVersions(
            latestReleaseTag = "v0.10.3",
            currentVersion = "0.10.2"
        )
        assertTrue("v0.10.3 should be newer than 0.10.2", result > 0)
        assertTrue(
            "v0.10.3 should be newer than 0.10 fix 1",
            InAppUpdaterManager.compareVersions("v0.10.3", "0.10 fix 1") > 0
        )
        assertTrue(
            "v0.10.4 should be newer than 0.10.3",
            InAppUpdaterManager.compareVersions("v0.10.4", "0.10.3") > 0
        )
    }

    @Test
    fun testCompareVersions_FixRevisionUpgradeAndEquality() {
        assertTrue(
            "v0.10-fix-1 should be newer than 0.10",
            InAppUpdaterManager.compareVersions("v0.10-fix-1", "0.10") > 0
        )
        assertEquals(
            "v0.10-fix-1 should equal 0.10 fix 1",
            0,
            InAppUpdaterManager.compareVersions("v0.10-fix-1", "0.10 fix 1")
        )
        assertTrue(
            "v0.10-fix-2 should be newer than 0.10 fix 1",
            InAppUpdaterManager.compareVersions("v0.10-fix-2", "0.10 fix 1") > 0
        )
        assertTrue(
            "v0.10 should be older than 0.10 fix 1",
            InAppUpdaterManager.compareVersions("v0.10", "0.10 fix 1") < 0
        )
        assertTrue(
            "v0.90-pre-release-fix-1 should be newer than 0.90 pre-release",
            InAppUpdaterManager.compareVersions("v0.90-pre-release-fix-1", "0.90 pre-release") > 0
        )
    }

    @Test
    fun testCompareVersions_BetaSupersededByFinalRelease() {
        val result = InAppUpdaterManager.compareVersions(
            latestReleaseTag = "v0.08",
            currentVersion = "0.08 beta"
        )
        assertTrue("v0.08 stable should supersede 0.08 beta", result > 0)
        assertTrue(
            "v0.90 stable should supersede 0.90 beta",
            InAppUpdaterManager.compareVersions("v0.90", "0.90 beta") > 0
        )
    }

    @Test
    fun testCompareVersions_SequentialVersioning_TrailingVSuffix() {
        assertEquals(
            0,
            InAppUpdaterManager.compareVersions(
                latestReleaseTag = "0.90v",
                currentVersion = "0.90"
            )
        )
        assertTrue(
            InAppUpdaterManager.compareVersions(
                latestReleaseTag = "0.91v",
                currentVersion = "0.90 pre-release"
            ) > 0
        )
    }

    @Test
    fun testCompareVersions_SequentialVersioning_SameVersion() {
        val result = InAppUpdaterManager.compareVersions(
            latestReleaseTag = "v0.90-pre-release",
            currentVersion = "0.90 pre-release"
        )
        assertEquals(0, result)
    }

    @Test
    fun testCompareVersions_SequentialVersioning_OlderRelease() {
        val result = InAppUpdaterManager.compareVersions(
            latestReleaseTag = "v0.10.3",
            currentVersion = "0.90 pre-release"
        )
        assertTrue("v0.10.3 should be older than 0.90 pre-release", result < 0)
    }

    @Test
    fun testCompareVersions_MajorRelease() {
        val result = InAppUpdaterManager.compareVersions(
            latestReleaseTag = "v1.00",
            currentVersion = "0.90 pre-release"
        )
        assertTrue("v1.00 should be newer than 0.90 pre-release", result > 0)
    }
}

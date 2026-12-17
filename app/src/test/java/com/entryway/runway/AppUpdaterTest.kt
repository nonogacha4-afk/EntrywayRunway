package com.entryway.runway

import com.entryway.runway.data.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun extractSemver_parsesTaggedAndPreReleaseVersions() {
        assertEquals("4.12.1", AppUpdater.extractSemver("v4.12.1-debug"))
        assertEquals("4.9.0", AppUpdater.extractSemver("4.9.0"))
        assertEquals("10.2.3", AppUpdater.extractSemver("release-10.2.3-rc1"))
        assertEquals("0.0.0", AppUpdater.extractSemver("invalid-tag"))
    }

    @Test
    fun compareSemver_comparesMajorMinorPatchAccurately() {
        assertTrue(AppUpdater.compareSemver("4.12.1", "4.12.0") > 0)
        assertTrue(AppUpdater.compareSemver("4.10.0", "4.9.9") > 0)
        assertTrue(AppUpdater.compareSemver("5.0.0", "4.99.99") > 0)
        assertTrue(AppUpdater.compareSemver("4.11.2", "4.12.0") < 0)
        assertEquals(0, AppUpdater.compareSemver("4.12.1", "4.12.1"))
    }

    @Test
    fun compareSemver_handlesPartialStringsWithoutThrowing() {
        assertTrue(AppUpdater.compareSemver("4.12.1", "4.12") > 0)
        assertEquals(0, AppUpdater.compareSemver("4.0", "4.0.0"))
        assertTrue(AppUpdater.compareSemver("0.0.0", "1.0.0") < 0)
    }

    @Test
    fun extractThenCompare_ordersGithubReleaseTags() {
        val older = AppUpdater.extractSemver("v4.11.2-debug")
        val newer = AppUpdater.extractSemver("v4.12.1-debug")
        assertTrue(AppUpdater.compareSemver(newer, older) > 0)
    }

    @Test
    fun extractSemver_prefersFirstNumericTriplet() {
        assertEquals("4.12.1", AppUpdater.extractSemver("EntrywayRunway-v4.12.1-build99"))
    }
}

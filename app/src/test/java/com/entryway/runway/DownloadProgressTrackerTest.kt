package com.entryway.runway

import com.entryway.runway.domain.DownloadProgressSnapshot
import com.entryway.runway.domain.DownloadProgressTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadProgressTrackerTest {

    @Test
    fun computeRate_handlesZeroOrNegativeElapsedSafely() {
        assertEquals(0L, DownloadProgressTracker.computeRate(500_000L, 0L))
        assertEquals(0L, DownloadProgressTracker.computeRate(500_000L, -100L))
        assertEquals(2_000_000L, DownloadProgressTracker.computeRate(1_000_000L, 500L))
    }

    @Test
    fun formatSpeed_distinguishesKbAndMbPerSec() {
        assertEquals("", DownloadProgressTracker.formatSpeed(0L))
        assertEquals("512 KB/s", DownloadProgressTracker.formatSpeed(512L * 1024L))
        assertEquals("3.5 MB/s", DownloadProgressTracker.formatSpeed((3.5f * 1024f * 1024f).toLong()))
    }

    @Test
    fun formatProgressLabel_includesPercentSizeAndSpeedWhenKnown() {
        val snap = DownloadProgressSnapshot(
            downloadedBytes = (14.2 * 1024 * 1024).toLong(),
            totalBytes = (34.0 * 1024 * 1024).toLong(),
            bytesPerSecond = (3.4 * 1024 * 1024).toLong()
        )
        val label = DownloadProgressTracker.formatProgressLabel(snap)
        assertTrue(label.startsWith("41%") || label.startsWith("42%"))
        assertTrue(label.contains("14.2 / 34.0 MB"))
        assertTrue(label.contains("3.4 MB/s"))
    }

    @Test
    fun formatProgressLabel_fallsBackCleanlyWhenTotalUnknown() {
        val snap = DownloadProgressSnapshot(
            downloadedBytes = (5.0 * 1024 * 1024).toLong(),
            totalBytes = 0L,
            bytesPerSecond = 0L
        )
        assertEquals("5.0 MB 내려받는 중…", DownloadProgressTracker.formatProgressLabel(snap))
    }

    @Test
    fun validateDownloadedApk_rejectsEmptyOrTruncatedFiles() {
        assertFalse(DownloadProgressTracker.validateDownloadedApk(0L, 10_000L))
        assertFalse(DownloadProgressTracker.validateDownloadedApk(512L, 0L))
        assertFalse(DownloadProgressTracker.validateDownloadedApk(9_999L, 10_000L))
        assertTrue(DownloadProgressTracker.validateDownloadedApk(10_000L, 10_000L))
        assertTrue(DownloadProgressTracker.validateDownloadedApk(2_048L, 0L))
    }
}

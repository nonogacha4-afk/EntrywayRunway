package com.entryway.runway.domain

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Snapshot of active APK download telemetry (fraction, byte counters, transfer speed).
 */
data class DownloadProgressSnapshot(
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val bytesPerSecond: Long = 0L
) {
    val fraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Pure download-telemetry formatter and APK integrity validator (komi-store style).
 */
object DownloadProgressTracker {

    private const val ONE_KB = 1024.0
    private const val ONE_MB = 1024.0 * 1024.0
    private const val MIN_VALID_APK_BYTES = 1024L

    fun computeRate(downloadedBytes: Long, elapsedMs: Long): Long {
        if (elapsedMs <= 0L || downloadedBytes <= 0L) return 0L
        return (downloadedBytes * 1000L) / elapsedMs
    }

    fun formatBytesMb(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / ONE_MB
        return String.format(Locale.US, "%.1f", mb)
    }

    fun formatSpeed(bytesPerSecond: Long): String {
        if (bytesPerSecond <= 0L) return ""
        return if (bytesPerSecond < 1024L * 1024L) {
            "${(bytesPerSecond / ONE_KB).toLong().coerceAtLeast(1L)} KB/s"
        } else {
            String.format(Locale.US, "%.1f MB/s", bytesPerSecond / ONE_MB)
        }
    }

    fun formatProgressLabel(snapshot: DownloadProgressSnapshot): String {
        val speed = formatSpeed(snapshot.bytesPerSecond)
        val base = if (snapshot.totalBytes > 0L) {
            val pct = (snapshot.fraction * 100f).roundToInt()
            "${pct}% · ${formatBytesMb(snapshot.downloadedBytes)} / ${formatBytesMb(snapshot.totalBytes)} MB"
        } else {
            "${formatBytesMb(snapshot.downloadedBytes)} MB 내려받는 중…"
        }
        return if (speed.isNotEmpty()) "$base · $speed" else base
    }

    fun validateDownloadedApk(actualBytes: Long, expectedBytes: Long): Boolean {
        if (actualBytes < MIN_VALID_APK_BYTES) return false
        if (expectedBytes > 0L && actualBytes < expectedBytes) return false
        return true
    }
}

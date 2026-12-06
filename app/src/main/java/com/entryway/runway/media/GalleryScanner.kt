package com.entryway.runway.media

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.entryway.runway.data.ImportCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class GalleryScanResult(
    val candidates: List<ImportCandidate>,
    val isUsingSampleDemo: Boolean
)

class GalleryScanner(private val context: Context) {

    private val exifFmt = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)

    suspend fun scanRecentPhotos(limit: Int = 60): GalleryScanResult = withContext(Dispatchers.IO) {
        val found = mutableListOf<ImportCandidate>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    val exifDateTime = readOriginalExifDateTime(uri)
                    if (exifDateTime != null) {
                        val date = exifDateTime.toLocalDate()
                        val mins = exifDateTime.hour * 60 + exifDateTime.minute
                        val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.KOREAN)
                        found.add(
                            ImportCandidate(
                                id = "uri_$id",
                                date = date,
                                minutesOfDay = mins,
                                timeLabel = "%02d:%02d".format(exifDateTime.hour, exifDateTime.minute),
                                dateLabel = "%02d.%02d (%s)".format(date.monthValue, date.dayOfMonth, dayOfWeek),
                                metaLabel = "등원 시간 일치",
                                contentUri = uri.toString()
                            )
                        )
                    } else {
                        found.add(
                            ImportCandidate(
                                id = "uri_$id",
                                date = null,
                                minutesOfDay = null,
                                timeLabel = "촬영일시 없음",
                                dateLabel = "촬영일시 없음",
                                metaLabel = "파일 저장일로 자동 배치하지 않아요",
                                contentUri = uri.toString()
                            )
                        )
                    }
                    count++
                }
            }
        } catch (_: SecurityException) {
            return@withContext GalleryScanResult(buildSampleCandidates(), isUsingSampleDemo = true)
        }

        if (found.isEmpty()) {
            GalleryScanResult(buildSampleCandidates(), isUsingSampleDemo = true)
        } else {
            GalleryScanResult(found, isUsingSampleDemo = false)
        }
    }

    suspend fun loadBitmapFromUri(uri: Uri, maxDim: Int = 1280): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sample = 1
            while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Reads strictly EXIF DateTimeOriginal / DateTimeDigitized.
     * Returns null when missing (never uses file modified timestamp).
     */
    private fun readOriginalExifDateTime(uri: Uri): LocalDateTime? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                    ?: return null
                LocalDateTime.parse(raw.trim(), exifFmt)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun buildSampleCandidates(): List<ImportCandidate> = listOf(
        ImportCandidate("d1124", LocalDate.of(2026, 11, 24), 8 * 60 + 18, "08:18", "11.24 (화)", "등원 시간 일치", sampleDrawableName = "sample_outfit_2"),
        ImportCandidate("d1126", LocalDate.of(2026, 11, 26), 8 * 60 + 5, "08:05", "11.26 (목)", "등원 시간 일치", sampleDrawableName = "sample_outfit_3"),
        ImportCandidate("d1128", LocalDate.of(2026, 11, 28), 8 * 60 + 25, "08:25", "11.28 (토)", "등원 시간 일치", sampleDrawableName = "sample_outfit_4"),
        ImportCandidate("d1130", LocalDate.of(2026, 11, 30), 8 * 60 + 10, "08:10", "11.30 (월)", "등원 시간 일치", sampleDrawableName = "sample_outfit_1"),
        ImportCandidate("d1205_in", LocalDate.of(2026, 12, 5), 8 * 60 + 15, "08:15", "12.05 (토)", "등원 시간 일치", sampleDrawableName = "sample_outfit_1"),
        ImportCandidate("d1207_in", LocalDate.of(2026, 12, 7), 8 * 60 + 20, "08:20", "12.07 (월)", "등원 시간 일치", sampleDrawableName = "sample_outfit_2"),
        ImportCandidate("d1203_dup1", LocalDate.of(2026, 12, 3), 8 * 60 + 20, "08:20", "12.03 (목)", "같은 날 2장 중 1장", sampleDrawableName = "sample_outfit_2", simulateCutoutFail = true),
        ImportCandidate("d1203_dup2", LocalDate.of(2026, 12, 3), 9 * 60 + 5, "09:05", "12.03 (목)", "같은 날 2장 중 1장", sampleDrawableName = "sample_outfit_3"),
        ImportCandidate("d1204_conflict", LocalDate.of(2026, 12, 4), 8 * 60 + 30, "08:30", "12.04 (금)", "이미 기록된 날짜", sampleDrawableName = "sample_outfit_4"),
        ImportCandidate("d1205_edge", LocalDate.of(2026, 12, 5), 11 * 60, "11:00", "12.05 (토)", "11:00 경계 사진", sampleDrawableName = "sample_outfit_3"),
        ImportCandidate("d1206_edge", LocalDate.of(2026, 12, 6), 7 * 60 + 59, "07:59", "12.06 (일)", "07:59 경계 사진", sampleDrawableName = "sample_outfit_4"),
        ImportCandidate("undated_1", null, null, "촬영일시 없음", "촬영일시 없음", "파일 저장일로 자동 배치하지 않아요", sampleDrawableName = "sample_outfit_4"),
    )
}

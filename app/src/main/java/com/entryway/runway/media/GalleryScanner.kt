package com.entryway.runway.media

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.entryway.runway.data.ImportCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class GalleryScanResult(
    val candidates: List<ImportCandidate>,
    val hasPermission: Boolean
)

class GalleryScanner(private val context: Context) {

    private val exifFmt = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)

    suspend fun scanRecentPhotos(limit: Int = 80): GalleryScanResult = withContext(Dispatchers.IO) {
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
                    found.add(candidateFromUri(uri, "uri_$id"))
                    count++
                }
            }
            GalleryScanResult(found, hasPermission = true)
        } catch (_: SecurityException) {
            GalleryScanResult(emptyList(), hasPermission = false)
        }
    }

    fun candidateFromUri(uri: Uri, customId: String = "pick_${uri.hashCode()}"): ImportCandidate {
        val exifDateTime = readOriginalExifDateTime(uri)
        return if (exifDateTime != null) {
            val date = exifDateTime.toLocalDate()
            val mins = exifDateTime.hour * 60 + exifDateTime.minute
            val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.KOREAN)
            ImportCandidate(
                id = customId,
                date = date,
                minutesOfDay = mins,
                timeLabel = "%02d:%02d".format(exifDateTime.hour, exifDateTime.minute),
                dateLabel = "%04d.%02d.%02d (%s)".format(date.year, date.monthValue, date.dayOfMonth, dayOfWeek),
                metaLabel = "EXIF 촬영일시 인식",
                contentUri = uri.toString()
            )
        } else {
            ImportCandidate(
                id = customId,
                date = null,
                minutesOfDay = null,
                timeLabel = "촬영일시 없음",
                dateLabel = "촬영일시 없음",
                metaLabel = "파일 저장일로 자동 배치하지 않아요",
                contentUri = uri.toString()
            )
        }
    }

    /**
     * Decodes Bitmap downsampled to maxDim AND applies EXIF orientation rotation/flip
     * so Galaxy portrait photos enter ML Kit upright.
     */
    suspend fun loadBitmapFromUri(uri: Uri, maxDim: Int = 1280): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sample = 1
            while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> return@withContext raw
            }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        } catch (_: Exception) {
            null
        }
    }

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
}

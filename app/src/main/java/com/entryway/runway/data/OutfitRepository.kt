package com.entryway.runway.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class OutfitRepository(private val context: Context) {

    private val dbFile = File(context.filesDir, "outfits.json")
    private val cutoutsDir = File(context.filesDir, "cutouts").apply { mkdirs() }
    private val originalsDir = File(context.filesDir, "originals").apply { mkdirs() }

    /**
     * Loads recorded outfits keyed by YearMonth string (e.g. "2026-12").
     * Automatically drops any legacy mockup records that lack real local files.
     */
    suspend fun loadRecordsByMonth(): Map<String, Map<Int, OutfitRecord>> = withContext(Dispatchers.IO) {
        if (!dbFile.exists()) {
            return@withContext emptyMap()
        }
        try {
            val root = JSONObject(dbFile.readText(Charsets.UTF_8))
            val result = mutableMapOf<String, Map<Int, OutfitRecord>>()
            var cleanedLegacy = false

            val keys = root.keys()
            while (keys.hasNext()) {
                val monthKey = keys.next()
                // Ignore legacy non-YYYY-MM season keys ("winter", "spring", etc.)
                if (!Regex("""\d{4}-\d{2}""").matches(monthKey)) {
                    cleanedLegacy = true
                    continue
                }
                val arr = root.optJSONArray(monthKey) ?: continue
                val dayMap = mutableMapOf<Int, OutfitRecord>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val legacyDrawable = obj.optString("drawableName")
                    val cutoutPath = obj.optString("cutoutPath").takeIf { it.isNotEmpty() && File(it).exists() }
                    val originalPath = obj.optString("originalPath").takeIf { it.isNotEmpty() && File(it).exists() }
                    if (legacyDrawable.startsWith("sample_") || (cutoutPath == null && originalPath == null)) {
                        cleanedLegacy = true
                        continue
                    }
                    val record = OutfitRecord(
                        day = obj.getInt("day"),
                        timeLabel = obj.optString("timeLabel", "08:15"),
                        saveType = if (obj.optString("saveType") == SaveType.ORIGINAL.name) SaveType.ORIGINAL else SaveType.CUTOUT,
                        cutoutPath = cutoutPath,
                        originalPath = originalPath,
                        locationLabel = obj.optString("locationLabel").takeIf { it.isNotBlank() },
                        weatherKey = obj.optString("weatherKey").takeIf { it.isNotBlank() },
                        weatherLabel = obj.optString("weatherLabel").takeIf { it.isNotBlank() },
                        tempC = if (obj.has("tempC") && !obj.isNull("tempC")) obj.optInt("tempC") else null
                    )
                    dayMap[record.day] = record
                }
                if (dayMap.isNotEmpty()) {
                    result[monthKey] = dayMap
                }
            }
            if (cleanedLegacy) {
                persistAll(result)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun persistAll(recordsByMonth: Map<String, Map<Int, OutfitRecord>>) = withContext(Dispatchers.IO) {
        val root = JSONObject()
        for ((monthKey, dayMap) in recordsByMonth) {
            if (dayMap.isEmpty()) continue
            val arr = JSONArray()
            dayMap.values.sortedBy { it.day }.forEach { r ->
                arr.put(JSONObject().apply {
                    put("day", r.day)
                    put("timeLabel", r.timeLabel)
                    put("saveType", r.saveType.name)
                    put("cutoutPath", r.cutoutPath ?: "")
                    put("originalPath", r.originalPath ?: "")
                    put("locationLabel", r.locationLabel ?: "")
                    put("weatherKey", r.weatherKey ?: "")
                    put("weatherLabel", r.weatherLabel ?: "")
                    if (r.tempC != null) put("tempC", r.tempC) else put("tempC", JSONObject.NULL)
                })
            }
            root.put(monthKey, arr)
        }
        val tmp = File(context.filesDir, "outfits.json.tmp")
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        tmp.renameTo(dbFile)
    }

    suspend fun saveOriginalBitmap(bitmap: Bitmap, tag: String): String = withContext(Dispatchers.IO) {
        val file = File(originalsDir, "orig_${tag}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        file.absolutePath
    }

    suspend fun saveCutoutBitmap(bitmap: Bitmap, tag: String): String = withContext(Dispatchers.IO) {
        val file = File(cutoutsDir, "cutout_${tag}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        file.absolutePath
    }

    suspend fun saveBitmapToGallery(bitmap: Bitmap, fileName: String): Uri? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EntrywayRunway")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
        try {
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }
}

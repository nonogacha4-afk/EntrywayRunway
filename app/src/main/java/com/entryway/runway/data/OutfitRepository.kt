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

    suspend fun loadRecordsBySeason(): Map<SeasonId, Map<Int, OutfitRecord>> = withContext(Dispatchers.IO) {
        if (!dbFile.exists()) {
            val seeded = createInitialSeed()
            persistAll(seeded)
            return@withContext seeded
        }
        try {
            val root = JSONObject(dbFile.readText(Charsets.UTF_8))
            val result = mutableMapOf<SeasonId, Map<Int, OutfitRecord>>()
            for (season in SeasonId.entries) {
                val arr = root.optJSONArray(season.id) ?: JSONArray()
                val dayMap = mutableMapOf<Int, OutfitRecord>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val record = OutfitRecord(
                        day = obj.getInt("day"),
                        timeLabel = obj.optString("timeLabel", "08:15"),
                        saveType = if (obj.optString("saveType") == SaveType.ORIGINAL.name) SaveType.ORIGINAL else SaveType.CUTOUT,
                        drawableName = obj.optString("drawableName").takeIf { it.isNotEmpty() },
                        cutoutPath = obj.optString("cutoutPath").takeIf { it.isNotEmpty() },
                        originalPath = obj.optString("originalPath").takeIf { it.isNotEmpty() }
                    )
                    dayMap[record.day] = record
                }
                result[season] = dayMap
            }
            result
        } catch (_: Exception) {
            val seeded = createInitialSeed()
            persistAll(seeded)
            seeded
        }
    }

    suspend fun persistAll(recordsBySeason: Map<SeasonId, Map<Int, OutfitRecord>>) = withContext(Dispatchers.IO) {
        val root = JSONObject()
        for ((season, dayMap) in recordsBySeason) {
            val arr = JSONArray()
            dayMap.values.sortedBy { it.day }.forEach { r ->
                arr.put(JSONObject().apply {
                    put("day", r.day)
                    put("timeLabel", r.timeLabel)
                    put("saveType", r.saveType.name)
                    put("drawableName", r.drawableName ?: "")
                    put("cutoutPath", r.cutoutPath ?: "")
                    put("originalPath", r.originalPath ?: "")
                })
            }
            root.put(season.id, arr)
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

    private fun createInitialSeed(): Map<SeasonId, Map<Int, OutfitRecord>> {
        val winterSeed = linkedMapOf(
            1 to OutfitRecord(1, "08:15", SaveType.CUTOUT, drawableName = "sample_outfit_1"),
            2 to OutfitRecord(2, "08:10", SaveType.CUTOUT, drawableName = "sample_outfit_2"),
            4 to OutfitRecord(4, "08:30", SaveType.CUTOUT, drawableName = "sample_outfit_4"),
            6 to OutfitRecord(6, "08:15", SaveType.CUTOUT, drawableName = "sample_outfit_1"),
            8 to OutfitRecord(8, "08:25", SaveType.CUTOUT, drawableName = "sample_outfit_2"),
            10 to OutfitRecord(10, "08:18", SaveType.CUTOUT, drawableName = "sample_outfit_3"),
            12 to OutfitRecord(12, "08:40", SaveType.CUTOUT, drawableName = "sample_outfit_4"),
        )
        return mapOf(
            SeasonId.SPRING to emptyMap(),
            SeasonId.SUMMER to emptyMap(),
            SeasonId.AUTUMN to emptyMap(),
            SeasonId.WINTER to winterSeed
        )
    }
}

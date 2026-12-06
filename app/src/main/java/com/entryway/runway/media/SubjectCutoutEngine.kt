package com.entryway.runway.media

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * On-device ML Kit Subject Segmentation cutout engine.
 * Never silently falls back to original image when segmentation returns empty foreground.
 */
object SubjectCutoutEngine {

    private val segmenter by lazy {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundBitmap()
            .build()
        SubjectSegmentation.getClient(options)
    }

    suspend fun extractForegroundCutout(source: Bitmap): Result<Bitmap> = withContext(Dispatchers.Default) {
        try {
            val input = InputImage.fromBitmap(source, 0)
            val result = segmenter.process(input).await()
            val fgBitmap = result.foregroundBitmap
                ?: return@withContext Result.failure(IllegalStateException("전경 인물을 감지하지 못했어요"))

            val trimmed = trimTransparentBounds(fgBitmap)
                ?: return@withContext Result.failure(IllegalStateException("인물 윤곽이 너무 작거나 불분명해요"))

            Result.success(trimmed)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun trimTransparentBounds(bmp: Bitmap): Bitmap? {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        var opaqueCount = 0

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val alpha = Color.alpha(pixels[rowOffset + x])
                if (alpha > 24) {
                    opaqueCount++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        val totalPixels = (w * h).coerceAtLeast(1)
        if (maxX <= minX || maxY <= minY || opaqueCount.toFloat() / totalPixels < 0.012f) {
            return null
        }

        val pad = ((maxX - minX) * 0.04f).toInt().coerceAtLeast(4)
        val cropX = (minX - pad).coerceAtLeast(0)
        val cropY = (minY - pad).coerceAtLeast(0)
        val cropW = (maxX - minX + 1 + pad * 2).coerceAtMost(w - cropX)
        val cropH = (maxY - minY + 1 + pad * 2).coerceAtMost(h - cropY)

        return Bitmap.createBitmap(bmp, cropX, cropY, cropW, cropH)
    }
}

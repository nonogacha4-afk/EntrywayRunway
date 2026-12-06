package com.entryway.runway.media

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Bundled offline ML Kit Selfie/Person Segmentation cutout engine.
 * Works immediately offline without waiting for dynamic Play Services model downloads.
 * Never silently falls back to the original image if foreground pixels are below threshold.
 */
object SubjectCutoutEngine {

    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        Segmentation.getClient(options)
    }

    suspend fun extractForegroundCutout(source: Bitmap): Result<Bitmap> = withContext(Dispatchers.Default) {
        try {
            val scaled = scaleDownIfNeeded(source, 1080)
            val input = InputImage.fromBitmap(scaled, 0)
            val mask = segmenter.process(input).await()

            val maskW = mask.width
            val maskH = mask.height
            val buf = mask.buffer
            buf.rewind()

            val imgW = scaled.width
            val imgH = scaled.height
            val srcPixels = IntArray(imgW * imgH)
            scaled.getPixels(srcPixels, 0, imgW, 0, 0, imgW, imgH)

            val outPixels = IntArray(imgW * imgH)
            val maskFloats = FloatArray(maskW * maskH)
            buf.asFloatBuffer().get(maskFloats)

            var minX = imgW
            var minY = imgH
            var maxX = -1
            var maxY = -1
            var foregroundCount = 0

            val scaleX = maskW.toFloat() / imgW.coerceAtLeast(1)
            val scaleY = maskH.toFloat() / imgH.coerceAtLeast(1)

            for (y in 0 until imgH) {
                val my = (y * scaleY).toInt().coerceIn(0, maskH - 1)
                val mRow = my * maskW
                val iRow = y * imgW
                for (x in 0 until imgW) {
                    val mx = (x * scaleX).toInt().coerceIn(0, maskW - 1)
                    val conf = maskFloats[mRow + mx]
                    val alpha: Int = when {
                        conf <= 0.35f -> 0
                        conf >= 0.72f -> 255
                        else -> (((conf - 0.35f) / 0.37f) * 255f).roundToInt().coerceIn(0, 255)
                    }
                    if (alpha > 20) {
                        val rgb = srcPixels[iRow + x] and 0x00FFFFFF
                        outPixels[iRow + x] = (alpha shl 24) or rgb
                        foregroundCount++
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    } else {
                        outPixels[iRow + x] = Color.TRANSPARENT
                    }
                }
            }

            val totalPixels = (imgW * imgH).coerceAtLeast(1)
            if (maxX <= minX || maxY <= minY || foregroundCount.toFloat() / totalPixels < 0.01f) {
                return@withContext Result.failure(IllegalStateException("사진에서 아이(인물) 윤곽을 찾지 못했어요"))
            }

            val outBmp = Bitmap.createBitmap(outPixels, imgW, imgH, Bitmap.Config.ARGB_8888)
            val pad = ((maxX - minX) * 0.04f).toInt().coerceAtLeast(4)
            val cropX = (minX - pad).coerceAtLeast(0)
            val cropY = (minY - pad).coerceAtLeast(0)
            val cropW = (maxX - minX + 1 + pad * 2).coerceAtMost(imgW - cropX)
            val cropH = (maxY - minY + 1 + pad * 2).coerceAtMost(imgH - cropY)

            val cropped = Bitmap.createBitmap(outBmp, cropX, cropY, cropW, cropH)
            Result.success(cropped)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun scaleDownIfNeeded(bmp: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bmp.width, bmp.height)
        if (largest <= maxDim) return bmp
        val ratio = maxDim.toFloat() / largest
        val w = (bmp.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bmp.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bmp, w, h, true)
    }
}

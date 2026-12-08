package com.entryway.runway.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.LruCache
import androidx.annotation.DrawableRes
import com.entryway.runway.data.OutfitRecord
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 100% offline on-device cutout stylizer (Apache 2.0 / MIT safe):
 * - Dedicated graphic engines for crisp pixel, sketch, crayon doodle, and risograph halftone themes.
 * - Google Magenta Arbitrary Style Transfer (TFLite int8, Apache 2.0) for watercolor/gouache/film/clay/hanok/wes themes,
 *   using the Calendar backdrop drawable itself as the style reference image.
 */
class ThemeCutoutStylizer(private val context: Context) {

    private val memoryCache = LruCache<String, Bitmap>(16)
    private val cacheDir = File(context.filesDir, "styled_cutouts").apply { mkdirs() }
    private val bottleneckCache = ConcurrentHashMap<Int, CachedBackdropStyle>()
    private val tfliteLock = Any()

    private var predictInterpreter: Interpreter? = null
    private var transferInterpreter: Interpreter? = null
    private var tfliteFailed = false

    private data class CachedBackdropStyle(
        val bottleneck: FloatArray,
        val avgR: Int,
        val avgG: Int,
        val avgB: Int
    )

    fun stylize(
        record: OutfitRecord,
        themeId: String,
        @DrawableRes bgDrawableResId: Int
    ): Bitmap? {
        val srcPath = record.cutoutPath ?: record.originalPath ?: return null
        val srcFile = File(srcPath)
        if (!srcFile.exists()) return null

        val key = "${srcPath.hashCode()}_${srcFile.lastModified()}_${themeId}_$bgDrawableResId"
        memoryCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val diskFile = File(cacheDir, "$key.png")
        if (diskFile.exists() && diskFile.length() > 0L) {
            BitmapFactory.decodeFile(diskFile.absolutePath)?.let { cached ->
                memoryCache.put(key, cached)
                return cached
            }
        }

        val baseBitmap = decodeWorkingBitmap(srcFile.absolutePath, maxDim = 640) ?: return null
        val result = when (themeId) {
            "pixel" -> applyPixelArtStyle(baseBitmap)
            "sketch" -> applySketchStyle(baseBitmap)
            "doodle" -> applyCrayonDoodleStyle(baseBitmap)
            "riso" -> applyRisographStyle(baseBitmap)
            else -> applyMagentaOrFallback(baseBitmap, themeId, bgDrawableResId)
        }

        if (result !== baseBitmap && !baseBitmap.isRecycled) {
            baseBitmap.recycle()
        }

        memoryCache.put(key, result)
        runCatching {
            FileOutputStream(diskFile).use { out ->
                result.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        }
        return result
    }

    private fun decodeWorkingBitmap(path: String, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        var longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / sample > maxDim * 2) {
            sample *= 2
        }

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(path, opts) ?: return null
        val curLongest = max(raw.width, raw.height)
        val scaled = if (curLongest > maxDim) {
            val scale = maxDim.toFloat() / curLongest.toFloat()
            val nw = (raw.width * scale).roundToInt().coerceAtLeast(1)
            val nh = (raw.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, nw, nh, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }
        return if (scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, true).also {
                if (it !== scaled) scaled.recycle()
            }
        }
    }

    // =====================================================
    // TRACK 1: DEDICATED GRAPHIC ENGINES (PIXEL / SKETCH / DOODLE / RISO)
    // =====================================================

    private fun applyPixelArtStyle(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val targetH = 56
        val targetW = ((w.toFloat() / h.toFloat()) * targetH).roundToInt().coerceIn(24, 68)

        val small = Bitmap.createScaledBitmap(src, targetW, targetH, false)
        val px = IntArray(targetW * targetH)
        small.getPixels(px, 0, targetW, 0, 0, targetW, targetH)

        // Curated 24-color 16-bit sprite palette (skin + cozy earth + denim + vibrant clothing tones)
        val palette = intArrayOf(
            0xFF26211C.toInt(), 0xFF4A3B31.toInt(), 0xFF7D5A44.toInt(), 0xFFB88864.toInt(),
            0xFFF2C6A5.toInt(), 0xFFFFDFC4.toInt(), 0xFFFFF8EC.toInt(), 0xFFD9DCE0.toInt(),
            0xFF8C96A3.toInt(), 0xFF435061.toInt(), 0xFF25354D.toInt(), 0xFF3E6E9E.toInt(),
            0xFF7AB5D6.toInt(), 0xFF3D6E48.toInt(), 0xFF78A862.toInt(), 0xFFE3C86B.toInt(),
            0xFFE88D48.toInt(), 0xFFD65446.toInt(), 0xFF8F3434.toInt(), 0xFFE89CA8.toInt(),
            0xFF9168A8.toInt(), 0xFFC29B6B.toInt(), 0xFF5D786E.toInt(), 0xFF1F272B.toInt()
        )
        val outSmall = IntArray(px.size)
        val isOpaque = BooleanArray(px.size) { i -> Color.alpha(px[i]) >= 96 }

        for (y in 0 until targetH) {
            for (x in 0 until targetW) {
                val i = y * targetW + x
                if (!isOpaque[i]) {
                    outSmall[i] = Color.TRANSPARENT
                    continue
                }
                val nearEdge = (x == 0 || !isOpaque[i - 1]) ||
                    (x == targetW - 1 || !isOpaque[i + 1]) ||
                    (y == 0 || !isOpaque[i - targetW]) ||
                    (y == targetH - 1 || !isOpaque[i + targetW])
                if (nearEdge) {
                    outSmall[i] = 0xFF26211C.toInt()
                } else {
                    val c = px[i]
                    val r = Color.red(c)
                    val g = Color.green(c)
                    val b = Color.blue(c)
                    var bestColor = palette[0]
                    var bestDist = Int.MAX_VALUE
                    for (p in palette) {
                        val dr = r - Color.red(p)
                        val dg = g - Color.green(p)
                        val db = b - Color.blue(p)
                        val dist = dr * dr * 3 + dg * dg * 6 + db * db * 2
                        if (dist < bestDist) {
                            bestDist = dist
                            bestColor = p
                        }
                    }
                    outSmall[i] = bestColor
                }
            }
        }
        small.setPixels(outSmall, 0, targetW, 0, 0, targetW, targetH)
        val upscaled = Bitmap.createScaledBitmap(small, w, h, false)
        small.recycle()
        return upscaled
    }

    private fun applySketchStyle(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        val luma = IntArray(w * h)
        for (i in px.indices) {
            val c = px[i]
            luma[i] = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
        }

        val out = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val a = Color.alpha(px[i])
                if (a < 8) {
                    out[i] = Color.TRANSPARENT
                    continue
                }
                val edge = if (x in 1 until w - 1 && y in 1 until h - 1) {
                    val tl = luma[(y - 1) * w + (x - 1)]
                    val t = luma[(y - 1) * w + x]
                    val tr = luma[(y - 1) * w + (x + 1)]
                    val l = luma[y * w + (x - 1)]
                    val r = luma[y * w + (x + 1)]
                    val bl = luma[(y + 1) * w + (x - 1)]
                    val b = luma[(y + 1) * w + x]
                    val br = luma[(y + 1) * w + (x + 1)]
                    val gx = -tl - 2 * l - bl + tr + 2 * r + br
                    val gy = -tl - 2 * t - tr + bl + 2 * b + br
                    min(255, (abs(gx) + abs(gy)) / 2)
                } else {
                    180
                }

                val lum = luma[i]
                // Warm ivory sketch tone + cross-hatching in shadows + crisp graphite ink lines
                val hatch = if (lum < 135 && ((x + y) % 5 == 0 || (lum < 75 && (x - y + 1000) % 5 == 0))) 52 else 0
                val inkFactor = (edge / 255f).coerceIn(0f, 1f)
                val paperR = 247f - hatch * 1.1f - (1f - lum / 255f) * 36f
                val paperG = 242f - hatch * 1.05f - (1f - lum / 255f) * 38f
                val paperB = 229f - hatch * 0.95f - (1f - lum / 255f) * 35f

                // Soft 28% pastel color wash from photo so outfit hues remain recognizable
                val sr = paperR * (1f - inkFactor * 0.85f) + 46f * (inkFactor * 0.85f)
                val sg = paperG * (1f - inkFactor * 0.85f) + 41f * (inkFactor * 0.85f)
                val sb = paperB * (1f - inkFactor * 0.85f) + 36f * (inkFactor * 0.85f)

                val c = px[i]
                val mixOrig = 0.28f
                val fr = (sr * (1f - mixOrig) + Color.red(c) * mixOrig).roundToInt().coerceIn(0, 255)
                val fg = (sg * (1f - mixOrig) + Color.green(c) * mixOrig).roundToInt().coerceIn(0, 255)
                val fb = (sb * (1f - mixOrig) + Color.blue(c) * mixOrig).roundToInt().coerceIn(0, 255)
                out[i] = Color.argb(a, fr, fg, fb)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyCrayonDoodleStyle(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        val luma = IntArray(w * h)
        val alpha = IntArray(w * h)
        for (i in px.indices) {
            val c = px[i]
            alpha[i] = Color.alpha(c)
            luma[i] = (Color.red(c) * 30 + Color.green(c) * 59 + Color.blue(c) * 11) / 100
        }

        val out = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val a = alpha[i]
                if (a < 8) {
                    out[i] = Color.TRANSPARENT
                    continue
                }
                // Detect 2-3px silhouette contour for chunky hand-drawn crayon outline
                var isSilhouetteBorder = false
                if (x in 3 until w - 3 && y in 3 until h - 3) {
                    if (alpha[i - 3] < 80 || alpha[i + 3] < 80 || alpha[i - 3 * w] < 80 || alpha[i + 3 * w] < 80) {
                        isSilhouetteBorder = true
                    }
                } else {
                    isSilhouetteBorder = true
                }

                val edge = if (x in 1 until w - 1 && y in 1 until h - 1) {
                    abs(luma[i + 1] - luma[i - 1]) + abs(luma[i + w] - luma[i - w])
                } else 0

                if (isSilhouetteBorder || edge > 78) {
                    out[i] = Color.argb(a, 58, 45, 36)
                } else {
                    val c = px[i]
                    // Smooth 5-step crayon quantization + warm tint boost + paper tooth grain
                    val levels = 5f
                    val step = 255f / (levels - 1f)
                    val grain = (((x * 17 + y * 31) % 13) - 6) * 2
                    val qr = ((Color.red(c) / step).roundToInt() * step + 10f + grain).roundToInt().coerceIn(0, 255)
                    val qg = ((Color.green(c) / step).roundToInt() * step + 6f + grain).roundToInt().coerceIn(0, 255)
                    val qb = ((Color.blue(c) / step).roundToInt() * step - 4f + grain).roundToInt().coerceIn(0, 255)
                    // Blend slightly with original RGB so skin & eyes never turn harsh
                    val fr = (qr * 0.62f + Color.red(c) * 0.38f).roundToInt().coerceIn(0, 255)
                    val fg = (qg * 0.62f + Color.green(c) * 0.38f).roundToInt().coerceIn(0, 255)
                    val fb = (qb * 0.62f + Color.blue(c) * 0.38f).roundToInt().coerceIn(0, 255)
                    out[i] = Color.argb(a, fr, fg, fb)
                }
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyRisographStyle(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        val out = IntArray(w * h)
        val angleCos = cos(Math.toRadians(35.0)).toFloat()
        val angleSin = sin(Math.toRadians(35.0)).toFloat()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val c = px[i]
                val a = Color.alpha(c)
                if (a < 8) {
                    out[i] = Color.TRANSPARENT
                    continue
                }
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val lum = (r * 30 + g * 59 + b * 11) / 25500f

                // Tilted halftone screen wave
                val rx = x * angleCos - y * angleSin
                val ry = x * angleSin + y * angleCos
                val dotWave = 0.5f * (sin(rx * 0.95f) * sin(ry * 0.95f) + 1f)

                // Map onto 3-color Risograph ink palette: Deep Navy, Teal, Terracotta, Cream paper
                val (inkR, inkG, inkB) = when {
                    lum < 0.28f -> Triple(27f, 52f, 82f) // Deep Navy
                    r > b + 24 && lum < 0.72f -> Triple(217f, 106f, 66f) // Terracotta Orange
                    lum < 0.68f -> Triple(29f, 110f, 104f) // Teal
                    else -> Triple(250f, 246f, 236f) // Off-white Cream
                }
                // Apply subtle halftone stipple + keep 42% original RGB clarity for face readability
                val stipple = if (dotWave > (1f - lum * 0.75f)) 1.0f else 0.88f
                val rr = ((inkR * stipple) * 0.58f + r * 0.42f).roundToInt().coerceIn(0, 255)
                val rg = ((inkG * stipple) * 0.58f + g * 0.42f).roundToInt().coerceIn(0, 255)
                val rb = ((inkB * stipple) * 0.58f + b * 0.42f).roundToInt().coerceIn(0, 255)
                out[i] = Color.argb(a, rr, rg, rb)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    // =====================================================
    // TRACK 2: GOOGLE MAGENTA ARBITRARY STYLE TRANSFER (TFLITE, APACHE 2.0)
    // =====================================================

    private fun applyMagentaOrFallback(
        src: Bitmap,
        themeId: String,
        @DrawableRes bgDrawableResId: Int
    ): Bitmap {
        val backdropMeta = getOrComputeBackdropStyle(bgDrawableResId)
        val stylized = if (backdropMeta != null) {
            runMagentaTransfer(src, backdropMeta, strengthForTheme(themeId))
        } else null

        if (stylized != null) return stylized
        return applyToneHarmonizeFallback(src, themeId, backdropMeta)
    }

    private fun strengthForTheme(themeId: String): Float = when (themeId) {
        "ghibli" -> 0.62f
        "gouache" -> 0.68f
        "hanok" -> 0.64f
        "clay" -> 0.64f
        "citypop" -> 0.60f
        "wes" -> 0.56f
        else -> 0.62f
    }

    private fun getOrComputeBackdropStyle(@DrawableRes bgDrawableResId: Int): CachedBackdropStyle? {
        if (bgDrawableResId == 0) return null
        bottleneckCache[bgDrawableResId]?.let { return it }

        val opts = BitmapFactory.Options().apply {
            inSampleSize = 2
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bg = BitmapFactory.decodeResource(context.resources, bgDrawableResId, opts) ?: return null
        return try {
            val predict = ensurePredictInterpreter() ?: return null
            val inTensor = predict.getInputTensor(0)
            val shape = inTensor.shape()
            val targetH = shape.getOrElse(1) { 256 }.coerceAtLeast(64)
            val targetW = shape.getOrElse(2) { 256 }.coerceAtLeast(64)

            val resizedBg = Bitmap.createScaledBitmap(bg, targetW, targetH, true)
            val bgPixels = IntArray(targetW * targetH)
            resizedBg.getPixels(bgPixels, 0, targetW, 0, 0, targetW, targetH)
            if (resizedBg !== bg) resizedBg.recycle()

            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            for (c in bgPixels) {
                sumR += Color.red(c)
                sumG += Color.green(c)
                sumB += Color.blue(c)
            }
            val n = bgPixels.size.coerceAtLeast(1)
            val avgR = (sumR / n).toInt()
            val avgG = (sumG / n).toInt()
            val avgB = (sumB / n).toInt()

            val inputBuf = bitmapPixelsToBuffer(bgPixels, targetW, targetH, inTensor.dataType())
            val outTensor = predict.getOutputTensor(0)
            val bottleneckLen = outTensor.numElements().coerceAtLeast(100)
            val bottleneck = FloatArray(bottleneckLen)
            val outBuf = ByteBuffer.allocateDirect(bottleneckLen * 4).order(ByteOrder.nativeOrder())

            synchronized(tfliteLock) {
                predict.run(inputBuf, outBuf)
            }
            outBuf.rewind()
            outBuf.asFloatBuffer().get(bottleneck)

            val cached = CachedBackdropStyle(bottleneck, avgR, avgG, avgB)
            bottleneckCache[bgDrawableResId] = cached
            cached
        } catch (_: Throwable) {
            tfliteFailed = true
            null
        } finally {
            if (!bg.isRecycled) bg.recycle()
        }
    }

    private fun runMagentaTransfer(
        src: Bitmap,
        style: CachedBackdropStyle,
        strength: Float
    ): Bitmap? {
        return try {
            val transfer = ensureTransferInterpreter() ?: return null

            // Dynamically determine which input tensor is the 4D content image vs style bottleneck
            val inputCount = transfer.inputTensorCount
            var contentIdx = 0
            var bottleneckIdx = 1
            for (idx in 0 until inputCount) {
                val s = transfer.getInputTensor(idx).shape()
                if (s.size == 4 && s[1] > 1 && s[2] > 1) {
                    contentIdx = idx
                } else {
                    bottleneckIdx = idx
                }
            }

            val contentTensor = transfer.getInputTensor(contentIdx)
            val cShape = contentTensor.shape()
            val tH = cShape.getOrElse(1) { 384 }.coerceAtLeast(64)
            val tW = cShape.getOrElse(2) { 384 }.coerceAtLeast(64)

            val scaledSrc = Bitmap.createScaledBitmap(src, tW, tH, true)
            val sPixels = IntArray(tW * tH)
            scaledSrc.getPixels(sPixels, 0, tW, 0, 0, tW, tH)
            if (scaledSrc !== src) scaledSrc.recycle()

            // Composite transparent cutouts onto average backdrop RGB to eliminate black halos
            val flattenedPixels = IntArray(sPixels.size)
            for (i in sPixels.indices) {
                val c = sPixels[i]
                val a = Color.alpha(c) / 255f
                val r = (Color.red(c) * a + style.avgR * (1f - a)).roundToInt().coerceIn(0, 255)
                val g = (Color.green(c) * a + style.avgG * (1f - a)).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(c) * a + style.avgB * (1f - a)).roundToInt().coerceIn(0, 255)
                flattenedPixels[i] = Color.rgb(r, g, b)
            }

            val contentBuf = bitmapPixelsToBuffer(flattenedPixels, tW, tH, contentTensor.dataType())
            val styleTensor = transfer.getInputTensor(bottleneckIdx)
            val bBuf = ByteBuffer.allocateDirect(style.bottleneck.size * 4).order(ByteOrder.nativeOrder())
            bBuf.asFloatBuffer().put(style.bottleneck)
            bBuf.rewind()

            val inputs = Array<Any>(inputCount) { ByteBuffer.allocate(0) }
            inputs[contentIdx] = contentBuf
            inputs[bottleneckIdx] = bBuf

            val outTensor = transfer.getOutputTensor(0)
            val outShape = outTensor.shape()
            val outH = outShape.getOrElse(1) { tH }
            val outW = outShape.getOrElse(2) { tW }
            val outCount = outTensor.numElements()
            val isUint8Out = outTensor.dataType() == DataType.UINT8
            val outBuf = ByteBuffer.allocateDirect(if (isUint8Out) outCount else outCount * 4)
                .order(ByteOrder.nativeOrder())

            val outputs = mutableMapOf<Int, Any>(0 to outBuf)
            synchronized(tfliteLock) {
                if (styleTensor.shape().contentEquals(intArrayOf(1, 1, 1, style.bottleneck.size))) {
                    transfer.runForMultipleInputsOutputs(inputs, outputs)
                } else {
                    transfer.runForMultipleInputsOutputs(inputs, outputs)
                }
            }

            outBuf.rewind()
            val stylizedSmallPx = IntArray(outW * outH)
            if (isUint8Out) {
                val bytes = ByteArray(outCount)
                outBuf.get(bytes)
                for (i in stylizedSmallPx.indices) {
                    val base = i * 3
                    stylizedSmallPx[i] = Color.rgb(
                        bytes[base].toInt() and 0xFF,
                        bytes[base + 1].toInt() and 0xFF,
                        bytes[base + 2].toInt() and 0xFF
                    )
                }
            } else {
                val floats = FloatArray(outCount)
                outBuf.asFloatBuffer().get(floats)
                for (i in stylizedSmallPx.indices) {
                    val base = i * 3
                    val r = (floats[base].coerceIn(0f, 1f) * 255f).roundToInt()
                    val g = (floats[base + 1].coerceIn(0f, 1f) * 255f).roundToInt()
                    val b = (floats[base + 2].coerceIn(0f, 1f) * 255f).roundToInt()
                    stylizedSmallPx[i] = Color.rgb(r, g, b)
                }
            }

            val stylizedSmallBmp = Bitmap.createBitmap(stylizedSmallPx, outW, outH, Bitmap.Config.ARGB_8888)
            val stylizedFullBmp = Bitmap.createScaledBitmap(stylizedSmallBmp, src.width, src.height, true)
            stylizedSmallBmp.recycle()

            // Blend with original high-res cutout RGB and restore exact original alpha mask
            val origPx = IntArray(src.width * src.height)
            val styPx = IntArray(src.width * src.height)
            src.getPixels(origPx, 0, src.width, 0, 0, src.width, src.height)
            stylizedFullBmp.getPixels(styPx, 0, src.width, 0, 0, src.width, src.height)
            if (stylizedFullBmp !== stylizedSmallBmp && !stylizedFullBmp.isRecycled) {
                stylizedFullBmp.recycle()
            }

            val keepOrig = 1f - strength
            val finalPx = IntArray(origPx.size)
            for (i in origPx.indices) {
                val oc = origPx[i]
                val a = Color.alpha(oc)
                if (a < 8) {
                    finalPx[i] = Color.TRANSPARENT
                } else {
                    val sc = styPx[i]
                    val r = (Color.red(sc) * strength + Color.red(oc) * keepOrig).roundToInt().coerceIn(0, 255)
                    val g = (Color.green(sc) * strength + Color.green(oc) * keepOrig).roundToInt().coerceIn(0, 255)
                    val b = (Color.blue(sc) * strength + Color.blue(oc) * keepOrig).roundToInt().coerceIn(0, 255)
                    finalPx[i] = Color.argb(a, r, g, b)
                }
            }
            Bitmap.createBitmap(finalPx, src.width, src.height, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyToneHarmonizeFallback(
        src: Bitmap,
        themeId: String,
        backdrop: CachedBackdropStyle?
    ): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        val tintR = backdrop?.avgR ?: when (themeId) {
            "citypop" -> 240
            "hanok" -> 232
            else -> 244
        }
        val tintG = backdrop?.avgG ?: 228
        val tintB = backdrop?.avgB ?: 198

        val out = IntArray(px.size)
        for (i in px.indices) {
            val c = px[i]
            val a = Color.alpha(c)
            if (a < 8) {
                out[i] = Color.TRANSPARENT
            } else {
                val r = (Color.red(c) * 0.80f + tintR * 0.20f).roundToInt().coerceIn(0, 255)
                val g = (Color.green(c) * 0.80f + tintG * 0.20f).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(c) * 0.80f + tintB * 0.20f).roundToInt().coerceIn(0, 255)
                out[i] = Color.argb(a, r, g, b)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun bitmapPixelsToBuffer(
        pixels: IntArray,
        w: Int,
        h: Int,
        dataType: DataType
    ): ByteBuffer {
        val isUint8 = dataType == DataType.UINT8
        val buf = ByteBuffer.allocateDirect(w * h * 3 * (if (isUint8) 1 else 4))
            .order(ByteOrder.nativeOrder())
        if (isUint8) {
            for (c in pixels) {
                buf.put(Color.red(c).toByte())
                buf.put(Color.green(c).toByte())
                buf.put(Color.blue(c).toByte())
            }
        } else {
            for (c in pixels) {
                buf.putFloat(Color.red(c) / 255f)
                buf.putFloat(Color.green(c) / 255f)
                buf.putFloat(Color.blue(c) / 255f)
            }
        }
        buf.rewind()
        return buf
    }

    private fun ensurePredictInterpreter(): Interpreter? {
        if (tfliteFailed) return null
        predictInterpreter?.let { return it }
        synchronized(tfliteLock) {
            predictInterpreter?.let { return it }
            return try {
                val buf = loadAssetFile("magenta_style_predict.tflite")
                Interpreter(buf, Interpreter.Options().apply { numThreads = 4 }).also {
                    predictInterpreter = it
                }
            } catch (_: Throwable) {
                tfliteFailed = true
                null
            }
        }
    }

    private fun ensureTransferInterpreter(): Interpreter? {
        if (tfliteFailed) return null
        transferInterpreter?.let { return it }
        synchronized(tfliteLock) {
            transferInterpreter?.let { return it }
            return try {
                val buf = loadAssetFile("magenta_style_transfer.tflite")
                Interpreter(buf, Interpreter.Options().apply { numThreads = 4 }).also {
                    transferInterpreter = it
                }
            } catch (_: Throwable) {
                tfliteFailed = true
                null
            }
        }
    }

    private fun loadAssetFile(assetName: String): MappedByteBuffer {
        val afd = context.assets.openFd(assetName)
        FileInputStream(afd.fileDescriptor).use { fis ->
            val channel = fis.channel
            return channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.length)
        }
    }

    fun close() {
        synchronized(tfliteLock) {
            predictInterpreter?.close()
            transferInterpreter?.close()
            predictInterpreter = null
            transferInterpreter = null
        }
    }
}

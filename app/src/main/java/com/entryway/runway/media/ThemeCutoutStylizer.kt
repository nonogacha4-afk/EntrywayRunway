package com.entryway.runway.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.LruCache
import androidx.annotation.DrawableRes
import com.entryway.runway.data.OutfitRecord
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Non-destructive Cinematic Lighting & Tactile Collage Harmonizer.
 * Keeps 100% original crisp photo resolution and facial clarity while physically grounding
 * the paper-doll cutout into each Calendar backdrop via ambient color grading, directional
 * sunlit rim highlights, delicate collage edge finishing, and subtle paper/film micro-grain.
 */
class ThemeCutoutStylizer(private val context: Context) {

    private val memoryCache = LruCache<String, Bitmap>(16)
    private val cacheDir = File(context.filesDir, "styled_cutouts").apply { mkdirs() }

    init {
        // Purge any legacy v1.5.0 stylized cache PNGs so stale outputs never reappear
        runCatching {
            cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && !file.name.startsWith("v2_lit_")) {
                    file.delete()
                }
            }
        }
    }

    private data class SceneLightingSpec(
        val lightDirX: Float,          // -1f (sun on right edge -> rim left?), wait: vector toward right means sun from left -> highlight left edge!
        val rimR: Int,
        val rimG: Int,
        val rimB: Int,
        val rimStrength: Float,        // 0..1 intensity along sun-facing inner silhouette rim
        val ambientR: Int,
        val ambientG: Int,
        val ambientB: Int,
        val ambientMix: Float,         // subtle 0.08..0.15 ambient warmth / color grade
        val contrastBoost: Float,      // gentle contrast/clarity lift (e.g., 1.04..1.09)
        val saturationScale: Float,    // gentle saturation tune (0.90..1.10)
        val paperEdgeStrength: Float,  // matte die-cut cream edge polish on paper/collage themes
        val grainAmplitude: Int        // subtle 0..5 micro paper/film grain
    )

    fun stylize(
        record: OutfitRecord,
        themeId: String,
        @DrawableRes bgDrawableResId: Int
    ): Bitmap? {
        val srcPath = record.cutoutPath ?: record.originalPath ?: return null
        val srcFile = File(srcPath)
        if (!srcFile.exists()) return null

        val key = "v2_lit_${srcPath.hashCode()}_${srcFile.lastModified()}_${themeId}_$bgDrawableResId"
        memoryCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val diskFile = File(cacheDir, "$key.png")
        if (diskFile.exists() && diskFile.length() > 0L) {
            BitmapFactory.decodeFile(diskFile.absolutePath)?.let { cached ->
                memoryCache.put(key, cached)
                return cached
            }
        }

        val working = decodeWorkingBitmap(srcFile.absolutePath, maxDim = 960) ?: return null
        val spec = lightingSpecForTheme(themeId, bgDrawableResId)
        val harmonized = applyLightingAndCollage(working, spec)

        if (harmonized !== working && !working.isRecycled) {
            working.recycle()
        }

        memoryCache.put(key, harmonized)
        runCatching {
            FileOutputStream(diskFile).use { out ->
                harmonized.compress(Bitmap.CompressFormat.PNG, 96, out)
            }
        }
        return harmonized
    }

    private fun lightingSpecForTheme(themeId: String, @DrawableRes bgDrawableResId: Int): SceneLightingSpec {
        val avgRgb = sampleBackdropAverageRgb(bgDrawableResId)
        val ambR = avgRgb?.first ?: 244
        val ambG = avgRgb?.second ?: 232
        val ambB = avgRgb?.third ?: 210

        return when (themeId) {
            "ghibli" -> SceneLightingSpec(
                lightDirX = 0.7f,
                rimR = 255, rimG = 242, rimB = 198,
                rimStrength = 0.42f,
                ambientR = 252, ambientG = 238, ambientB = 202,
                ambientMix = 0.11f,
                contrastBoost = 1.05f,
                saturationScale = 1.04f,
                paperEdgeStrength = 0.35f,
                grainAmplitude = 2
            )
            "doodle" -> SceneLightingSpec(
                lightDirX = 0.85f,
                rimR = 255, rimG = 247, rimB = 218,
                rimStrength = 0.30f,
                ambientR = 255, ambientG = 246, ambientB = 224,
                ambientMix = 0.10f,
                contrastBoost = 1.07f,
                saturationScale = 1.08f,
                paperEdgeStrength = 0.55f,
                grainAmplitude = 3
            )
            "sketch" -> SceneLightingSpec(
                lightDirX = 0.80f,
                rimR = 255, rimG = 246, rimB = 220,
                rimStrength = 0.38f,
                ambientR = 246, ambientG = 238, ambientB = 220,
                ambientMix = 0.13f,
                contrastBoost = 1.06f,
                saturationScale = 0.88f,
                paperEdgeStrength = 0.50f,
                grainAmplitude = 3
            )
            "pixel" -> SceneLightingSpec(
                lightDirX = 0.50f,
                rimR = 255, rimG = 250, rimB = 214,
                rimStrength = 0.32f,
                ambientR = 242, ambientG = 248, ambientB = 222,
                ambientMix = 0.09f,
                contrastBoost = 1.08f,
                saturationScale = 1.08f,
                paperEdgeStrength = 0.18f,
                grainAmplitude = 0
            )
            "citypop" -> SceneLightingSpec(
                lightDirX = 0.90f,
                rimR = 255, rimG = 192, rimB = 166,
                rimStrength = 0.46f,
                ambientR = 246, ambientG = 212, ambientB = 218,
                ambientMix = 0.13f,
                contrastBoost = 1.06f,
                saturationScale = 1.07f,
                paperEdgeStrength = 0.12f,
                grainAmplitude = 3
            )
            "gouache" -> SceneLightingSpec(
                lightDirX = 0.30f,
                rimR = 255, rimG = 244, rimB = 208,
                rimStrength = 0.36f,
                ambientR = 240, ambientG = 244, ambientB = 220,
                ambientMix = 0.12f,
                contrastBoost = 1.04f,
                saturationScale = 1.02f,
                paperEdgeStrength = 0.42f,
                grainAmplitude = 3
            )
            "clay" -> SceneLightingSpec(
                lightDirX = -0.25f,
                rimR = 255, rimG = 236, rimB = 204,
                rimStrength = 0.38f,
                ambientR = 248, ambientG = 234, ambientB = 212,
                ambientMix = 0.12f,
                contrastBoost = 1.07f,
                saturationScale = 1.05f,
                paperEdgeStrength = 0.15f,
                grainAmplitude = 2
            )
            "hanok" -> SceneLightingSpec(
                lightDirX = -0.80f,
                rimR = 255, rimG = 238, rimB = 202,
                rimStrength = 0.38f,
                ambientR = 244, ambientG = 235, ambientB = 216,
                ambientMix = 0.13f,
                contrastBoost = 1.04f,
                saturationScale = 0.92f,
                paperEdgeStrength = 0.48f,
                grainAmplitude = 3
            )
            "wes" -> SceneLightingSpec(
                lightDirX = 0f,
                rimR = 255, rimG = 246, rimB = 226,
                rimStrength = 0.34f,
                ambientR = 248, ambientG = 238, ambientB = 228,
                ambientMix = 0.11f,
                contrastBoost = 1.06f,
                saturationScale = 1.04f,
                paperEdgeStrength = 0.20f,
                grainAmplitude = 2
            )
            "riso" -> SceneLightingSpec(
                lightDirX = -0.70f,
                rimR = 252, rimG = 236, rimB = 210,
                rimStrength = 0.36f,
                ambientR = 244, ambientG = 236, ambientB = 220,
                ambientMix = 0.12f,
                contrastBoost = 1.07f,
                saturationScale = 0.96f,
                paperEdgeStrength = 0.40f,
                grainAmplitude = 4
            )
            else -> SceneLightingSpec(
                lightDirX = 0.35f,
                rimR = ambR, rimG = ambG, rimB = ambB,
                rimStrength = 0.34f,
                ambientR = ambR, ambientG = ambG, ambientB = ambB,
                ambientMix = 0.11f,
                contrastBoost = 1.05f,
                saturationScale = 1.02f,
                paperEdgeStrength = 0.30f,
                grainAmplitude = 2
            )
        }
    }

    private fun sampleBackdropAverageRgb(@DrawableRes bgDrawableResId: Int): Triple<Int, Int, Int>? {
        if (bgDrawableResId == 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = 16
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bg = BitmapFactory.decodeResource(context.resources, bgDrawableResId, opts) ?: return null
        val px = IntArray(bg.width * bg.height)
        bg.getPixels(px, 0, bg.width, 0, 0, bg.width, bg.height)
        bg.recycle()
        if (px.isEmpty()) return null
        var sr = 0L
        var sg = 0L
        var sb = 0L
        for (c in px) {
            sr += Color.red(c)
            sg += Color.green(c)
            sb += Color.blue(c)
        }
        val n = px.size
        return Triple((sr / n).toInt(), (sg / n).toInt(), (sb / n).toInt())
    }

    private fun applyLightingAndCollage(src: Bitmap, spec: SceneLightingSpec): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        val alpha = IntArray(w * h) { i -> Color.alpha(px[i]) }
        val out = IntArray(w * h)

        val keepOrig = 1f - spec.ambientMix
        val rimShiftX = when {
            spec.lightDirX > 0.15f -> -1  // light from left: left neighbor is transparent -> sun hits left side
            spec.lightDirX < -0.15f -> 1  // light from right: right neighbor is transparent -> sun hits right side
            else -> 0
        }

        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val a = alpha[i]
                if (a < 8) {
                    out[i] = Color.TRANSPARENT
                    continue
                }

                val c = px[i]
                var r = Color.red(c).toFloat()
                var g = Color.green(c).toFloat()
                var b = Color.blue(c).toFloat()

                // 1. Gentle contrast & saturation tune (preserves skin & textile fidelity 100%)
                r = (r - 128f) * spec.contrastBoost + 128f
                g = (g - 128f) * spec.contrastBoost + 128f
                b = (b - 128f) * spec.contrastBoost + 128f

                if (spec.saturationScale != 1f) {
                    val luma = r * 0.299f + g * 0.587f + b * 0.114f
                    r = luma + (r - luma) * spec.saturationScale
                    g = luma + (g - luma) * spec.saturationScale
                    b = luma + (b - luma) * spec.saturationScale
                }

                // 2. Subtle ambient scene color grading (grounded into the room/sky light)
                r = r * keepOrig + spec.ambientR * spec.ambientMix
                g = g * keepOrig + spec.ambientG * spec.ambientMix
                b = b * keepOrig + spec.ambientB * spec.ambientMix

                // 3. Directional sunlit rim highlight on sun-facing inner contour (1..3px soft feather)
                var rimWeight = 0f
                if (x in 3 until w - 3 && y in 3 until h - 3) {
                    val topOut = alpha[(y - 2) * w + x] < 96
                    val sideOut = when (rimShiftX) {
                        -1 -> alpha[y * w + (x - 2)] < 96 || alpha[y * w + (x - 3)] < 64
                        1 -> alpha[y * w + (x + 2)] < 96 || alpha[y * w + (x + 3)] < 64
                        else -> alpha[y * w + (x - 2)] < 96 || alpha[y * w + (x + 2)] < 96
                    }
                    if (sideOut) {
                        rimWeight = spec.rimStrength
                    } else if (topOut) {
                        rimWeight = spec.rimStrength * 0.55f
                    }

                    // Tactile die-cut matte paper rim along outer 1px edge when paperEdgeStrength > 0
                    if (spec.paperEdgeStrength > 0.01f) {
                        val onOuterEdge = alpha[y * w + (x - 1)] < 110 ||
                            alpha[y * w + (x + 1)] < 110 ||
                            alpha[(y - 1) * w + x] < 110 ||
                            alpha[(y + 1) * w + x] < 110
                        if (onOuterEdge) {
                            val edgeMix = spec.paperEdgeStrength
                            r = r * (1f - edgeMix) + 252f * edgeMix
                            g = g * (1f - edgeMix) + 247f * edgeMix
                            b = b * (1f - edgeMix) + 236f * edgeMix
                        }
                    }
                }

                if (rimWeight > 0f) {
                    r = r * (1f - rimWeight) + spec.rimR * rimWeight
                    g = g * (1f - rimWeight) + spec.rimG * rimWeight
                    b = b * (1f - rimWeight) + spec.rimB * rimWeight
                }

                // 4. Ultra-subtle paper/film micro-grain
                if (spec.grainAmplitude > 0) {
                    val hash = ((x * 374761393 + y * 668265263) ushr 16) and 0xFF
                    val delta = ((hash % (spec.grainAmplitude * 2 + 1)) - spec.grainAmplitude).toFloat()
                    r += delta
                    g += delta
                    b += delta
                }

                out[i] = Color.argb(
                    a,
                    r.roundToInt().coerceIn(0, 255),
                    g.roundToInt().coerceIn(0, 255),
                    b.roundToInt().coerceIn(0, 255)
                )
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun decodeWorkingBitmap(path: String, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val longest = max(bounds.outWidth, bounds.outHeight)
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
        return if (scaled.config == Bitmap.Config.ARGB_8888) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, false).also {
                if (it !== scaled) scaled.recycle()
            }
        }
    }

    fun close() {
        memoryCache.evictAll()
    }
}

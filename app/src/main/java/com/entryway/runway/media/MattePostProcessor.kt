package com.entryway.runway.media

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure matte post-processing, Euclidean distance-transform sticker borders, and FP16 conversion utilities.
 */
internal object MattePostProcessor {
    private const val STICKER_R = 255
    private const val STICKER_G = 253
    private const val STICKER_B = 249

    fun buildCutoutBitmap(
        source: Bitmap,
        matte: FloatArray,
        matteW: Int,
        matteH: Int,
        addStickerBorder: Boolean,
        refinePass: Boolean = false
    ): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val fgAlpha = IntArray(w * h)
        var fgPixelCount = 0
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        val scaleX = (matteW - 1).toFloat() / max(1, w - 1)
        val scaleY = (matteH - 1).toFloat() / max(1, h - 1)
        val edge0 = if (refinePass) 0.36f else 0.25f
        val edge1 = if (refinePass) 0.76f else 0.70f

        for (y in 0 until h) {
            val sy = y * scaleY
            val y0 = sy.toInt().coerceIn(0, matteH - 1)
            val y1 = min(y0 + 1, matteH - 1)
            val wy = sy - y0
            val row0 = y0 * matteW
            val row1 = y1 * matteW

            for (x in 0 until w) {
                val sx = x * scaleX
                val x0 = sx.toInt().coerceIn(0, matteW - 1)
                val x1 = min(x0 + 1, matteW - 1)
                val wx = sx - x0

                val p00 = matte[row0 + x0]
                val p10 = matte[row0 + x1]
                val p01 = matte[row1 + x0]
                val p11 = matte[row1 + x1]

                val top = p00 + (p10 - p00) * wx
                val bottom = p01 + (p11 - p01) * wx
                val prob = top + (bottom - top) * wy

                val idx = y * w + x
                val prevA = if (refinePass) ((srcPixels[idx] ushr 24) and 0xFF) else 255
                val clean = smoothstep(edge0, edge1, prob)
                val a = min(prevA, (clean * 255f).roundToInt().coerceIn(0, 255))
                fgAlpha[idx] = a

                if (a > 24) {
                    if (a > 128) fgPixelCount++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (fgPixelCount < (w * h * 0.002f).toInt().coerceAtLeast(32) || maxX < minX || maxY < minY) {
            throw IllegalStateException("인물이나 옷 피사체를 찾지 못했습니다. 정면에서 전신이 잘 보이게 다시 촬영해 주세요.")
        }

        val fgW = maxX - minX + 1
        val fgH = maxY - minY + 1
        val borderPx = if (addStickerBorder) {
            (min(fgW, fgH) * 0.022f).roundToInt().coerceIn(8, 22)
        } else {
            0
        }
        val pad = borderPx + 10

        val cropLeft = max(0, minX - pad)
        val cropTop = max(0, minY - pad)
        val cropRight = min(w - 1, maxX + pad)
        val cropBottom = min(h - 1, maxY + pad)

        val outW = cropRight - cropLeft + 1
        val outH = cropBottom - cropTop + 1

        val extraLeft = max(0, pad - (minX - cropLeft))
        val extraTop = max(0, pad - (minY - cropTop))
        val extraRight = max(0, pad - (cropRight - maxX))
        val extraBottom = max(0, pad - (cropBottom - maxY))

        val finalW = outW + extraLeft + extraRight
        val finalH = outH + extraTop + extraBottom
        val cropSrc = IntArray(finalW * finalH)
        val cropAlpha = IntArray(finalW * finalH)

        for (y in 0 until outH) {
            val srcRow = (cropTop + y) * w + cropLeft
            val dstRow = (extraTop + y) * finalW + extraLeft
            System.arraycopy(srcPixels, srcRow, cropSrc, dstRow, outW)
            System.arraycopy(fgAlpha, srcRow, cropAlpha, dstRow, outW)
        }

        val outPixels = IntArray(finalW * finalH)
        if (!addStickerBorder) {
            for (i in outPixels.indices) {
                val a = cropAlpha[i]
                if (a > 0) {
                    outPixels[i] = (cropSrc[i] and 0x00FFFFFF) or (a shl 24)
                }
            }
            return Bitmap.createBitmap(outPixels, finalW, finalH, Bitmap.Config.ARGB_8888)
        }

        val distSq = computeEuclideanDistanceSq(cropAlpha, finalW, finalH, threshold = 160)
        val outerEdge = borderPx.toFloat() + 1.0f
        val innerEdge = max(0f, borderPx.toFloat() - 1.1f)

        for (i in outPixels.indices) {
            val fa = cropAlpha[i]
            val dSq = distSq[i]
            val borderAlpha = if (dSq == 0f) {
                255
            } else if (dSq <= outerEdge * outerEdge) {
                val dist = sqrt(dSq)
                (smoothstep(outerEdge, innerEdge, dist) * 255f).roundToInt().coerceIn(0, 255)
            } else {
                0
            }

            if (borderAlpha == 0 && fa == 0) continue

            if (fa >= 254) {
                outPixels[i] = cropSrc[i] or (0xFF shl 24)
            } else if (fa == 0) {
                outPixels[i] = Color.argb(borderAlpha, STICKER_R, STICKER_G, STICKER_B)
            } else {
                val c = cropSrc[i]
                val sr = (c ushr 16) and 0xFF
                val sg = (c ushr 8) and 0xFF
                val sb = c and 0xFF
                val t = fa / 255f
                val outR = (sr * t + STICKER_R * (1f - t)).roundToInt().coerceIn(0, 255)
                val outG = (sg * t + STICKER_G * (1f - t)).roundToInt().coerceIn(0, 255)
                val outB = (sb * t + STICKER_B * (1f - t)).roundToInt().coerceIn(0, 255)
                val outA = max(borderAlpha, fa)
                outPixels[i] = Color.argb(outA, outR, outG, outB)
            }
        }

        return Bitmap.createBitmap(outPixels, finalW, finalH, Bitmap.Config.ARGB_8888)
    }

    fun computeEuclideanDistanceSq(
        alpha: IntArray,
        w: Int,
        h: Int,
        threshold: Int
    ): FloatArray {
        val inf = 1e12f
        val d = FloatArray(w * h) { i -> if (alpha[i] >= threshold) 0f else inf }

        val maxDim = max(w, h)
        val v = IntArray(maxDim)
        val z = FloatArray(maxDim + 1)
        val f = FloatArray(maxDim)

        for (x in 0 until w) {
            for (y in 0 until h) {
                f[y] = d[y * w + x]
            }
            edt1d(f, h, v, z)
            for (y in 0 until h) {
                d[y * w + x] = f[y]
            }
        }

        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                f[x] = d[offset + x]
            }
            edt1d(f, w, v, z)
            for (x in 0 until w) {
                d[offset + x] = f[x]
            }
        }
        return d
    }

    fun edt1d(f: FloatArray, n: Int, v: IntArray, z: FloatArray) {
        var k = 0
        v[0] = 0
        z[0] = Float.NEGATIVE_INFINITY
        z[1] = Float.POSITIVE_INFINITY

        for (q in 1 until n) {
            var s: Float
            while (true) {
                val r = v[k]
                s = ((f[q] + q * q) - (f[r] + r * r)) / (2f * (q - r))
                if (s > z[k]) break
                k--
                if (k < 0) {
                    k = 0
                    break
                }
            }
            k++
            v[k] = q
            z[k] = s
            z[k + 1] = Float.POSITIVE_INFINITY
        }

        val src = f.copyOf(n)
        var idx = 0
        for (q in 0 until n) {
            while (z[idx + 1] < q) {
                idx++
            }
            val r = v[idx]
            val delta = (q - r).toFloat()
            f[q] = min(1e12f, delta * delta + src[r])
        }
    }

    fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge0 == edge1) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = max(1, (w * ratio).roundToInt())
        val targetH = max(1, (h * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }


    fun floatToHalf(value: Float): Short {
        val bits = java.lang.Float.floatToRawIntBits(value)
        val sign = (bits ushr 16) and 0x8000
        var valBits = (bits and 0x7FFFFFFF) + 0x1000
        if (valBits >= 0x47800000) {
            return if ((bits and 0x7FFFFFFF) >= 0x47800000) {
                if (valBits < 0x7F800000) (sign or 0x7C00).toShort()
                else (sign or 0x7C00 or ((bits and 0x007FFFFF) ushr 13)).toShort()
            } else {
                (sign or 0x7BFF).toShort()
            }
        }
        if (valBits >= 0x38800000) {
            return (sign or ((valBits - 0x38000000) ushr 13)).toShort()
        }
        if (valBits < 0x33000000) {
            return sign.toShort()
        }
        valBits = (bits and 0x7FFFFFFF) ushr 23
        return (sign or ((((bits and 0x7FFFFF) or 0x800000) + (0x800000 ushr (valBits - 102))) ushr (126 - valBits))).toShort()
    }

    fun halfToFloat(half: Short): Float {
        val h = half.toInt() and 0xFFFF
        var mant = h and 0x03FF
        var exp = h and 0x7C00
        if (exp == 0x7C00) {
            exp = 0x3FC00
        } else if (exp != 0) {
            exp += 0x1C000
            if (mant == 0 && exp > 0x1C400) {
                return java.lang.Float.intBitsToFloat(((h and 0x8000) shl 16) or (exp shl 13) or 0x3FF)
            }
        } else if (mant != 0) {
            exp = 0x1C400
            do {
                mant = mant shl 1
                exp -= 0x400
            } while ((mant and 0x400) == 0)
            mant = mant and 0x3FF
        }
        return java.lang.Float.intBitsToFloat(((h and 0x8000) shl 16) or ((exp or mant) shl 13))
    }
}

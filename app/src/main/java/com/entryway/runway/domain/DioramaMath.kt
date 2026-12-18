package com.entryway.runway.domain

/**
 * Pure geometry and parallax math for multiplane 2.5D diorama stages.
 * Zero Android/Compose dependencies so invariants can be verified directly in JUnit.
 */
object DioramaMath {

    data class PanoramaSize(
        val width: Float,
        val height: Float
    )

    fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction

    fun computePanoramaSize(availW: Float, availH: Float, aspect: Float): PanoramaSize {
        val safeAspect = aspect.coerceAtLeast(0.1f)
        val h = maxOf(availH, availW / safeAspect)
        return PanoramaSize(width = h * safeAspect, height = h)
    }

    fun computeMaxLayerShiftPx(panoWPx: Float, baseScale: Float, winWPx: Float): Float =
        ((panoWPx * baseScale - winWPx) / 2f).coerceAtLeast(0f) * 0.88f

    fun computePanBasePx(
        viewX: Float,
        maxLayerShiftPx: Float,
        maxParallaxFactor: Float = 1.14f
    ): Float {
        val safeFactor = maxParallaxFactor.coerceAtLeast(0.01f)
        return -viewX.coerceIn(-1f, 1f) * (maxLayerShiftPx / safeFactor)
    }

    fun computeL4DropPx(panoHPx: Float, dropFraction: Float): Float =
        panoHPx * 0.18f * dropFraction.coerceIn(0f, 1f)

    fun stepExponentialSmoothing(
        current: Float,
        target: Float,
        speed: Float,
        dtSec: Float
    ): Float {
        val clampedDt = dtSec.coerceIn(0f, 0.05f)
        if (clampedDt == 0f || speed <= 0f) return current
        val alpha = 1f - kotlin.math.exp(-speed * clampedDt)
        return current + (target - current) * alpha
    }
}

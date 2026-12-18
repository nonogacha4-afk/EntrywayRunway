package com.entryway.runway

import com.entryway.runway.domain.DioramaMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DioramaMathTest {

    @Test
    fun lerpFloat_returnsEndpointsAndMidpoint() {
        assertEquals(10f, DioramaMath.lerpFloat(10f, 30f, 0f), 1e-5f)
        assertEquals(30f, DioramaMath.lerpFloat(10f, 30f, 1f), 1e-5f)
        assertEquals(20f, DioramaMath.lerpFloat(10f, 30f, 0.5f), 1e-5f)
    }

    @Test
    fun computePanoramaSize_handlesSquareAndWideAspects() {
        // Portrait expanded (~411x620): 1:1 returns 620x620; 1.5:1 returns 930x620
        val square = DioramaMath.computePanoramaSize(availW = 411f, availH = 620f, aspect = 1.0f)
        assertEquals(620f, square.width, 1e-4f)
        assertEquals(620f, square.height, 1e-4f)

        val wide = DioramaMath.computePanoramaSize(availW = 411f, availH = 620f, aspect = 1.5f)
        assertEquals(930f, wide.width, 1e-4f)
        assertEquals(620f, wide.height, 1e-4f)

        // Collapsed (~411x355): 1.5:1 expands height to fit availW/1.5 or availH (whichever larger)
        val collapsedWide = DioramaMath.computePanoramaSize(availW = 411f, availH = 355f, aspect = 1.5f)
        assertEquals(355f, collapsedWide.height, 1e-4f)
        assertEquals(355f * 1.5f, collapsedWide.width, 1e-4f)
    }

    @Test
    fun computeMaxLayerShiftPx_neverNegativeAndWideIsOver2xSquare() {
        assertEquals(0f, DioramaMath.computeMaxLayerShiftPx(panoWPx = 400f, baseScale = 1.0f, winWPx = 500f), 1e-5f)

        val squareShift = DioramaMath.computeMaxLayerShiftPx(panoWPx = 620f, baseScale = 1.04f, winWPx = 411f)
        val wideShift = DioramaMath.computeMaxLayerShiftPx(panoWPx = 930f, baseScale = 1.04f, winWPx = 411f)
        assertTrue(squareShift > 0f)
        assertTrue("Expected wide shift ($wideShift) > 2x square ($squareShift)", wideShift > squareShift * 2f)
    }

    @Test
    fun computePanBasePx_clampsInputAndPreservesZeroEdgeGapInvariant() {
        val maxShift = DioramaMath.computeMaxLayerShiftPx(panoWPx = 930f, baseScale = 1.04f, winWPx = 411f)
        val atExtremeLeft = DioramaMath.computePanBasePx(viewX = -2.5f, maxLayerShiftPx = maxShift, maxParallaxFactor = 1.14f)
        val atRight = DioramaMath.computePanBasePx(viewX = 1.0f, maxLayerShiftPx = maxShift, maxParallaxFactor = 1.14f)

        // Even fastest foreground layer (1.14x) stays strictly within maxLayerShiftPx
        assertEquals(maxShift, abs(atExtremeLeft * 1.14f), 1e-3f)
        assertEquals(maxShift, abs(atRight * 1.14f), 1e-3f)
        assertTrue(atExtremeLeft > 0f)
        assertTrue(atRight < 0f)
    }

    @Test
    fun computeL4DropPx_clampsFractionToZeroAndPointOneEight() {
        assertEquals(0f, DioramaMath.computeL4DropPx(panoHPx = 1000f, dropFraction = -0.2f), 1e-5f)
        assertEquals(180f, DioramaMath.computeL4DropPx(panoHPx = 1000f, dropFraction = 1.0f), 1e-5f)
        assertEquals(180f, DioramaMath.computeL4DropPx(panoHPx = 1000f, dropFraction = 1.4f), 1e-5f)
    }

    @Test
    fun stepExponentialSmoothing_handlesZeroOrNegativeDtAndNeverOvershoots() {
        assertEquals(0.2f, DioramaMath.stepExponentialSmoothing(0.2f, 1.0f, 10f, 0f), 1e-6f)
        assertEquals(0.2f, DioramaMath.stepExponentialSmoothing(0.2f, 1.0f, 10f, -0.016f), 1e-6f)

        val stepped = DioramaMath.stepExponentialSmoothing(0.2f, 1.0f, 10f, 1f / 60f)
        assertTrue(stepped > 0.2f && stepped < 1.0f)

        // Large dt is clamped to 0.05s so resume spikes never jump to target instantly
        val spike = DioramaMath.stepExponentialSmoothing(0f, 1.0f, 10f, 10f)
        val clamped = DioramaMath.stepExponentialSmoothing(0f, 1.0f, 10f, 0.05f)
        assertEquals(clamped, spike, 1e-6f)
        assertTrue(spike < 1.0f)
    }

    @Test
    fun stepExponentialSmoothing_isFrameRateInvariant() {
        val one60HzStep = DioramaMath.stepExponentialSmoothing(0f, 1.0f, 10f, 1f / 60f)
        val half120Hz = DioramaMath.stepExponentialSmoothing(0f, 1.0f, 10f, 1f / 120f)
        val two120HzSteps = DioramaMath.stepExponentialSmoothing(half120Hz, 1.0f, 10f, 1f / 120f)
        assertEquals(one60HzStep, two120HzSteps, 1e-5f)
    }
}

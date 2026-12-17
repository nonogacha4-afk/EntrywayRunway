package com.entryway.runway

import com.entryway.runway.media.MattePostProcessor
import org.junit.Assert.assertEquals
import org.junit.Test

class MatteMathTest {

    @Test
    fun smoothstep_clampsAndInterpolatesMidpoint() {
        assertEquals(0f, MattePostProcessor.smoothstep(0.2f, 0.8f, 0.1f), 1e-5f)
        assertEquals(1f, MattePostProcessor.smoothstep(0.2f, 0.8f, 0.9f), 1e-5f)
        assertEquals(0.5f, MattePostProcessor.smoothstep(0.2f, 0.8f, 0.5f), 1e-5f)
    }

    @Test
    fun floatToHalf_and_halfToFloat_roundTripKeyValues() {
        val samples = floatArrayOf(0f, 1f, -2.5f, 0.125f, 65504f)
        for (v in samples) {
            val h = MattePostProcessor.floatToHalf(v)
            val back = MattePostProcessor.halfToFloat(h)
            assertEquals("Round-trip mismatch for $v", v, back, 1e-3f)
        }
    }

    @Test
    fun computeEuclideanDistanceSq_singleCenterSeedProducesExactSqDistances() {
        val w = 5
        val h = 5
        val alpha = IntArray(w * h)
        alpha[2 * w + 2] = 255 // single seed at (2, 2)

        val distSq = MattePostProcessor.computeEuclideanDistanceSq(alpha, w, h, threshold = 160)
        // Center seed = 0, axial neighbors (2,1) = 1, corners (0,0) = 2^2 + 2^2 = 8
        assertEquals(0f, distSq[2 * w + 2], 1e-4f)
        assertEquals(1f, distSq[1 * w + 2], 1e-4f)
        assertEquals(2f, distSq[1 * w + 1], 1e-4f)
        assertEquals(8f, distSq[0], 1e-4f)
        assertEquals(8f, distSq[4 * w + 4], 1e-4f)
    }

    @Test
    fun computeEuclideanDistanceSq_fullyOpaqueMaskHasAllZeroDistances() {
        val alpha = IntArray(16) { 255 }
        val distSq = MattePostProcessor.computeEuclideanDistanceSq(alpha, w = 4, h = 4, threshold = 160)
        for (v in distSq) {
            assertEquals(0f, v, 1e-5f)
        }
    }
}

package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltShadowTest {
    @Test
    fun neutralRestingPoseKeepsDefaultBottomRightShadow() {
        val tracker = TiltShadowTracker()
        val first = tracker.onOrientation(pitchDeg = 52f, rollDeg = 3f)
        assertEquals(0f, first.dxDp, 0.0001f)
        assertEquals(0f, first.dyDp, 0.0001f)

        repeat(8) {
            val settled = tracker.onOrientation(pitchDeg = 52f, rollDeg = 3f)
            assertEquals(0f, settled.dxDp, 0.05f)
            assertEquals(0f, settled.dyDp, 0.05f)
        }

        val (x, y) = TiltShadow.defaultOffsetDp(6f, TiltShadowDelta())
        assertEquals(6f, x, 0.0001f)
        assertEquals(6f, y, 0.0001f)
    }

    @Test
    fun tiltingShiftsShadowAwayFromUpperLeftLight() {
        val right = TiltShadow.deltaFromTilt(pitchDeltaDeg = 0f, rollDeltaDeg = 8f)
        assertTrue(right.dxDp > 0f)
        assertEquals(0f, right.dyDp, 0.0001f)

        val left = TiltShadow.deltaFromTilt(pitchDeltaDeg = 0f, rollDeltaDeg = -8f)
        assertTrue(left.dxDp < 0f)

        val down = TiltShadow.deltaFromTilt(pitchDeltaDeg = 8f, rollDeltaDeg = 0f)
        assertTrue(down.dyDp > 0f)
        assertEquals(0f, down.dxDp, 0.0001f)

        val up = TiltShadow.deltaFromTilt(pitchDeltaDeg = -8f, rollDeltaDeg = 0f)
        assertTrue(up.dyDp < 0f)
    }

    @Test
    fun trackerTiltsFollowTheSamePhysicalDirections() {
        val tracker = TiltShadowTracker(smoothAlpha = 1f, baselineDrift = 0f)
        tracker.onOrientation(pitchDeg = 50f, rollDeg = 0f)

        val right = tracker.onOrientation(pitchDeg = 50f, rollDeg = 10f)
        assertTrue(right.dxDp > 0f)

        val leftTracker = TiltShadowTracker(smoothAlpha = 1f, baselineDrift = 0f)
        leftTracker.onOrientation(pitchDeg = 50f, rollDeg = 0f)
        val left = leftTracker.onOrientation(pitchDeg = 50f, rollDeg = -10f)
        assertTrue(left.dxDp < 0f)

        val pitchTracker = TiltShadowTracker(smoothAlpha = 1f, baselineDrift = 0f)
        pitchTracker.onOrientation(pitchDeg = 50f, rollDeg = 0f)
        val pitched = pitchTracker.onOrientation(pitchDeg = 60f, rollDeg = 0f)
        assertTrue(pitched.dyDp > 0f)
    }

    @Test
    fun extremeTiltsAreClamped() {
        val extreme = TiltShadow.deltaFromTilt(pitchDeltaDeg = 80f, rollDeltaDeg = -90f)
        assertEquals(-TiltShadow.MAX_DELTA_DP, extreme.dxDp, 0.0001f)
        assertEquals(TiltShadow.MAX_DELTA_DP, extreme.dyDp, 0.0001f)

        val tracker = TiltShadowTracker(smoothAlpha = 1f, baselineDrift = 0f)
        tracker.onOrientation(pitchDeg = 45f, rollDeg = 0f)
        val clamped = tracker.onOrientation(pitchDeg = 140f, rollDeg = 120f)
        assertEquals(TiltShadow.MAX_DELTA_DP, clamped.dxDp, 0.0001f)
        assertEquals(TiltShadow.MAX_DELTA_DP, clamped.dyDp, 0.0001f)
    }

    @Test
    fun gravityRightEdgeDownIncreasesRoll() {
        val flat = TiltShadow.anglesFromGravity(0f, 0f, 9.81f)
        val rightDown = TiltShadow.anglesFromGravity(4f, 0f, 8.5f)
        assertTrue(rightDown.rollDeg > flat.rollDeg)
    }
}

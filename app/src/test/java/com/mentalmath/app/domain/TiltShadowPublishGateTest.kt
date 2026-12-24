package com.mentalmath.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltShadowPublishGateTest {
    @Test
    fun stillPhonePublishesNothingAfterTheFirstSample() {
        val gate = TiltShadowPublishGate()
        val rest = TiltShadowDelta(dxDp = 0.01f, dyDp = -0.02f)
        gate.reset(nowMs = 0L)
        assertNull(
            "reset already published the resting pose",
            gate.accept(rest, nowMs = 40L),
        )

        repeat(40) { index ->
            val jitter = TiltShadowDelta(
                dxDp = 0.01f + (index % 3) * 0.01f,
                dyDp = -0.02f + (index % 2) * 0.01f,
            )
            assertNull(
                "held-still sample $index should stay inside the deadzone",
                gate.accept(jitter, nowMs = 40L * (index + 1)),
            )
        }
        assertEquals(0f, gate.lastPublished().dxDp, 0.0001f)
        assertEquals(0f, gate.lastPublished().dyDp, 0.0001f)
    }

    @Test
    fun throttleDropsSamplesInsideTheMinimumInterval() {
        val gate = TiltShadowPublishGate(minIntervalMs = 33L, deadzoneDp = 0.08f)
        gate.reset(nowMs = 0L)
        assertNotNull(gate.accept(TiltShadowDelta(1f, 0f), nowMs = 40L))
        assertNull(gate.accept(TiltShadowDelta(2f, 0f), nowMs = 50L))
        val later = gate.accept(TiltShadowDelta(2f, 0f), nowMs = 73L)
        assertNotNull(later)
        assertEquals(2f, later!!.dxDp, 0.0001f)
    }

    @Test
    fun movementBeyondDeadzoneIsPublishedAfterTheInterval() {
        val gate = TiltShadowPublishGate()
        gate.reset(nowMs = 0L)
        val moved = gate.accept(TiltShadowDelta(dxDp = 0.2f, dyDp = 0f), nowMs = 40L)
        assertNotNull(moved)
        assertEquals(0.2f, moved!!.dxDp, 0.0001f)
        assertTrue(TiltShadow.withinDeadzone(TiltShadowDelta(), TiltShadowDelta(0.07f, 0.07f)))
        assertTrue(!TiltShadow.withinDeadzone(TiltShadowDelta(), TiltShadowDelta(0.09f, 0f)))
    }

    @Test
    fun forcePublishAlwaysEmitsEvenInsideDeadzone() {
        val gate = TiltShadowPublishGate()
        gate.reset(nowMs = 0L)
        gate.accept(TiltShadowDelta(0.4f, 0.2f), nowMs = 40L)
        val forced = gate.accept(TiltShadowDelta(), nowMs = 41L, force = true)
        assertNotNull(forced)
        assertEquals(0f, forced!!.dxDp, 0.0001f)
        assertEquals(0f, forced.dyDp, 0.0001f)
    }
}

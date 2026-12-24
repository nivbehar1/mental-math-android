package com.mentalmath.app.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class TiltShadowDelta(
    val dxDp: Float = 0f,
    val dyDp: Float = 0f,
)

data class TiltAngles(
    val pitchDeg: Float,
    val rollDeg: Float,
)

object TiltShadow {
    const val MAX_DELTA_DP = 3.5f
    const val GAIN_DP_PER_DEG = 0.28f
    const val SMOOTH_ALPHA = 0.18f
    const val BASELINE_DRIFT = 0.012f
    const val DEADZONE_DP = 0.08f
    const val MIN_PUBLISH_INTERVAL_MS = 33L

    fun anglesFromGravity(gx: Float, gy: Float, gz: Float): TiltAngles {
        val roll = Math.toDegrees(atan2(gx.toDouble(), gz.toDouble())).toFloat()
        val pitch = Math.toDegrees(atan2((-gy).toDouble(), hypot(gx.toDouble(), gz.toDouble()))).toFloat()
        return TiltAngles(pitchDeg = pitch, rollDeg = roll)
    }

    fun deltaFromTilt(
        pitchDeltaDeg: Float,
        rollDeltaDeg: Float,
        maxDeltaDp: Float = MAX_DELTA_DP,
        gainDpPerDeg: Float = GAIN_DP_PER_DEG,
    ): TiltShadowDelta {
        val dx = (rollDeltaDeg * gainDpPerDeg).coerceIn(-maxDeltaDp, maxDeltaDp)
        val dy = (pitchDeltaDeg * gainDpPerDeg).coerceIn(-maxDeltaDp, maxDeltaDp)
        return TiltShadowDelta(dxDp = dx, dyDp = dy)
    }

    fun defaultOffsetDp(defaultDp: Float, delta: TiltShadowDelta): Pair<Float, Float> =
        (defaultDp + delta.dxDp) to (defaultDp + delta.dyDp)

    fun withinDeadzone(
        previous: TiltShadowDelta,
        next: TiltShadowDelta,
        deadzoneDp: Float = DEADZONE_DP,
    ): Boolean =
        abs(next.dxDp - previous.dxDp) < deadzoneDp &&
            abs(next.dyDp - previous.dyDp) < deadzoneDp
}

/**
 * Drops sensor samples that arrive too quickly or barely move the shadow.
 * A still phone therefore produces zero published updates.
 */
class TiltShadowPublishGate(
    private val minIntervalMs: Long = TiltShadow.MIN_PUBLISH_INTERVAL_MS,
    private val deadzoneDp: Float = TiltShadow.DEADZONE_DP,
) {
    private var lastPublished = TiltShadowDelta()
    private var lastPublishAtMs = Long.MIN_VALUE / 4
    private var hasPublished = false

    fun reset(nowMs: Long = 0L) {
        lastPublished = TiltShadowDelta()
        lastPublishAtMs = nowMs
        hasPublished = true
    }

    fun accept(next: TiltShadowDelta, nowMs: Long, force: Boolean = false): TiltShadowDelta? {
        if (!force && hasPublished) {
            if (nowMs - lastPublishAtMs < minIntervalMs) return null
            if (TiltShadow.withinDeadzone(lastPublished, next, deadzoneDp)) return null
        }
        lastPublished = next
        lastPublishAtMs = nowMs
        hasPublished = true
        return next
    }

    fun lastPublished(): TiltShadowDelta = lastPublished
}

class TiltShadowTracker(
    private val maxDeltaDp: Float = TiltShadow.MAX_DELTA_DP,
    private val gainDpPerDeg: Float = TiltShadow.GAIN_DP_PER_DEG,
    private val smoothAlpha: Float = TiltShadow.SMOOTH_ALPHA,
    private val baselineDrift: Float = TiltShadow.BASELINE_DRIFT,
) {
    private var hasBaseline = false
    private var baselinePitch = 0f
    private var baselineRoll = 0f
    private var smoothDx = 0f
    private var smoothDy = 0f

    fun reset() {
        hasBaseline = false
        baselinePitch = 0f
        baselineRoll = 0f
        smoothDx = 0f
        smoothDy = 0f
    }

    fun onOrientation(pitchDeg: Float, rollDeg: Float): TiltShadowDelta {
        if (!hasBaseline) {
            baselinePitch = pitchDeg
            baselineRoll = rollDeg
            hasBaseline = true
            smoothDx = 0f
            smoothDy = 0f
            return TiltShadowDelta()
        }
        baselinePitch += baselineDrift * (pitchDeg - baselinePitch)
        baselineRoll += baselineDrift * (rollDeg - baselineRoll)
        val target = TiltShadow.deltaFromTilt(
            pitchDeltaDeg = pitchDeg - baselinePitch,
            rollDeltaDeg = rollDeg - baselineRoll,
            maxDeltaDp = maxDeltaDp,
            gainDpPerDeg = gainDpPerDeg,
        )
        smoothDx += smoothAlpha * (target.dxDp - smoothDx)
        smoothDy += smoothAlpha * (target.dyDp - smoothDy)
        return TiltShadowDelta(
            dxDp = smoothDx.coerceIn(-maxDeltaDp, maxDeltaDp),
            dyDp = smoothDy.coerceIn(-maxDeltaDp, maxDeltaDp),
        )
    }

    fun onGravity(gx: Float, gy: Float, gz: Float): TiltShadowDelta {
        val angles = TiltShadow.anglesFromGravity(gx, gy, gz)
        return onOrientation(angles.pitchDeg, angles.rollDeg)
    }
}

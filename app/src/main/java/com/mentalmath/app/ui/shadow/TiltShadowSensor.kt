package com.mentalmath.app.ui.shadow

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.mentalmath.app.domain.TiltShadowDelta
import com.mentalmath.app.domain.TiltShadowPublishGate
import com.mentalmath.app.domain.TiltShadowTracker

class TiltShadowSensor(
    context: Context,
    private val onDelta: (TiltShadowDelta) -> Unit,
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val tracker = TiltShadowTracker()
    private val gate = TiltShadowPublishGate()
    private val rotationMatrix = FloatArray(9)
    private val gravity = FloatArray(3)
    private val handler = Handler(Looper.getMainLooper())
    private var activeSensor: Sensor? = null
    private var listening = false

    fun start() {
        if (listening) return
        tracker.reset()
        gate.reset(SystemClock.uptimeMillis())
        onDelta(TiltShadowDelta())
        val manager = sensorManager ?: return
        val sensor = pickSensor(manager) ?: return
        activeSensor = sensor
        listening = try {
            manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI, handler)
        } catch (_: Throwable) {
            false
        }
        if (!listening) activeSensor = null
    }

    fun stop() {
        if (!listening) {
            tracker.reset()
            gate.reset(SystemClock.uptimeMillis())
            onDelta(TiltShadowDelta())
            return
        }
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Throwable) {
        }
        listening = false
        activeSensor = null
        tracker.reset()
        gate.reset(SystemClock.uptimeMillis())
        onDelta(TiltShadowDelta())
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val sensorEvent = event ?: return
        val values = sensorEvent.values ?: return
        try {
            val delta = when (sensorEvent.sensor?.type) {
                Sensor.TYPE_GAME_ROTATION_VECTOR,
                Sensor.TYPE_ROTATION_VECTOR,
                -> fromRotationVector(values)
                Sensor.TYPE_GRAVITY,
                Sensor.TYPE_ACCELEROMETER,
                -> {
                    if (values.size < 3) return
                    tracker.onGravity(values[0], values[1], values[2])
                }
                else -> return
            }
            val published = gate.accept(delta, SystemClock.uptimeMillis()) ?: return
            onDelta(published)
        } catch (_: Throwable) {
            val published = gate.accept(TiltShadowDelta(), SystemClock.uptimeMillis(), force = true)
            if (published != null) onDelta(published)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun fromRotationVector(values: FloatArray): TiltShadowDelta {
        SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
        gravity[0] = rotationMatrix[6] * SensorManager.GRAVITY_EARTH
        gravity[1] = rotationMatrix[7] * SensorManager.GRAVITY_EARTH
        gravity[2] = rotationMatrix[8] * SensorManager.GRAVITY_EARTH
        return tracker.onGravity(gravity[0], gravity[1], gravity[2])
    }

    private fun pickSensor(manager: SensorManager): Sensor? =
        manager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
}

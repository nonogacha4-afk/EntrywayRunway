package com.entryway.runway.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Lifecycle-aware, permission-free 2.5D tilt parallax sensor.
 * Uses TYPE_GRAVITY (falling back to TYPE_ACCELEROMETER) with low-pass smoothing
 * centered around a natural handheld viewing angle so hand tremor never causes jitter.
 * Returns normalized Offset(x in -1f..1f, y in -1f..1f).
 */
@Composable
fun rememberTiltParallax(): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var smoothX = 0f
        var smoothY = 0f
        val alpha = 0.18f
        val baselineY = 6.5f
        val tiltRange = 2.4f
        var registered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values.getOrNull(0) ?: return
                val rawY = event.values.getOrNull(1) ?: return
                val targetX = (-rawX / tiltRange).coerceIn(-1f, 1f)
                val targetY = ((rawY - baselineY) / tiltRange).coerceIn(-1f, 1f)
                smoothX += (targetX - smoothX) * alpha
                smoothY += (targetY - smoothY) * alpha
                val clampedX = smoothX.coerceIn(-1f, 1f)
                val clampedY = smoothY.coerceIn(-1f, 1f)
                val prev = tiltState.value
                if (kotlin.math.abs(clampedX - prev.x) > 0.004f || kotlin.math.abs(clampedY - prev.y) > 0.004f) {
                    tiltState.value = Offset(x = clampedX, y = clampedY)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun registerIfNeeded() {
            if (!registered) {
                registered = sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }

        fun unregisterIfNeeded() {
            if (registered) {
                sensorManager.unregisterListener(listener)
                registered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            registerIfNeeded()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> registerIfNeeded()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> unregisterIfNeeded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterIfNeeded()
        }
    }

    return tiltState
}

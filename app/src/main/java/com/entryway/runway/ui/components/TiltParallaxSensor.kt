package com.entryway.runway.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.entryway.runway.domain.DioramaMath
import kotlinx.coroutines.isActive
import kotlin.math.abs

private class TiltTargetHolder {
    @Volatile var targetX: Float = 0f
    @Volatile var targetY: Float = 0f
}

/**
 * Lifecycle-aware, permission-free 2.5D tilt parallax sensor.
 * Samples TYPE_GRAVITY (falling back to TYPE_ACCELEROMETER) at SENSOR_DELAY_GAME
 * and smoothly interpolates on every display vsync frame (60-120fps) via exponential
 * smoothing so left/right handheld tilting has zero staircase stutter.
 * Returns normalized Offset(x in -1f..1f, y in -1f..1f).
 */
@Composable
fun rememberTiltParallax(): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }
    val targetHolder = remember { TiltTargetHolder() }

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        val baselineY = 6.5f
        val tiltRange = 2.4f
        var registered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values.getOrNull(0) ?: return
                val rawY = event.values.getOrNull(1) ?: return
                targetHolder.targetX = (-rawX / tiltRange).coerceIn(-1f, 1f)
                targetHolder.targetY = ((rawY - baselineY) / tiltRange).coerceIn(-1f, 1f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun registerIfNeeded() {
            if (!registered) {
                registered = sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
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

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var curX = tiltState.value.x
            var curY = tiltState.value.y
            var prevNanos = 0L
            while (isActive) {
                withFrameNanos { frameNanos ->
                    if (prevNanos == 0L) {
                        prevNanos = frameNanos
                        return@withFrameNanos
                    }
                    val dtSec = (frameNanos - prevNanos) / 1_000_000_000f
                    prevNanos = frameNanos
                    val nextX = DioramaMath.stepExponentialSmoothing(curX, targetHolder.targetX, speed = 10f, dtSec = dtSec)
                    val nextY = DioramaMath.stepExponentialSmoothing(curY, targetHolder.targetY, speed = 10f, dtSec = dtSec)
                    curX = nextX.coerceIn(-1f, 1f)
                    curY = nextY.coerceIn(-1f, 1f)
                    val prev = tiltState.value
                    if (abs(curX - prev.x) > 0.0005f || abs(curY - prev.y) > 0.0005f) {
                        tiltState.value = Offset(x = curX, y = curY)
                    }
                }
            }
        }
    }

    return tiltState
}

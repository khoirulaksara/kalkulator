package com.example.kalkulator.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt

/**
 * Emits an event whenever the device experiences a deliberate shake gesture.
 *
 * Automatically registers and unregisters the accelerometer [SensorEventListener]
 * with the collector's coroutine lifecycle to avoid battery drain and memory leaks.
 */
fun Context.shakeEvents(
    thresholdG: Float = DEFAULT_SHAKE_THRESHOLD_G,
    cooldownMs: Long = DEFAULT_SHAKE_COOLDOWN_MS,
): Flow<Unit> = callbackFlow {
    val sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    if (sensorManager == null || accelerometer == null) {
        close()
        return@callbackFlow
    }

    var lastShakeTimestamp = 0L

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val gX = event.values[0] / SensorManager.GRAVITY_EARTH
            val gY = event.values[1] / SensorManager.GRAVITY_EARTH
            val gZ = event.values[2] / SensorManager.GRAVITY_EARTH
            val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

            if (gForce < thresholdG) return

            val now = SystemClock.elapsedRealtime()
            if (now - lastShakeTimestamp < cooldownMs) return

            lastShakeTimestamp = now
            trySend(Unit)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)

    awaitClose {
        sensorManager.unregisterListener(listener)
    }
}

private const val DEFAULT_SHAKE_THRESHOLD_G = 2.3f
private const val DEFAULT_SHAKE_COOLDOWN_MS = 1_000L

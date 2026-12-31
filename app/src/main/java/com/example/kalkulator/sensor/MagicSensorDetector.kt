package com.example.kalkulator.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.example.kalkulator.domain.MagicTriggerMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.sqrt

fun Context.hasProximitySensor(): Boolean {
    val sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
    return sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null
}

/**
 * Lifecycle-aware multi-sensor detector for Magic Kalkulator trigger modes.
 *
 * Automatically unregisters all hardware [SensorEventListener]s when the collecting
 * coroutine stops (e.g., when the app moves to the background or the mode changes).
 */
fun Context.magicTriggerEvents(
    mode: MagicTriggerMode,
    isWindowFocused: () -> Boolean = { true },
): Flow<Unit> = callbackFlow {
    val sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    if (sensorManager == null) {
        close()
        return@callbackFlow
    }

    val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    val proximityNearThreshold = proximity?.let { min(it.maximumRange, 5f) } ?: 5f
    var isNear = false
    var wasFaceDown = false
    var lastTriggerMs = 0L
    var shakeCount = 0
    var lastShakePeakMs = 0L
    var proximityDebounceJob: Job? = null

    fun emitWithCooldown(cooldownMs: Long = DEFAULT_COOLDOWN_MS) {
        if (!isWindowFocused()) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerMs < cooldownMs) return
        lastTriggerMs = now
        shakeCount = 0
        trySend(Unit)
    }

    fun recordShakePeak(requiredPeaks: Int) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastShakePeakMs < MIN_SHAKE_PEAK_GAP_MS) return
        if (now - lastShakePeakMs > SHAKE_WINDOW_MS) {
            shakeCount = 0
        }
        lastShakePeakMs = now
        shakeCount += 1
        if (shakeCount >= requiredPeaks) {
            emitWithCooldown()
        }
    }

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_PROXIMITY -> {
                    val distance = event.values[0]
                    val nearNow = distance < proximityNearThreshold
                    isNear = nearNow

                    if (mode == MagicTriggerMode.PROXIMITY_WAVE) {
                        if (nearNow) {
                            if (proximityDebounceJob?.isActive != true) {
                                proximityDebounceJob = launch {
                                    delay(PROXIMITY_HOLD_MS)
                                    if (isNear) {
                                        emitWithCooldown()
                                    }
                                }
                            }
                        } else {
                            proximityDebounceJob?.cancel()
                            proximityDebounceJob = null
                        }
                    }
                }

                Sensor.TYPE_ACCELEROMETER -> {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val gX = x / SensorManager.GRAVITY_EARTH
                    val gY = y / SensorManager.GRAVITY_EARTH
                    val gZ = z / SensorManager.GRAVITY_EARTH
                    val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

                    when (mode) {
                        MagicTriggerMode.SHAKE -> {
                            if (gForce >= SHAKE_THRESHOLD_G) {
                                recordShakePeak(REQUIRED_SHAKE_PEAKS)
                            }
                        }

                        MagicTriggerMode.PROXIMITY_AND_SHAKE -> {
                            if (isNear && gForce >= COMBO_SHAKE_THRESHOLD_G) {
                                recordShakePeak(REQUIRED_COMBO_SHAKE_PEAKS)
                            } else if (!isNear) {
                                shakeCount = 0
                            }
                        }

                        MagicTriggerMode.FACE_DOWN_FLIP -> {
                            if (z < FACE_DOWN_Z_THRESHOLD) {
                                wasFaceDown = true
                            } else if (wasFaceDown && z > FACE_UP_Z_THRESHOLD) {
                                wasFaceDown = false
                                emitWithCooldown(FLIP_COOLDOWN_MS)
                            }
                        }

                        MagicTriggerMode.PROXIMITY_WAVE -> Unit
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    val needsProximity = mode == MagicTriggerMode.PROXIMITY_WAVE ||
        mode == MagicTriggerMode.PROXIMITY_AND_SHAKE
    val needsAccelerometer = mode != MagicTriggerMode.PROXIMITY_WAVE

    var registeredAny = false
    if (needsProximity && proximity != null) {
        sensorManager.registerListener(listener, proximity, SensorManager.SENSOR_DELAY_NORMAL)
        registeredAny = true
    }
    if (needsAccelerometer && accelerometer != null) {
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        registeredAny = true
    }

    if (!registeredAny) {
        close()
        return@callbackFlow
    }

    awaitClose {
        proximityDebounceJob?.cancel()
        sensorManager.unregisterListener(listener)
    }
}

private const val SHAKE_THRESHOLD_G = 2.1f
private const val COMBO_SHAKE_THRESHOLD_G = 1.55f
private const val REQUIRED_SHAKE_PEAKS = 3
private const val REQUIRED_COMBO_SHAKE_PEAKS = 2
private const val MIN_SHAKE_PEAK_GAP_MS = 160L
private const val SHAKE_WINDOW_MS = 1_100L
private const val PROXIMITY_HOLD_MS = 650L
private const val FACE_DOWN_Z_THRESHOLD = -7.5f
private const val FACE_UP_Z_THRESHOLD = 5.0f
private const val DEFAULT_COOLDOWN_MS = 1_000L
private const val FLIP_COOLDOWN_MS = 1_500L

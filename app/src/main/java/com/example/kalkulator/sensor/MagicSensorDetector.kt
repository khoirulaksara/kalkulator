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
import kotlin.math.sqrt

data class SensorDebugInfo(
    val hasProximity: Boolean = false,
    val isProximityNear: Boolean = false,
    val proximityDistance: Float? = null,
    val lightLux: Float? = null,
    val isCovered: Boolean = false,
)

fun Context.hasCoverSensor(): Boolean {
    val sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
    return sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null ||
        sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) != null
}

/**
 * Helper that detects hand-cover reliably across both hardware IR proximity sensors
 * and Android 14–16 virtual/ultrasonic proximity sensors by combining [Sensor.TYPE_PROXIMITY]
 * with a sudden drop on [Sensor.TYPE_LIGHT].
 */
private class HybridCoverTracker(
    private val proximityMaxRange: Float?,
) {
    var isProximityNear: Boolean = false
        private set
    var lastProximityDistance: Float? = null
        private set
    var lastLightLux: Float? = null
        private set

    private var ambientBaselineLux: Float = 0f
    private var isLightCovered: Boolean = false

    val isCovered: Boolean
        get() = isProximityNear || isLightCovered

    fun onProximity(distance: Float) {
        lastProximityDistance = distance
        val maxRange = proximityMaxRange ?: return
        isProximityNear = distance < maxRange
    }

    fun onLight(lux: Float) {
        lastLightLux = lux
        if (!isLightCovered) {
            // Track ambient light smoothly while uncovered
            if (lux >= MIN_AMBIENT_LUX) {
                ambientBaselineLux = if (ambientBaselineLux == 0f) {
                    lux
                } else {
                    ambientBaselineLux * 0.8f + lux * 0.2f
                }
            }
            val droppedSharply =
                (ambientBaselineLux >= 30f && lux <= 12f && lux < ambientBaselineLux * 0.22f) ||
                    (ambientBaselineLux >= MIN_AMBIENT_LUX && lux <= 4f)
            if (droppedSharply) {
                isLightCovered = true
            }
        } else {
            // Uncover once light rises back above threshold
            if (lux > 15f || (ambientBaselineLux > 0f && lux > ambientBaselineLux * 0.45f)) {
                isLightCovered = false
            }
        }
    }

    fun snapshot(hasProximity: Boolean) = SensorDebugInfo(
        hasProximity = hasProximity,
        isProximityNear = isProximityNear,
        proximityDistance = lastProximityDistance,
        lightLux = lastLightLux,
        isCovered = isCovered,
    )
}

/**
 * Live sensor stream used exclusively inside the secret `1337 =` settings screen
 * so the magician can locate and test the proximity/light sensor on their device.
 */
fun Context.liveSensorDebugFlow(): Flow<SensorDebugInfo> = callbackFlow {
    val sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    if (sensorManager == null) {
        trySend(SensorDebugInfo())
        close()
        return@callbackFlow
    }

    val proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    val light = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    val tracker = HybridCoverTracker(proximity?.maximumRange)

    trySend(tracker.snapshot(hasProximity = proximity != null))

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_PROXIMITY -> tracker.onProximity(event.values[0])
                Sensor.TYPE_LIGHT -> tracker.onLight(event.values[0])
            }
            trySend(tracker.snapshot(hasProximity = proximity != null))
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    proximity?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
    light?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }

    awaitClose {
        sensorManager.unregisterListener(listener)
    }
}

/**
 * Lifecycle-aware multi-sensor detector for Magic Kalkulator trigger modes.
 *
 * Automatically unregisters all hardware [SensorEventListener]s when the collecting
 * coroutine stops (e.g., when the app moves to the background, locks, or the mode changes).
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
    val light = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    val coverTracker = HybridCoverTracker(proximity?.maximumRange)
    var wasFaceDown = false
    var lastTriggerMs = 0L
    var shakeCount = 0
    var lastShakePeakMs = 0L
    var coverHoldJob: Job? = null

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

    fun evaluateCoverHold() {
        if (mode != MagicTriggerMode.PROXIMITY_WAVE) return
        if (coverTracker.isCovered) {
            if (coverHoldJob?.isActive != true) {
                coverHoldJob = launch {
                    delay(PROXIMITY_HOLD_MS)
                    if (coverTracker.isCovered) {
                        emitWithCooldown()
                    }
                }
            }
        } else {
            coverHoldJob?.cancel()
            coverHoldJob = null
        }
    }

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_PROXIMITY -> {
                    coverTracker.onProximity(event.values[0])
                    evaluateCoverHold()
                }

                Sensor.TYPE_LIGHT -> {
                    coverTracker.onLight(event.values[0])
                    evaluateCoverHold()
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
                            if (coverTracker.isCovered && gForce >= COMBO_SHAKE_THRESHOLD_G) {
                                recordShakePeak(REQUIRED_COMBO_SHAKE_PEAKS)
                            } else if (!coverTracker.isCovered) {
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

    val needsCover = mode == MagicTriggerMode.PROXIMITY_WAVE ||
        mode == MagicTriggerMode.PROXIMITY_AND_SHAKE
    val needsAccelerometer = mode != MagicTriggerMode.PROXIMITY_WAVE

    var registeredAny = false
    if (needsCover) {
        if (proximity != null) {
            sensorManager.registerListener(listener, proximity, SensorManager.SENSOR_DELAY_UI)
            registeredAny = true
        }
        if (light != null) {
            sensorManager.registerListener(listener, light, SensorManager.SENSOR_DELAY_UI)
            registeredAny = true
        }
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
        coverHoldJob?.cancel()
        sensorManager.unregisterListener(listener)
    }
}

private const val MIN_AMBIENT_LUX = 15f
private const val SHAKE_THRESHOLD_G = 2.1f
private const val COMBO_SHAKE_THRESHOLD_G = 1.55f
private const val REQUIRED_SHAKE_PEAKS = 3
private const val REQUIRED_COMBO_SHAKE_PEAKS = 2
private const val MIN_SHAKE_PEAK_GAP_MS = 160L
private const val SHAKE_WINDOW_MS = 1_100L
private const val PROXIMITY_HOLD_MS = 550L
private const val FACE_DOWN_Z_THRESHOLD = -7.5f
private const val FACE_UP_Z_THRESHOLD = 5.0f
private const val DEFAULT_COOLDOWN_MS = 1_000L
private const val FLIP_COOLDOWN_MS = 1_500L

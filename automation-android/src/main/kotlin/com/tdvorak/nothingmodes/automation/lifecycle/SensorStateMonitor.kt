package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.math.sqrt
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys

/**
 * Watches the motion sensors that have no broadcast equivalent:
 *
 *  - Proximity (covered/uncovered) — emitted through the device-state
 *    [DeviceStateMonitor.emitExternal] channel so Proximity works like
 *    every other Device-state trigger.
 *  - Shake — a wrist-flip spike pattern on the accelerometer, dispatched
 *    as a dedicated one-shot event to AutomationService.
 *
 * Listeners are registered only while an armed automation needs them and are
 * deregistered by [stop].
 */
class SensorStateMonitor(
    private val context: Context,
    private val deviceStateMonitor: DeviceStateMonitor,
) {
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var activeStateKeys: Set<String> = emptySet()
    private var activeShakeNeeded = false

    private val proximityListener =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Android reports smaller values when near; binary sensors use
                // 0 for near and maximumRange for far.
                val distance = event.values.firstOrNull() ?: event.sensor.maximumRange
                deviceStateMonitor.emitExternal(
                    DeviceStateKeys.PROXIMITY,
                    if (distance < event.sensor.maximumRange) "near" else "far",
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

    private val lightListener =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val lux = event.values.firstOrNull() ?: return
                val bucket =
                    when {
                        lux < 1f -> "dark"
                        lux < 40f -> "dim"
                        else -> "bright"
                    }
                deviceStateMonitor.emitExternal(DeviceStateKeys.AMBIENT_LIGHT, bucket)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

    private val pressureListener =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val hpa = event.values.firstOrNull() ?: return
                deviceStateMonitor.emitExternal(DeviceStateKeys.PRESSURE_HPA, hpa.toInt().toString())
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

    private val humidityListener =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val percent = event.values.firstOrNull() ?: return
                deviceStateMonitor.emitExternal(DeviceStateKeys.RELATIVE_HUMIDITY, percent.toInt().toString())
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

    private val shakeListener =
        object : SensorEventListener {
            private var lastSample = 0f
            private var spikeCount = 0
            private var lastSpikeAt = 0L
            private var lastFired = 0L

            override fun onSensorChanged(event: SensorEvent) {
                val magnitude = sqrt(event.values.take(3).sumOf { (it * it).toDouble() }).toFloat()
                val delta = magnitude - lastSample
                lastSample = magnitude
                if (delta < SPIKE_THRESHOLD || delta < 0f) return
                val now = System.currentTimeMillis()
                if (now - lastFired < REFIRE_COOLDOWN_MS) return
                if (now - lastSpikeAt > SPIKE_WINDOW_MS) {
                    spikeCount = 0
                }
                lastSpikeAt = now
                spikeCount++
                if (spikeCount >= SPIKE_COUNT) {
                    spikeCount = 0
                    lastFired = now
                    context.startForegroundServiceSafely(
                        Intent(context, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_SHAKE
                        },
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

    /**
     * Registers exactly the sensors armed automations consume. Proximity,
     * light, pressure and humidity are power-neutral on most hardware, but the
     * accelerometer is not; none of them should run merely because the monitor
     * service exists.
     */
    @Synchronized
    fun configure(
        stateKeys: Set<String>,
        shakeNeeded: Boolean,
    ) {
        if (stateKeys == activeStateKeys && shakeNeeded == activeShakeNeeded) return
        unregisterAll()
        activeStateKeys = stateKeys
        activeShakeNeeded = shakeNeeded
        val manager = sensorManager ?: return
        runCatching {
            if (DeviceStateKeys.PROXIMITY in stateKeys) {
                manager.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let { sensor ->
                    manager.registerListener(proximityListener, sensor, SensorManager.SENSOR_DELAY_NORMAL, handler)
                }
            }
            if (shakeNeeded) {
                manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensor ->
                    manager.registerListener(shakeListener, sensor, SensorManager.SENSOR_DELAY_NORMAL, handler)
                }
            }
            if (DeviceStateKeys.AMBIENT_LIGHT in stateKeys) {
                manager.getDefaultSensor(Sensor.TYPE_LIGHT)?.let { sensor ->
                    manager.registerListener(lightListener, sensor, SensorManager.SENSOR_DELAY_NORMAL, handler)
                }
            }
            if (DeviceStateKeys.PRESSURE_HPA in stateKeys) {
                manager.getDefaultSensor(Sensor.TYPE_PRESSURE)?.let { sensor ->
                    manager.registerListener(pressureListener, sensor, SensorManager.SENSOR_DELAY_NORMAL, handler)
                }
            }
            if (DeviceStateKeys.RELATIVE_HUMIDITY in stateKeys) {
                manager.getDefaultSensor(Sensor.TYPE_RELATIVE_HUMIDITY)?.let { sensor ->
                    manager.registerListener(humidityListener, sensor, SensorManager.SENSOR_DELAY_NORMAL, handler)
                }
            }
        }.onFailure { Log.w(TAG, "Sensor registration failed", it) }
    }

    @Synchronized
    fun stop() {
        unregisterAll()
        activeStateKeys = emptySet()
        activeShakeNeeded = false
    }

    private fun unregisterAll() {
        sensorManager?.runCatching {
            unregisterListener(proximityListener)
            unregisterListener(shakeListener)
            unregisterListener(lightListener)
            unregisterListener(pressureListener)
            unregisterListener(humidityListener)
        }
    }

    private companion object {
        const val TAG = "SensorStateMonitor"
        /** m/s² over the previous sample that counts as a spike (gravity is ~9.8). */
        const val SPIKE_THRESHOLD = 14f
        /** Spikes inside this window accumulate toward a shake. */
        const val SPIKE_WINDOW_MS = 300L
        const val SPIKE_COUNT = 3
        const val REFIRE_COOLDOWN_MS = 2000L
    }
}

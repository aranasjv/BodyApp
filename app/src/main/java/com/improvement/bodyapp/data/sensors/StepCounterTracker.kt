package com.improvement.bodyapp.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.roundToInt

class StepCounterTracker(context: Context) {

    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private var activeListener: SensorEventListener? = null

    val hasStepSensor: Boolean
        get() = stepSensor != null

    fun start(onHardwareSteps: (Int) -> Unit): Boolean {
        val manager = sensorManager ?: return false
        val sensor = stepSensor ?: return false
        stop()

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val raw = event?.values?.firstOrNull() ?: return
                onHardwareSteps(raw.roundToInt().coerceAtLeast(0))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = runCatching {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }.getOrDefault(false)

        if (registered) {
            activeListener = listener
        }
        return registered
    }

    fun stop() {
        val listener = activeListener ?: return
        runCatching { sensorManager?.unregisterListener(listener) }
        activeListener = null
    }
}

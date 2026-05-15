package com.example.sensorapp

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log

class PressureSensor(context: Context): SensorEventListener {
    private val sensorManager: SensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val pSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
    var value: Float = 0F

    fun startListening() {
        Log.d("PressreSensor","Sensor is listening")
        pSensor?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stopListening() {
        Log.d("PressreSensor","Sensor stopped listening")
        sensorManager.unregisterListener(this)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        // Unused
    }

    override fun onSensorChanged(event: SensorEvent) {
        value = event.values[0]
        Log.d("PressreSensor","Pressure is $value")
    }
}
package com.example.argos.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gestionnaire de l'orientation du téléphone
 * Utilise l'accéléromètre et le magnétomètre pour déterminer l'azimut (direction)
 */
class OrientationSensor(context: Context) : SensorEventListener {
    
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    
    private val _azimuth = MutableStateFlow(0f) // Direction en degrés (0-360)
    val azimuth: StateFlow<Float> = _azimuth.asStateFlow()
    
    private var gravity: FloatArray? = null
    private var geomagnetic: FloatArray? = null
    
    /**
     * Démarre l'écoute des capteurs
     */
    fun start() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        magnetometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }
    
    /**
     * Arrête l'écoute des capteurs
     */
    fun stop() {
        sensorManager.unregisterListener(this)
    }
    
    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                gravity = event.values.clone()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                geomagnetic = event.values.clone()
            }
        }
        
        // Calculer l'orientation
        if (gravity != null && geomagnetic != null) {
            val R = FloatArray(9)
            val I = FloatArray(9)
            
            if (SensorManager.getRotationMatrix(R, I, gravity, geomagnetic)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(R, orientation)
                
                // orientation[0] = azimut (rotation autour de l'axe Z)
                // Convertir de radians en degrés et normaliser (0-360)
                val azimuthDegrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                val normalizedAzimuth = (azimuthDegrees + 360) % 360
                
                _azimuth.value = normalizedAzimuth
            }
        }
    }
    
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Pas besoin de gérer les changements de précision
    }
}

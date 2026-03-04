package com.example.argos.viewmodel

import android.content.Context
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.data.Position
import com.example.argos.data.TrackedNetwork
import com.example.argos.data.TrackingPoint
import com.example.argos.data.WiFiNetwork
import com.example.argos.sensors.OrientationSensor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.*

/**
 * ViewModel pour gérer le tracking et la triangulation
 */
class TrackerViewModel(private val context: Context) : ViewModel() {
    
    private val orientationSensor = OrientationSensor(context)
    private val locationTracker = com.example.argos.sensors.LocationTracker(context)
    
    private val _trackedNetwork = MutableStateFlow<TrackedNetwork?>(null)
    val trackedNetwork: StateFlow<TrackedNetwork?> = _trackedNetwork.asStateFlow()
    
    private val _userLocation = MutableStateFlow<Location?>(null)
    val userLocation: StateFlow<Location?> = _userLocation.asStateFlow()
    
    private val _absoluteDirection = MutableStateFlow(0f) // Direction absolue vers le réseau
    private val _deviceOrientation = MutableStateFlow(0f) // Orientation du téléphone
    
    private val _relativeDirection = MutableStateFlow(0f) // Direction relative (pour le radar)
    val relativeDirection: StateFlow<Float> = _relativeDirection.asStateFlow()
    
    init {
        // Écouter les changements d'orientation
        viewModelScope.launch {
            orientationSensor.azimuth.collect { azimuth ->
                _deviceOrientation.value = azimuth
                updateRelativeDirection()
            }
        }
        
        // Écouter les changements de position GPS
        viewModelScope.launch {
            locationTracker.getLocationUpdates(intervalMs = 2000).collect { location ->
                _userLocation.value = location
                
                // Si on est en tracking, ajouter automatiquement un point de mesure
                _trackedNetwork.value?.let { tracked ->
                    // Ajouter un point toutes les 5 secondes environ
                    val lastPoint = tracked.trackingPoints.lastOrNull()
                    val timeSinceLastPoint = lastPoint?.let {
                        System.currentTimeMillis() - it.timestamp
                    } ?: Long.MAX_VALUE
                    
                    if (timeSinceLastPoint > 5000) { // 5 secondes
                        // Récupérer le RSSI actuel du réseau (simulation pour l'instant)
                        val rssi = tracked.network.signalStrength
                        addTrackingPoint(location, rssi)
                    }
                }
            }
        }
    }
    
    /**
     * Démarre le tracking d'un réseau
     */
    fun startTracking(network: WiFiNetwork) {
        _trackedNetwork.value = TrackedNetwork(network = network)
        orientationSensor.start()
        android.util.Log.d("TrackerViewModel", "Tracking démarré pour: ${network.ssid}")
    }
    
    /**
     * Arrête le tracking
     */
    fun stopTracking() {
        _trackedNetwork.value = null
        orientationSensor.stop()
        android.util.Log.d("TrackerViewModel", "Tracking arrêté")
    }
    
    /**
     * Met à jour la direction relative en fonction de l'orientation du téléphone
     */
    private fun updateRelativeDirection() {
        val absoluteDir = _absoluteDirection.value
        val deviceOrientation = _deviceOrientation.value
        
        // Direction relative = Direction absolue - Orientation du téléphone
        val relative = (absoluteDir - deviceOrientation + 360) % 360
        _relativeDirection.value = relative
        
        android.util.Log.d("TrackerViewModel", "Direction absolue: ${absoluteDir}°, Orientation: ${deviceOrientation}°, Relative: ${relative}°")
    }
    
    /**
     * Ajoute un point de mesure
     */
    fun addTrackingPoint(location: Location, rssi: Int) {
        val current = _trackedNetwork.value ?: return
        
        val newPoint = TrackingPoint(
            latitude = location.latitude,
            longitude = location.longitude,
            rssi = rssi
        )
        
        val updatedPoints = current.trackingPoints + newPoint
        val estimatedPosition = if (updatedPoints.size >= 3) {
            calculateTrilateration(updatedPoints)
        } else {
            null
        }
        
        _trackedNetwork.value = current.copy(
            trackingPoints = updatedPoints,
            estimatedPosition = estimatedPosition
        )
        
        // Calculer la direction absolue vers la position estimée
        if (estimatedPosition != null) {
            val bearing = calculateBearing(
                location.latitude,
                location.longitude,
                estimatedPosition.latitude,
                estimatedPosition.longitude
            )
            _absoluteDirection.value = bearing
            updateRelativeDirection()
        }
        
        android.util.Log.d("TrackerViewModel", "Point ajouté: ${updatedPoints.size} points total")
    }
    
    /**
     * Met à jour la position de l'utilisateur
     */
    fun updateUserLocation(location: Location) {
        _userLocation.value = location
    }
    
    /**
     * Algorithme de trilatération simple
     * Utilise 3 points ou plus pour estimer la position du point d'accès
     */
    private fun calculateTrilateration(points: List<TrackingPoint>): Position {
        // Convertir RSSI en distance estimée (formule simplifiée)
        // RSSI = -10n * log10(d) + A
        // A = RSSI à 1 mètre (environ -30 à -40 dBm)
        // n = facteur d'atténuation (environ 2 à 4)
        
        val A = -30.0 // RSSI à 1 mètre
        val n = 2.5   // Facteur d'atténuation
        
        // Calculer le centroïde pondéré par la force du signal
        var totalWeight = 0.0
        var weightedLat = 0.0
        var weightedLon = 0.0
        
        points.forEach { point ->
            // Plus le signal est fort (RSSI proche de 0), plus le poids est élevé
            val weight = 1.0 / (1.0 + abs(point.rssi))
            totalWeight += weight
            weightedLat += point.latitude * weight
            weightedLon += point.longitude * weight
        }
        
        val estimatedLat = weightedLat / totalWeight
        val estimatedLon = weightedLon / totalWeight
        
        // Calculer l'accuracy (écart-type des distances)
        val distances = points.map { point ->
            calculateDistance(estimatedLat, estimatedLon, point.latitude, point.longitude)
        }
        val accuracy = distances.average()
        
        android.util.Log.d("TrackerViewModel", "Position estimée: $estimatedLat, $estimatedLon (précision: ${accuracy}m)")
        
        return Position(
            latitude = estimatedLat,
            longitude = estimatedLon,
            accuracy = accuracy
        )
    }
    
    /**
     * Calcule la distance entre deux points GPS (en mètres)
     */
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371000.0 // Rayon de la Terre en mètres
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return R * c
    }
    
    /**
     * Calcule le bearing (direction) entre deux points GPS (en degrés)
     */
    private fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLon = Math.toRadians(lon2 - lon1)
        val lat1Rad = Math.toRadians(lat1)
        val lat2Rad = Math.toRadians(lat2)
        
        val y = sin(dLon) * cos(lat2Rad)
        val x = cos(lat1Rad) * sin(lat2Rad) -
                sin(lat1Rad) * cos(lat2Rad) * cos(dLon)
        
        val bearing = Math.toDegrees(atan2(y, x))
        return ((bearing + 360) % 360).toFloat()
    }
}

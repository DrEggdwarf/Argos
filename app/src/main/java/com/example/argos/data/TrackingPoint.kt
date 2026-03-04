package com.example.argos.data

/**
 * Point de mesure pour la triangulation
 */
data class TrackingPoint(
    val latitude: Double,
    val longitude: Double,
    val rssi: Int, // Force du signal en dBm
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Réseau en cours de tracking
 */
data class TrackedNetwork(
    val network: WiFiNetwork,
    val trackingPoints: List<TrackingPoint> = emptyList(),
    val estimatedPosition: Position? = null
) {
    /**
     * Calcule si on a assez de points pour trianguler
     */
    fun canTriangulate(): Boolean = trackingPoints.size >= 3
    
    /**
     * Obtient le dernier point de mesure
     */
    fun getLastPoint(): TrackingPoint? = trackingPoints.lastOrNull()
}

/**
 * Position estimée du point d'accès
 */
data class Position(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double = 0.0 // Précision en mètres
)

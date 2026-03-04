package com.example.argos.data

/**
 * Session Evil Twin
 */
data class EvilTwinSession(
    val id: String,
    val networkSsid: String,
    val networkBssid: String,
    val securityType: SecurityType,
    val channel: Int,
    val captivePortalTemplate: String,
    val startedAt: Long,
    val stoppedAt: Long? = null,
    val status: EvilTwinStatus,
    val victimsCount: Int = 0,
    val credentialsCount: Int = 0
)

/**
 * État d'une session Evil Twin
 */
enum class EvilTwinStatus {
    CONFIGURING,     // Configuration en cours
    STARTING,        // Démarrage du hotspot
    ACTIVE,          // Actif et fonctionnel
    STOPPING,        // Arrêt en cours
    STOPPED,         // Arrêté
    ERROR            // Erreur
}

/**
 * Victime connectée au Evil Twin
 */
data class Victim(
    val id: String,
    val sessionId: String,
    val macAddress: String,
    val ipAddress: String,
    val hostname: String,
    val deviceType: DeviceType,
    val connectedAt: Long,
    val disconnectedAt: Long? = null,
    val credentialsCaptured: Boolean = false
) {
    /**
     * Durée de connexion en secondes
     */
    fun getConnectionDuration(): Long {
        val endTime = disconnectedAt ?: System.currentTimeMillis()
        return (endTime - connectedAt) / 1000
    }
    
    /**
     * Format de durée lisible (HH:MM:SS)
     */
    fun getFormattedDuration(): String {
        val totalSeconds = getConnectionDuration()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }
}

/**
 * Type d'appareil
 */
enum class DeviceType(val icon: String) {
    ANDROID("📱"),
    IOS("📱"),
    WINDOWS("💻"),
    MAC("💻"),
    LINUX("🖥️"),
    OTHER("📟")
}

/**
 * Credentials capturés
 */
data class CapturedCredentials(
    val id: String,
    val victimId: String,
    val email: String,          // À chiffrer
    val password: String,       // À chiffrer
    val capturedAt: Long,
    val portalType: PortalType
)

/**
 * Type de portail captif
 */
enum class PortalType(val displayName: String, val icon: String) {
    GOOGLE("Google Sign-In", "🔵"),
    FACEBOOK("Facebook Login", "🔵"),
    MICROSOFT("Microsoft Account", "🔷"),
    INSTAGRAM("Instagram Login", "📸"),
    TWITTER("Twitter/X Login", "🐦"),
    LINKEDIN("LinkedIn", "💼"),
    APPLE("Apple ID", "🍎"),
    CUSTOM("Page personnalisée", "🌐")
}

/**
 * Requête réseau capturée
 */
data class NetworkRequest(
    val id: String,
    val victimId: String,
    val domain: String,
    val url: String?,
    val requestType: RequestType,
    val timestamp: Long
)

/**
 * Type de requête
 */
enum class RequestType {
    HTTP,
    HTTPS,
    DNS
}

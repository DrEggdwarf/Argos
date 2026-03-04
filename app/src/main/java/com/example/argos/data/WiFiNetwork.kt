package com.example.argos.data

import androidx.compose.ui.graphics.Color
import com.example.argos.ui.theme.*

/**
 * Modèle de données pour un réseau WiFi détecté
 */
data class WiFiNetwork(
    val ssid: String,                    // Nom du réseau (ex: "Freebox-1234")
    val bssid: String,                   // Adresse MAC du routeur (ex: "AA:BB:CC:DD:EE:FF")
    val securityType: SecurityType,      // Type de sécurité (WEP, WPA, WPA2, WPA3, Open)
    val signalStrength: Int,             // Puissance du signal en dBm (ex: -45)
    val frequency: Int,                  // Fréquence en MHz (ex: 2412 pour 2.4GHz)
    val channel: Int,                    // Canal WiFi (ex: 6)
    val capabilities: String,            // Capabilities brutes du réseau
    val latitude: Double,                // Position GPS latitude
    val longitude: Double,               // Position GPS longitude
    val timestamp: Long,                 // Timestamp de détection
    val measurementCount: Int = 1        // Nombre de fois détecté
) {
    /**
     * Détermine le niveau de risque basé sur le type de sécurité
     */
    val riskLevel: RiskLevel
        get() = when (securityType) {
            com.example.argos.data.SecurityType.OPEN, com.example.argos.data.SecurityType.WEP -> RiskLevel.CRITICAL
            com.example.argos.data.SecurityType.WPA_WPS -> RiskLevel.HIGH
            com.example.argos.data.SecurityType.WPA -> RiskLevel.MEDIUM
            com.example.argos.data.SecurityType.WPA2 -> RiskLevel.LOW
            com.example.argos.data.SecurityType.WPA3, com.example.argos.data.SecurityType.ENTERPRISE -> RiskLevel.SECURE
            com.example.argos.data.SecurityType.UNKNOWN -> RiskLevel.MEDIUM
        }

    /**
     * Couleur associée au niveau de risque
     */
    val riskColor: Color
        get() = when (riskLevel) {
            RiskLevel.CRITICAL -> risk_critical
            RiskLevel.HIGH -> risk_high
            RiskLevel.MEDIUM -> risk_medium
            RiskLevel.LOW -> risk_low
            RiskLevel.SECURE -> risk_low // Vert pour sécurisé
        }

    /**
     * Icône associée au niveau de risque
     */
    val riskIcon: String
        get() = when (riskLevel) {
            RiskLevel.CRITICAL -> "🔴"
            RiskLevel.HIGH -> "🟠"
            RiskLevel.MEDIUM -> "🟡"
            RiskLevel.LOW -> "🟢"
            RiskLevel.SECURE -> "🔒"
        }

    /**
     * Calcule le rayon estimé de portée WiFi en mètres
     * Basé sur la puissance du signal
     */
    val estimatedRange: Int
        get() = when {
            signalStrength > -30 -> 100  // Très proche
            signalStrength > -50 -> 80   // Proche
            signalStrength > -70 -> 60   // Moyen
            signalStrength > -80 -> 40   // Loin
            else -> 20                   // Très loin
        }
}

/**
 * Types de sécurité WiFi
 */
enum class SecurityType(val displayName: String) {
    OPEN("Ouvert"),
    WEP("WEP"),
    WPA("WPA"),
    WPA_WPS("WPA + WPS"),
    WPA2("WPA2"),
    WPA3("WPA3"),
    ENTERPRISE("Enterprise"),
    UNKNOWN("Inconnu")
}

/**
 * Niveaux de risque
 */
enum class RiskLevel(val displayName: String) {
    CRITICAL("Critique"),
    HIGH("Élevé"),
    MEDIUM("Moyen"),
    LOW("Faible"),
    SECURE("Sécurisé")
}

/**
 * Parse les capabilities d'un réseau WiFi pour déterminer le type de sécurité
 */
fun parseSecurityType(capabilities: String): SecurityType {
    return when {
        capabilities.contains("WPA3") -> com.example.argos.data.SecurityType.WPA3
        capabilities.contains("WPA2") && capabilities.contains("WPS") -> com.example.argos.data.SecurityType.WPA_WPS
        capabilities.contains("WPA2") -> com.example.argos.data.SecurityType.WPA2
        capabilities.contains("WPA") -> com.example.argos.data.SecurityType.WPA_WPS
        capabilities.contains("WEP") -> com.example.argos.data.SecurityType.WEP
        capabilities.contains("EAP") -> com.example.argos.data.SecurityType.ENTERPRISE
        else -> com.example.argos.data.SecurityType.OPEN
    }
}

/**
 * Calcule le canal WiFi à partir de la fréquence
 */
fun calculateChannel(frequency: Int): Int {
    return when {
        frequency in 2412..2484 -> (frequency - 2412) / 5 + 1  // 2.4 GHz
        frequency in 5000..5825 -> (frequency - 5000) / 5 + 36 // 5 GHz
        else -> 0
    }
}


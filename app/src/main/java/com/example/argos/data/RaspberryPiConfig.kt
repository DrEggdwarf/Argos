package com.example.argos.data

/**
 * Configuration de connexion au Raspberry Pi
 */
data class RaspberryPiConfig(
    val networkBssid: String,           // BSSID du réseau d'appairage
    val networkSsid: String,            // SSID du réseau d'appairage
    val wifiPassword: String?,          // Mot de passe WiFi (chiffré)
    val sshHost: String = "192.168.50.1", // IP du Pi sur son hotspot
    val sshPort: Int = 22,
    val sshUsername: String = "kali",
    val sshPassword: String = "kali",   // À chiffrer en production
    val isConnected: Boolean = false,
    val lastConnected: Long = 0L
)

/**
 * État de connexion au Raspberry Pi
 */
enum class RaspberryPiConnectionState {
    NOT_CONFIGURED,      // Aucun réseau d'appairage défini
    CONFIGURED,          // Réseau défini mais non connecté
    CONNECTING,          // Connexion en cours
    CONNECTED,           // Connecté au réseau et SSH disponible
    ERROR                // Erreur de connexion
}

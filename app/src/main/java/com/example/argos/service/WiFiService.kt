package com.example.argos.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.app.ActivityCompat
import com.example.argos.data.WiFiNetwork
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Service pour scanner les réseaux WiFi
 */
class WiFiService(private val context: Context) {
    
    private val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    
    private val _wifiNetworks = MutableStateFlow<List<WiFiNetwork>>(emptyList())
    val wifiNetworks: StateFlow<List<WiFiNetwork>> = _wifiNetworks.asStateFlow()
    
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    
    private val _totalNetworks = MutableStateFlow(0)
    val totalNetworks: StateFlow<Int> = _totalNetworks.asStateFlow()
    
    // Cache pour éviter les doublons et compter les mesures
    private val networkCache = ConcurrentHashMap<String, WiFiNetwork>()
    
    // BroadcastReceiver pour écouter les résultats du scan
    private val wifiScanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val success = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
            android.util.Log.d("WiFiService", "Résultats du scan reçus, success=$success")
            if (success) {
                processScanResults()
            }
        }
    }
    
    private var isReceiverRegistered = false
    
    init {
        // Enregistrer le receiver
        registerReceiver()
    }
    
    private fun registerReceiver() {
        if (!isReceiverRegistered) {
            val intentFilter = IntentFilter()
            intentFilter.addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            context.registerReceiver(wifiScanReceiver, intentFilter)
            isReceiverRegistered = true
            android.util.Log.d("WiFiService", "BroadcastReceiver enregistré")
        }
    }
    
    /**
     * Vérifie si les permissions sont accordées
     */
    fun hasPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
    
    /**
     * Vérifie si la localisation est activée
     */
    private fun isLocationEnabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            true
        }
    }
    
    /**
     * Démarre le scan des réseaux WiFi
     */
    fun startScan() {
        android.util.Log.d("WiFiService", "=== Démarrage du scan WiFi ===")
        
        if (!hasPermissions()) {
            android.util.Log.e("WiFiService", "❌ Permissions non accordées")
            _isScanning.value = false
            return
        }
        android.util.Log.d("WiFiService", "✓ Permissions OK")
        
        if (!wifiManager.isWifiEnabled) {
            android.util.Log.e("WiFiService", "❌ WiFi désactivé")
            _isScanning.value = false
            return
        }
        android.util.Log.d("WiFiService", "✓ WiFi activé")
        
        if (!isLocationEnabled()) {
            android.util.Log.e("WiFiService", "❌ Localisation désactivée (requis sur Android 9+)")
            _isScanning.value = false
            return
        }
        android.util.Log.d("WiFiService", "✓ Localisation activée")
        
        _isScanning.value = true
        
        try {
            val success = wifiManager.startScan()
            android.util.Log.d("WiFiService", "startScan() retourné: $success")
            
            if (!success) {
                android.util.Log.w("WiFiService", "❌ Échec du démarrage du scan")
                _isScanning.value = false
            } else {
                android.util.Log.d("WiFiService", "✓ Scan démarré avec succès")
                
                // Lancer le scan périodique
                GlobalScope.launch {
                    while (_isScanning.value) {
                        delay(5000) // Scan toutes les 5 secondes
                        if (wifiManager.isWifiEnabled && isLocationEnabled()) {
                            android.util.Log.d("WiFiService", "Scan périodique...")
                            wifiManager.startScan()
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            android.util.Log.e("WiFiService", "❌ Erreur de sécurité", e)
            _isScanning.value = false
        }
    }
    
    /**
     * Arrête le scan
     */
    fun stopScan() {
        android.util.Log.d("WiFiService", "Arrêt du scan")
        _isScanning.value = false
    }
    
    /**
     * Traite les résultats du scan
     */
    private fun processScanResults() {
        if (!hasPermissions()) {
            android.util.Log.w("WiFiService", "Permissions perdues pendant le scan")
            return
        }
        
        try {
            val scanResults = wifiManager.scanResults
            android.util.Log.d("WiFiService", "📡 Résultats bruts du scan: ${scanResults.size} réseaux")
            
            val networks = mutableListOf<WiFiNetwork>()
            
            scanResults.forEach { scanResult ->
                try {
                    val network = convertScanResultToWiFiNetwork(scanResult)
                    
                    // Mettre à jour le cache
                    val existingNetwork = networkCache[network.bssid]
                    if (existingNetwork != null) {
                        val updatedNetwork = existingNetwork.copy(
                            measurementCount = existingNetwork.measurementCount + 1,
                            signalStrength = network.signalStrength,
                            timestamp = System.currentTimeMillis()
                        )
                        networkCache[network.bssid] = updatedNetwork
                        networks.add(updatedNetwork)
                    } else {
                        networkCache[network.bssid] = network
                        networks.add(network)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("WiFiService", "Erreur lors du traitement d'un réseau", e)
                }
            }
            
            android.util.Log.d("WiFiService", "✓ Réseaux traités: ${networks.size}")
            
            _wifiNetworks.value = networks.sortedByDescending { it.signalStrength }
            _totalNetworks.value = networks.size
            
        } catch (e: SecurityException) {
            android.util.Log.e("WiFiService", "❌ Erreur de sécurité lors du traitement", e)
        } catch (e: Exception) {
            android.util.Log.e("WiFiService", "❌ Erreur générale", e)
        }
    }
    
    /**
     * Convertit un ScanResult Android en WiFiNetwork
     */
    private fun convertScanResultToWiFiNetwork(scanResult: ScanResult): WiFiNetwork {
        return WiFiNetwork(
            ssid = scanResult.SSID ?: "Réseau caché",
            bssid = scanResult.BSSID ?: "00:00:00:00:00:00",
            securityType = parseSecurityType(scanResult.capabilities),
            signalStrength = scanResult.level,
            frequency = scanResult.frequency,
            channel = frequencyToChannel(scanResult.frequency),
            capabilities = scanResult.capabilities,
            latitude = 0.0, // TODO: Obtenir la position GPS
            longitude = 0.0, // TODO: Obtenir la position GPS
            timestamp = System.currentTimeMillis()
        )
    }
    
    /**
     * Parse le type de sécurité à partir des capabilities
     */
    private fun parseSecurityType(capabilities: String): com.example.argos.data.SecurityType {
        return when {
            capabilities.contains("WPA3") -> com.example.argos.data.SecurityType.WPA3
            capabilities.contains("WPA2") -> com.example.argos.data.SecurityType.WPA2
            capabilities.contains("WPA") -> com.example.argos.data.SecurityType.WPA
            capabilities.contains("WEP") -> com.example.argos.data.SecurityType.WEP
            capabilities.contains("WPS") -> com.example.argos.data.SecurityType.WPA_WPS
            capabilities.contains("EAP") -> com.example.argos.data.SecurityType.ENTERPRISE
            capabilities.isEmpty() || capabilities == "[ESS]" -> com.example.argos.data.SecurityType.OPEN
            else -> com.example.argos.data.SecurityType.UNKNOWN
        }
    }
    
    /**
     * Convertit la fréquence en numéro de canal
     */
    private fun frequencyToChannel(frequency: Int): Int {
        return when {
            frequency in 2412..2484 -> (frequency - 2412) / 5 + 1
            frequency in 5170..5825 -> (frequency - 5000) / 5
            else -> 0
        }
    }
    
    /**
     * Nettoie le cache des réseaux
     */
    fun clearCache() {
        android.util.Log.d("WiFiService", "Cache nettoyé")
        networkCache.clear()
        _wifiNetworks.value = emptyList()
        _totalNetworks.value = 0
    }
    
    /**
     * Récupère un réseau par son BSSID
     */
    fun getNetworkByBssid(bssid: String): WiFiNetwork? {
        return networkCache[bssid]
    }
    
    /**
     * Libère les ressources
     */
    fun cleanup() {
        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(wifiScanReceiver)
                isReceiverRegistered = false
                android.util.Log.d("WiFiService", "BroadcastReceiver désenregistré")
            } catch (e: Exception) {
                android.util.Log.e("WiFiService", "Erreur lors du désenregistrement", e)
            }
        }
    }
}

package com.example.argos.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.data.RaspberryPiConfig
import com.example.argos.data.RaspberryPiConnectionState
import com.example.argos.data.WiFiNetwork
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour gérer la connexion au Raspberry Pi
 */
class RaspberryPiViewModel(private val context: Context) : ViewModel() {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("raspberry_pi", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val wifiMonitor = com.example.argos.network.WiFiConnectionMonitor(context)
    
    private val _config = MutableStateFlow<RaspberryPiConfig?>(null)
    val config: StateFlow<RaspberryPiConfig?> = _config.asStateFlow()
    
    private val _connectionState = MutableStateFlow(RaspberryPiConnectionState.NOT_CONFIGURED)
    val connectionState: StateFlow<RaspberryPiConnectionState> = _connectionState.asStateFlow()
    
    init {
        loadConfig()
        
        // Surveiller la connexion WiFi
        viewModelScope.launch {
            wifiMonitor.getCurrentNetworkBssid().collect { currentBssid ->
                val configBssid = _config.value?.networkBssid
                
                if (configBssid != null && currentBssid != null) {
                    if (currentBssid.equals(configBssid, ignoreCase = true)) {
                        // Connecté au réseau d'appairage
                        if (_connectionState.value != RaspberryPiConnectionState.CONNECTED) {
                            _connectionState.value = RaspberryPiConnectionState.CONNECTED
                            android.util.Log.d("RaspberryPiViewModel", "Connecté au réseau d'appairage")
                        }
                    } else {
                        // Pas sur le bon réseau
                        if (_connectionState.value == RaspberryPiConnectionState.CONNECTED) {
                            _connectionState.value = RaspberryPiConnectionState.CONFIGURED
                            android.util.Log.d("RaspberryPiViewModel", "Déconnecté du réseau d'appairage")
                        }
                    }
                }
            }
        }
    }
    
    /**
     * Charge la configuration depuis SharedPreferences
     */
    private fun loadConfig() {
        val configJson = prefs.getString("config", null)
        if (configJson != null) {
            _config.value = gson.fromJson(configJson, RaspberryPiConfig::class.java)
            _connectionState.value = RaspberryPiConnectionState.CONFIGURED
        } else {
            _connectionState.value = RaspberryPiConnectionState.NOT_CONFIGURED
        }
    }
    
    /**
     * Définit un réseau comme réseau d'appairage
     */
    fun setPairingNetwork(network: WiFiNetwork, wifiPassword: String?) {
        viewModelScope.launch {
            val newConfig = RaspberryPiConfig(
                networkBssid = network.bssid,
                networkSsid = network.ssid,
                wifiPassword = wifiPassword,
                // TODO: Chiffrer le mot de passe
                isConnected = false,
                lastConnected = 0L
            )
            
            // Sauvegarder en SharedPreferences
            prefs.edit()
                .putString("config", gson.toJson(newConfig))
                .apply()
            
            _config.value = newConfig
            _connectionState.value = RaspberryPiConnectionState.CONFIGURED
            
            android.util.Log.d("RaspberryPiViewModel", "Réseau d'appairage défini: ${network.ssid}")
        }
    }
    
    /**
     * Retire la configuration d'appairage
     */
    fun removePairingNetwork() {
        prefs.edit().remove("config").apply()
        _config.value = null
        _connectionState.value = RaspberryPiConnectionState.NOT_CONFIGURED
    }
    
    /**
     * Vérifie si un réseau est le réseau d'appairage
     */
    fun isPairingNetwork(bssid: String): Boolean {
        return _config.value?.networkBssid == bssid
    }
    
    /**
     * Démarre la connexion au Raspberry Pi
     */
    fun connect() {
        val currentConfig = _config.value
        if (currentConfig == null) {
            android.util.Log.e("RaspberryPiViewModel", "Pas de configuration définie")
            return
        }
        
        viewModelScope.launch {
            try {
                _connectionState.value = RaspberryPiConnectionState.CONNECTING
                
                // TODO: Implémenter la connexion WiFi automatique
                // TODO: Vérifier la connexion SSH
                
                // Pour l'instant, simuler une connexion réussie
                _connectionState.value = RaspberryPiConnectionState.CONNECTED
                
                // Mettre à jour le timestamp
                val updatedConfig = currentConfig.copy(
                    isConnected = true,
                    lastConnected = System.currentTimeMillis()
                )
                prefs.edit()
                    .putString("config", gson.toJson(updatedConfig))
                    .apply()
                _config.value = updatedConfig
                
            } catch (e: Exception) {
                android.util.Log.e("RaspberryPiViewModel", "Erreur de connexion", e)
                _connectionState.value = RaspberryPiConnectionState.ERROR
            }
        }
    }
    
    /**
     * Déconnecte du Raspberry Pi
     */
    fun disconnect() {
        val currentConfig = _config.value ?: return
        
        val updatedConfig = currentConfig.copy(isConnected = false)
        prefs.edit()
            .putString("config", gson.toJson(updatedConfig))
            .apply()
        _config.value = updatedConfig
        _connectionState.value = RaspberryPiConnectionState.CONFIGURED
    }
}

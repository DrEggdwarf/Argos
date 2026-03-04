package com.example.argos.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.data.WiFiNetwork
import com.example.argos.data.RiskLevel
import com.example.argos.service.WiFiService
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour gérer l'état des réseaux WiFi et les statistiques
 */
class WiFiViewModel(private val context: Context) : ViewModel() {
    
    private val wifiService = WiFiService(context)
    
    val wifiNetworks: StateFlow<List<WiFiNetwork>> = wifiService.wifiNetworks
    val isScanning: StateFlow<Boolean> = wifiService.isScanning
    val totalNetworks: StateFlow<Int> = wifiService.totalNetworks
    
    private val _criticalNetworks = kotlinx.coroutines.flow.MutableStateFlow(0)
    val criticalNetworks: StateFlow<Int> = _criticalNetworks.asStateFlow()
    
    private val _highRiskNetworks = kotlinx.coroutines.flow.MutableStateFlow(0)
    val highRiskNetworks: StateFlow<Int> = _highRiskNetworks.asStateFlow()
    
    init {
        // Observer les changements de réseaux pour mettre à jour les statistiques
        viewModelScope.launch {
            wifiNetworks.collect { networks ->
                updateStatistics(networks)
            }
        }
    }
    
    /**
     * Démarre le scan des réseaux WiFi
     */
    fun startScan() {
        wifiService.startScan()
    }
    
    /**
     * Arrête le scan
     */
    fun stopScan() {
        wifiService.stopScan()
    }
    
    /**
     * Efface le cache des réseaux
     */
    fun clearCache() {
        wifiService.clearCache()
    }
    
    /**
     * Met à jour les statistiques basées sur les réseaux actuels
     */
    private fun updateStatistics(networks: List<WiFiNetwork>) {
        _criticalNetworks.value = networks.count { it.riskLevel == RiskLevel.CRITICAL }
        _highRiskNetworks.value = networks.count { it.riskLevel == RiskLevel.HIGH }
    }
    
}
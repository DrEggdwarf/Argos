package com.example.argos.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.api.CaptureAPIService
import com.example.argos.api.CaptureStats
import com.example.argos.api.Credential
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CaptureViewModel : ViewModel() {
    private val captureService = CaptureAPIService()
    
    private val _credentials = MutableStateFlow<List<Credential>>(emptyList())
    val credentials: StateFlow<List<Credential>> = _credentials.asStateFlow()
    
    private val _stats = MutableStateFlow(CaptureStats(0, emptyMap(), null))
    val stats: StateFlow<CaptureStats> = _stats.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    init {
        startPolling()
    }
    
    private fun startPolling() {
        viewModelScope.launch {
            while (true) {
                try {
                    _isLoading.value = true
                    _error.value = null
                    
                    // Vérifier la connexion avec retry
                    var connected = false
                    var attempts = 0
                    val maxAttempts = 3
                    
                    while (!connected && attempts < maxAttempts) {
                        connected = captureService.checkConnection()
                        if (!connected) {
                            attempts++
                            android.util.Log.w("CaptureVM", "Tentative de connexion $attempts/$maxAttempts échouée")
                            if (attempts < maxAttempts) {
                                delay(2000) // Attendre 2s avant de réessayer
                            }
                        }
                    }
                    
                    _isConnected.value = connected
                    
                    if (connected) {
                        // Récupérer les données
                        val newCredentials = captureService.getCredentials()
                        val newStats = captureService.getStats()
                        
                        _credentials.value = newCredentials
                        _stats.value = newStats
                        
                        android.util.Log.d("CaptureVM", "Données mises à jour: ${newCredentials.size} credentials")
                        _error.value = null // Clear error on success
                    } else {
                        // Ne pas afficher l'erreur en boucle si on n'a pas de réseau
                        _error.value = "Impossible de se connecter au Raspberry Pi (192.168.50.1 ou 192.168.137.10)"
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CaptureVM", "Erreur lors du polling", e)
                    _error.value = "Erreur: ${e.message}"
                    _isConnected.value = false
                } finally {
                    _isLoading.value = false
                }
                
                delay(5000) // Polling toutes les 5 secondes (plus espacé)
            }
        }
    }
    
    fun clearCaptures() {
        viewModelScope.launch {
            try {
                val success = captureService.clearCaptures()
                if (success) {
                    _credentials.value = emptyList()
                    _stats.value = CaptureStats(0, emptyMap(), null)
                    android.util.Log.d("CaptureVM", "Captures effacées")
                } else {
                    _error.value = "Erreur lors de l'effacement des captures"
                }
            } catch (e: Exception) {
                android.util.Log.e("CaptureVM", "Erreur lors de l'effacement", e)
                _error.value = "Erreur: ${e.message}"
            }
        }
    }
    
    fun refresh() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                val connected = captureService.checkConnection()
                _isConnected.value = connected
                
                if (connected) {
                    val newCredentials = captureService.getCredentials()
                    val newStats = captureService.getStats()
                    
                    _credentials.value = newCredentials
                    _stats.value = newStats
                }
            } catch (e: Exception) {
                _error.value = "Erreur: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}

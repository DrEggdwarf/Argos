package com.example.argos.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour gérer Evil Twin
 */
class EvilTwinViewModel(private val context: Context) : ViewModel() {
    
    private val sshService = com.example.argos.ssh.SSHService(context)
    
    private val _currentSession = MutableStateFlow<EvilTwinSession?>(null)
    val currentSession: StateFlow<EvilTwinSession?> = _currentSession.asStateFlow()
    
    private val _victims = MutableStateFlow<List<Victim>>(emptyList())
    val victims: StateFlow<List<Victim>> = _victims.asStateFlow()
    
    private val _selectedVictim = MutableStateFlow<Victim?>(null)
    val selectedVictim: StateFlow<Victim?> = _selectedVictim.asStateFlow()
    
    private val _credentials = MutableStateFlow<List<CapturedCredentials>>(emptyList())
    val credentials: StateFlow<List<CapturedCredentials>> = _credentials.asStateFlow()
    
    /**
     * Vérifie si un Evil Twin est actif
     */
    fun isActive(): Boolean {
        return _currentSession.value?.status == EvilTwinStatus.ACTIVE
    }
    
    /**
     * Crée et démarre un Evil Twin
     */
    fun createEvilTwin(
        ssid: String,
        channel: Int,
        htmlTemplate: String?,
        ssoProviders: List<String>
    ) {
        viewModelScope.launch {
            try {
                val session = EvilTwinSession(
                    id = "et_${System.currentTimeMillis()}",
                    networkSsid = ssid,
                    networkBssid = "",
                    securityType = com.example.argos.data.SecurityType.OPEN,
                    channel = channel,
                    captivePortalTemplate = htmlTemplate ?: "Default",
                    startedAt = System.currentTimeMillis(),
                    status = EvilTwinStatus.STARTING
                )
                
                _currentSession.value = session
                android.util.Log.d("EvilTwinViewModel", "📝 Session créée avec statut STARTING")
                
                // Petit délai pour que l'UI se rafraîchisse
                kotlinx.coroutines.delay(100)
                
                // Utiliser le template depuis le Pi (dans /home/kali/argos/api/templates/custom/)
                val templatePath = if (!htmlTemplate.isNullOrEmpty()) {
                    val fullPath = "/home/kali/argos/api/templates/custom/$htmlTemplate"
                    android.util.Log.d("EvilTwinViewModel", "✓ Utilisation du template: $fullPath")
                    fullPath
                } else {
                    android.util.Log.d("EvilTwinViewModel", "⚠ Aucun template, utilisation du défaut")
                    ""
                }
                
                // Démarrage de l'Evil Twin via SSH
                android.util.Log.d("EvilTwinViewModel", "🚀 Lancement Evil Twin: $ssid sur wlan1 (canal $channel)")
                android.util.Log.d("EvilTwinViewModel", "📄 Template: ${if (templatePath.isEmpty()) "défaut" else templatePath}")
                
                val result = sshService.startEvilTwin(
                    ssid = ssid,
                    channel = channel,
                    templatePath = templatePath
                )
                
                if (result.isSuccess) {
                    android.util.Log.d("EvilTwinViewModel", "✅ Evil Twin démarré avec succès!")
                    val activeSession = session.copy(status = EvilTwinStatus.ACTIVE)
                    _currentSession.value = activeSession
                    android.util.Log.d("EvilTwinViewModel", "✓ Session active: ${activeSession.networkSsid} - ${activeSession.status}")
                } else {
                    android.util.Log.e("EvilTwinViewModel", "❌ Échec démarrage: ${result.exceptionOrNull()?.message}")
                    _currentSession.value = session.copy(status = EvilTwinStatus.ERROR)
                }
                
            } catch (e: Exception) {
                android.util.Log.e("EvilTwinViewModel", "Erreur création Evil Twin", e)
                _currentSession.value = _currentSession.value?.copy(status = EvilTwinStatus.ERROR)
            }
        }
    }
    
    /**
     * Arrête l'Evil Twin actif
     */
    fun stopEvilTwin() {
        viewModelScope.launch {
            val session = _currentSession.value ?: return@launch
            
            _currentSession.value = session.copy(status = EvilTwinStatus.STOPPING)
            
            // Arrêt via SSH
            android.util.Log.d("EvilTwinViewModel", "Arrêt Evil Twin...")
            sshService.stopEvilTwin()
            
            _currentSession.value = session.copy(
                status = EvilTwinStatus.STOPPED,
                stoppedAt = System.currentTimeMillis()
            )
            
            // Nettoyer après quelques secondes
            kotlinx.coroutines.delay(2000)
            _currentSession.value = null
            _victims.value = emptyList()
            _selectedVictim.value = null
        }
    }
    
    /**
     * Sélectionne une victime pour afficher ses détails
     */
    fun selectVictim(victim: Victim) {
        _selectedVictim.value = victim
    }
    
    /**
     * Ajoute une victime (appelé par WebSocket)
     */
    fun addVictim(victim: Victim) {
        _victims.value = _victims.value + victim
        
        val session = _currentSession.value ?: return
        _currentSession.value = session.copy(victimsCount = session.victimsCount + 1)
    }
    
    /**
     * Ajoute des credentials capturés
     */
    fun addCredentials(credentials: CapturedCredentials) {
        _credentials.value = _credentials.value + credentials
        
        // Mettre à jour la victime
        _victims.value = _victims.value.map { victim ->
            if (victim.id == credentials.victimId) {
                victim.copy(credentialsCaptured = true)
            } else {
                victim
            }
        }
        
        // Mettre à jour le compteur
        val session = _currentSession.value ?: return
        _currentSession.value = session.copy(credentialsCount = session.credentialsCount + 1)
    }
}

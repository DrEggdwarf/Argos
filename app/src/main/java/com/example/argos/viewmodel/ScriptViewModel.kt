package com.example.argos.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.data.ArgosDatabase
import com.example.argos.data.Script
import com.example.argos.data.SecurityType
import com.example.argos.repository.ScriptRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour gérer les scripts avec la base de données
 */
class ScriptViewModel(
    context: Context
) : ViewModel() {
    
    private val database = ArgosDatabase.getDatabase(context)
    private val scriptRepository = ScriptRepository(database)
    
    private val _scripts = MutableStateFlow<List<Script>>(emptyList())
    val scripts: StateFlow<List<Script>> = _scripts.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    init {
        loadScripts()
        // Ajouter quelques scripts de test au premier démarrage seulement
        addTestScriptsIfNeeded()
    }
    
    /**
     * Ajoute des scripts de test si la base de données est vide
     */
    private fun addTestScriptsIfNeeded() {
        viewModelScope.launch {
            try {
                val count = scriptRepository.getScriptCount()
                if (count == 0) {
                    val testScripts = listOf(
                        Script(
                            id = "script1",
                            name = "Deauth Attack",
                            description = "Performs a deauthentication attack",
                            command = """
                                print("=== Deauth Attack Started ===")
                                print("Hello World from Python!")
                                print("Target network: WPA2")
                                print("Scanning for devices...")
                                for i in range(5):
                                    print(f"Found device #{i+1}")
                                print("Deauth attack simulation complete!")
                            """.trimIndent(),
                            targetTypes = listOf(SecurityType.WPA2, SecurityType.WPA),
                            isAutoEnabled = true,
                            isRaspberryOnly = false,
                            isRunning = false,
                            lastOutput = "",
                            lastExecutionTime = 0L
                        ),
                        Script(
                            id = "script2", 
                            name = "WPS Pin Cracker",
                            description = "Cracks WPS pins for vulnerable networks",
                            command = """
                                print("=== WPS Pin Cracker ===")
                                print("Initializing WPS attack...")
                                print("Testing PIN: 12345670")
                                print("Testing PIN: 00000000")
                                print("WPS vulnerability detected!")
                            """.trimIndent(),
                            targetTypes = listOf(SecurityType.WPA_WPS),
                            isAutoEnabled = false,
                            isRaspberryOnly = true,
                            isRunning = false,
                            lastOutput = "",
                            lastExecutionTime = 0L
                        ),
                        Script(
                            id = "script3",
                            name = "WEP Key Recovery", 
                            description = "Recovers WEP keys",
                            command = """
                                print("=== WEP Key Recovery ===")
                                print("Collecting IVs...")
                                for i in range(10):
                                    print(f"Captured {i * 1000} IVs")
                                print("Cracking WEP key...")
                                print("Key found: 1234567890ABCDEF")
                            """.trimIndent(),
                            targetTypes = listOf(SecurityType.WEP),
                            isAutoEnabled = true,
                            isRaspberryOnly = false,
                            isRunning = false,
                            lastOutput = "",
                            lastExecutionTime = 0L
                        )
                    )
                    
                    testScripts.forEach { script ->
                        scriptRepository.saveScript(script)
                    }
                }
            } catch (e: Exception) {
                _error.value = "Erreur lors de l'ajout des scripts de test: ${e.message}"
            }
        }
    }
    
    /**
     * Charge tous les scripts depuis la base de données
     */
    private fun loadScripts() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                scriptRepository.getAllScripts().collect { scriptList ->
                    _scripts.value = scriptList
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Erreur lors du chargement des scripts: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Sauvegarde un script
     */
    fun saveScript(script: Script) {
        viewModelScope.launch {
            try {
                scriptRepository.saveScript(script)
                // La liste sera automatiquement mise à jour via le Flow
            } catch (e: Exception) {
                _error.value = "Erreur lors de la sauvegarde: ${e.message}"
            }
        }
    }
    
    /**
     * Supprime un script
     */
    fun deleteScript(script: Script) {
        viewModelScope.launch {
            try {
                scriptRepository.deleteScript(script)
                // La liste sera automatiquement mise à jour via le Flow
            } catch (e: Exception) {
                _error.value = "Erreur lors de la suppression: ${e.message}"
            }
        }
    }
    
    /**
     * Supprime un script par ID
     */
    fun deleteScriptById(scriptId: String) {
        viewModelScope.launch {
            try {
                scriptRepository.deleteScriptById(scriptId)
                // La liste sera automatiquement mise à jour via le Flow
            } catch (e: Exception) {
                _error.value = "Erreur lors de la suppression: ${e.message}"
            }
        }
    }
    
    /**
     * Met à jour le statut d'auto-exécution d'un script
     */
    fun updateAutoEnabled(scriptId: String, isEnabled: Boolean) {
        viewModelScope.launch {
            try {
                scriptRepository.updateAutoEnabled(scriptId, isEnabled)
                // La liste sera automatiquement mise à jour via le Flow
            } catch (e: Exception) {
                _error.value = "Erreur lors de la mise à jour: ${e.message}"
            }
        }
    }
    
    /**
     * Met à jour le statut Raspberry Pi d'un script
     */
    fun updateRaspberryOnly(scriptId: String, isRaspberryOnly: Boolean) {
        viewModelScope.launch {
            try {
                scriptRepository.updateRaspberryOnly(scriptId, isRaspberryOnly)
                // La liste sera automatiquement mise à jour via le Flow
            } catch (e: Exception) {
                _error.value = "Erreur lors de la mise à jour: ${e.message}"
            }
        }
    }
    
    /**
     * Met à jour le contenu d'un script
     */
    fun updateScriptContent(scriptId: String, content: String) {
        viewModelScope.launch {
            try {
                scriptRepository.updateScriptContent(scriptId, content)
                // La liste sera automatiquement mise à jour via le Flow
            } catch (e: Exception) {
                _error.value = "Erreur lors de la mise à jour du contenu: ${e.message}"
            }
        }
    }
    
    /**
     * Efface l'erreur actuelle
     */
    fun clearError() {
        _error.value = null
    }
    
    /**
     * Récupère les scripts compatibles avec un type de sécurité
     */
    fun getScriptsBySecurityType(securityType: SecurityType): StateFlow<List<Script>> {
        val result = MutableStateFlow<List<Script>>(emptyList())
        
        viewModelScope.launch {
            scriptRepository.getScriptsBySecurityType(securityType).collect { scriptList ->
                result.value = scriptList
            }
        }
        
        return result
    }
    
    /**
     * Récupère les scripts activés pour l'auto-exécution
     */
    fun getAutoEnabledScripts(): StateFlow<List<Script>> {
        val result = MutableStateFlow<List<Script>>(emptyList())
        
        viewModelScope.launch {
            scriptRepository.getAutoEnabledScripts().collect { scriptList ->
                result.value = scriptList
            }
        }
        
        return result
    }
}

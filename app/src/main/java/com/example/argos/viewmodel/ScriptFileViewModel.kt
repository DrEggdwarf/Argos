package com.example.argos.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.data.Script
import com.example.argos.data.SecurityType
import com.example.argos.manager.ScriptFileManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour gérer les scripts basés sur les fichiers
 */
class ScriptFileViewModel(
    private val scriptFileManager: ScriptFileManager
) : ViewModel() {
    
    private val _scripts = MutableStateFlow<List<Script>>(emptyList())
    val scripts: StateFlow<List<Script>> = _scripts.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    init {
        loadScripts()
    }
    
    /**
     * Charge tous les scripts
     */
    private fun loadScripts() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                scriptFileManager.getAllScripts().collect { scriptList ->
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
                scriptFileManager.saveScript(script)
                // Recharger la liste
                loadScripts()
            } catch (e: Exception) {
                _error.value = "Erreur lors de la sauvegarde: ${e.message}"
            }
        }
    }
    
    /**
     * Crée un script à partir d'un fichier sélectionné
     */
    fun createScriptFromFile(
        scriptName: String,
        fileUri: String,
        targetTypes: List<SecurityType>,
        isAutoEnabled: Boolean,
        isRaspberryOnly: Boolean
    ) {
        viewModelScope.launch {
            try {
                android.util.Log.d("ScriptFileViewModel", "Création script: $scriptName depuis $fileUri")
                scriptFileManager.createScriptFromFile(
                    scriptName, fileUri, targetTypes, isAutoEnabled, isRaspberryOnly
                )
                // Recharger la liste
                loadScripts()
            } catch (e: Exception) {
                android.util.Log.e("ScriptFileViewModel", "Erreur création script", e)
                _error.value = "Erreur lors de la création: ${e.message}"
            }
        }
    }
    
    /**
     * Supprime un script
     */
    fun deleteScript(script: Script) {
        viewModelScope.launch {
            try {
                scriptFileManager.deleteScript(script.id)
                // Recharger la liste
                loadScripts()
            } catch (e: Exception) {
                _error.value = "Erreur lors de la suppression: ${e.message}"
            }
        }
    }
    
    /**
     * Met à jour le statut d'auto-exécution
     */
    fun updateAutoEnabled(scriptId: String, isEnabled: Boolean) {
        viewModelScope.launch {
            try {
                scriptFileManager.updateScriptMetadata(scriptId) { metadata ->
                    metadata.copy(isAutoEnabled = isEnabled, updatedAt = System.currentTimeMillis())
                }
                // Recharger la liste
                loadScripts()
            } catch (e: Exception) {
                _error.value = "Erreur lors de la mise à jour: ${e.message}"
            }
        }
    }
    
    /**
     * Met à jour le statut Raspberry Pi
     */
    fun updateRaspberryOnly(scriptId: String, isRaspberryOnly: Boolean) {
        viewModelScope.launch {
            try {
                scriptFileManager.updateScriptMetadata(scriptId) { metadata ->
                    metadata.copy(isRaspberryOnly = isRaspberryOnly, updatedAt = System.currentTimeMillis())
                }
                // Recharger la liste
                loadScripts()
            } catch (e: Exception) {
                _error.value = "Erreur lors de la mise à jour: ${e.message}"
            }
        }
    }
    
    /**
     * Filtre les scripts par type de sécurité
     */
    fun getScriptsBySecurityType(securityType: SecurityType): List<Script> {
        return _scripts.value.filter { script ->
            script.targetTypes.contains(securityType)
        }
    }
    
    /**
     * Recherche des scripts par nom
     */
    fun searchScripts(query: String): List<Script> {
        return _scripts.value.filter { script ->
            script.name.contains(query, ignoreCase = true) ||
            script.description.contains(query, ignoreCase = true)
        }
    }
    
    /**
     * Efface l'erreur
     */
    fun clearError() {
        _error.value = null
    }
}

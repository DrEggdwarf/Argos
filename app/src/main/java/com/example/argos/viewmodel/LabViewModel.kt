package com.example.argos.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.data.Script
import com.example.argos.data.WiFiNetwork
import com.example.argos.executor.TermuxAPIExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour gérer l'état du Lab et les réseaux analysés
 */
class LabViewModel(context: Context) : ViewModel() {

    private val scriptExecutor = TermuxAPIExecutor(context)

    private val _currentNetwork = MutableStateFlow<WiFiNetwork?>(null)
    val currentNetwork: StateFlow<WiFiNetwork?> = _currentNetwork.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()
    
    // États d'exécution des scripts
    private val _runningScripts = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val runningScripts: StateFlow<Map<String, Boolean>> = _runningScripts.asStateFlow()
    
    private val _scriptOutputs = MutableStateFlow<Map<String, String>>(emptyMap())
    val scriptOutputs: StateFlow<Map<String, String>> = _scriptOutputs.asStateFlow()
    
    private val _scriptErrors = MutableStateFlow<Map<String, String?>>(emptyMap())
    val scriptErrors: StateFlow<Map<String, String?>> = _scriptErrors.asStateFlow()

    /**
     * Ajoute un réseau au Lab pour analyse
     */
    fun addNetworkToLab(network: WiFiNetwork) {
        _currentNetwork.value = network
        _isAnalyzing.value = true
    }

    /**
     * Vide le Lab
     */
    fun clearLab() {
        _currentNetwork.value = null
        _isAnalyzing.value = false
    }

    /**
     * Met à jour l'état d'analyse
     */
    fun setAnalyzing(isAnalyzing: Boolean) {
        _isAnalyzing.value = isAnalyzing
    }
    
    /**
     * Exécute un script Python
     */
    fun executeScript(script: Script) {
        viewModelScope.launch {
            try {
                android.util.Log.d("LabViewModel", "Exécution du script: ${script.name}")
                android.util.Log.d("LabViewModel", "Code Python:\n${script.command}")
                
                // Marquer le script comme en cours d'exécution
                _runningScripts.value = _runningScripts.value + (script.id to true)
                _scriptOutputs.value = _scriptOutputs.value + (script.id to "> Démarrage de ${script.name}...\n")
                
                // Collecter l'output en temps réel
                launch {
                    scriptExecutor.output.collect { output ->
                        android.util.Log.d("LabViewModel", "Output reçu: $output")
                        _scriptOutputs.value = _scriptOutputs.value + (script.id to output)
                    }
                }
                
                // Collecter les erreurs
                launch {
                    scriptExecutor.error.collect { error ->
                        android.util.Log.e("LabViewModel", "Erreur: $error")
                        _scriptErrors.value = _scriptErrors.value + (script.id to error)
                    }
                }
                
                // Exécuter le script
                val result = scriptExecutor.executeScript(
                    scriptContent = script.command,
                    scriptName = script.name
                )
                
                // Marquer le script comme terminé
                _runningScripts.value = _runningScripts.value + (script.id to false)
                
                if (result.isFailure) {
                    android.util.Log.e("LabViewModel", "Échec de l'exécution: ${result.exceptionOrNull()?.message}")
                    _scriptErrors.value = _scriptErrors.value + (script.id to result.exceptionOrNull()?.message)
                } else {
                    android.util.Log.d("LabViewModel", "Exécution réussie!")
                }
            } catch (e: Exception) {
                android.util.Log.e("LabViewModel", "Exception dans executeScript", e)
                _runningScripts.value = _runningScripts.value + (script.id to false)
                _scriptErrors.value = _scriptErrors.value + (script.id to e.message)
            }
        }
    }
    
    /**
     * Arrête l'exécution d'un script
     */
    fun stopScript(script: Script) {
        scriptExecutor.stopExecution()
        _runningScripts.value = _runningScripts.value + (script.id to false)
    }
    
    /**
     * Récupère l'output d'un script
     */
    fun getScriptOutput(scriptId: String): String {
        return _scriptOutputs.value[scriptId] ?: ""
    }
    
    /**
     * Vérifie si un script est en cours d'exécution
     */
    fun isScriptRunning(scriptId: String): Boolean {
        return _runningScripts.value[scriptId] ?: false
    }
    
    /**
     * Efface l'output d'un script
     */
    fun clearScriptOutput(scriptId: String) {
        _scriptOutputs.value = _scriptOutputs.value - scriptId
        _scriptErrors.value = _scriptErrors.value - scriptId
    }
}

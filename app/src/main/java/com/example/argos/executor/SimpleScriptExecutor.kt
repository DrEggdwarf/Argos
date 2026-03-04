package com.example.argos.executor

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Exécuteur de scripts simple qui affiche le contenu du script
 * (En attendant l'intégration complète de Chaquopy)
 */
class SimpleScriptExecutor(private val context: Context) {
    
    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()
    
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * Simule l'exécution d'un script Python
     */
    suspend fun executeScript(
        scriptContent: String,
        scriptName: String = "script"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            _isRunning.value = true
            _error.value = null
            _output.value = "=== Exécution du script: $scriptName ===\n\n"
            _output.value += "--- Contenu du script ---\n"
            _output.value += scriptContent
            _output.value += "\n\n--- Fin du script ---\n\n"
            
            // Simulation d'une exécution
            delay(500)
            
            _output.value += "[INFO] Mode simulation\n"
            _output.value += "[INFO] Pour exécuter réellement les scripts Python, intégrez Chaquopy\n"
            _output.value += "[INFO] Script chargé avec succès ✓\n"
            _output.value += "[INFO] ${scriptContent.lines().size} ligne(s) de code Python\n"
            
            Result.success("Script simulé avec succès")
            
        } catch (e: Exception) {
            android.util.Log.e("SimpleScriptExecutor", "Erreur", e)
            val errorMessage = "Erreur: ${e.message}"
            _output.value += "\n[ERROR] $errorMessage\n"
            _error.value = errorMessage
            Result.failure(e)
        } finally {
            _isRunning.value = false
        }
    }
    
    /**
     * Arrête l'exécution en cours
     */
    fun stopExecution() {
        _isRunning.value = false
        _output.value += "\n[INFO] Exécution arrêtée par l'utilisateur\n"
    }
}

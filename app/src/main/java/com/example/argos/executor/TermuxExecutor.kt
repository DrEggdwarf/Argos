package com.example.argos.executor

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

/**
 * Exécute des scripts Python via Termux
 */
class TermuxExecutor(private val context: Context) {
    
    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()
    
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * Vérifie si Termux est installé
     */
    fun isTermuxInstalled(): Boolean {
        return try {
            val pm = context.packageManager
            // Essayer plusieurs identifiants de package possibles
            val termuxPackages = listOf(
                "com.termux",
                "com.termux.app",
                "com.termux.boot"
            )
            
            termuxPackages.any { packageName ->
                try {
                    pm.getPackageInfo(packageName, 0)
                    android.util.Log.d("TermuxExecutor", "Termux trouvé: $packageName")
                    true
                } catch (e: Exception) {
                    false
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("TermuxExecutor", "Erreur vérification Termux", e)
            false
        }
    }
    
    /**
     * Exécute un script Python via Termux
     */
    suspend fun executeScript(
        scriptContent: String,
        scriptName: String = "script"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            _isRunning.value = true
            _error.value = null
            _output.value = "> Préparation de l'exécution...\n"
            
            val termuxDetected = isTermuxInstalled()
            if (termuxDetected) {
                _output.value += "> Termux détecté ✓\n"
            } else {
                _output.value += "> Note: Termux non détecté, tentative d'exécution directe...\n"
            }
            
            // Créer un fichier temporaire pour le script
            val scriptDir = File(context.filesDir, "scripts")
            if (!scriptDir.exists()) {
                scriptDir.mkdirs()
            }
            
            val scriptFile = File(scriptDir, "${scriptName.replace(" ", "_")}.py")
            scriptFile.writeText(scriptContent)
            
            _output.value += "> Script sauvegardé: ${scriptFile.absolutePath}\n"
            _output.value += "> Exécution via Termux...\n\n"
            
            // Essayer différentes méthodes d'exécution
            val result = when {
                termuxDetected -> {
                    _output.value += "> Tentative d'exécution via Termux...\n"
                    executeViaTermux(scriptFile.absolutePath)
                }
                else -> {
                    _output.value += "> Exécution en mode simulation...\n"
                    simulateExecution(scriptContent)
                }
            }
            
            result
            
        } catch (e: Exception) {
            android.util.Log.e("TermuxExecutor", "Erreur d'exécution", e)
            val errorMessage = "Erreur: ${e.message}"
            _output.value += "\n[ERROR] $errorMessage\n"
            _error.value = errorMessage
            Result.failure(e)
        } finally {
            _isRunning.value = false
        }
    }
    
    /**
     * Mode simulation pour tester sans Termux
     */
    private fun simulateExecution(scriptContent: String): Result<String> {
        _output.value += "\n[MODE SIMULATION - Termux non disponible]\n"
        _output.value += "\nPour une exécution réelle :\n"
        _output.value += "1. Installez Termux depuis F-Droid\n"
        _output.value += "2. Dans Termux: pkg install python\n"
        _output.value += "3. Relancez votre script\n\n"
        _output.value += "--- Aperçu du script ---\n"
        _output.value += scriptContent
        _output.value += "\n--- Fin du script ---\n"
        return Result.success("Simulation effectuée")
    }
    
    /**
     * Exécute via Termux
     */
    private suspend fun executeViaTermux(scriptPath: String): Result<String> {
        return try {
            // Utiliser Runtime.exec pour exécuter directement
            val process = Runtime.getRuntime().exec(
                arrayOf(
                    "/data/data/com.termux/files/usr/bin/python",
                    scriptPath
                )
            )
            
            // Lire la sortie
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val errorReader = BufferedReader(InputStreamReader(process.errorStream))
            
            val output = StringBuilder()
            
            // Lire stdout
            reader.forEachLine { line ->
                output.append(line).append("\n")
                _output.value += "$line\n"
                android.util.Log.d("TermuxExecutor", "stdout: $line")
            }
            
            // Lire stderr
            errorReader.forEachLine { line ->
                output.append("[ERROR] $line\n")
                _output.value += "[ERROR] $line\n"
                android.util.Log.e("TermuxExecutor", "stderr: $line")
            }
            
            val exitCode = process.waitFor()
            
            if (exitCode == 0) {
                _output.value += "\n> Exécution terminée avec succès\n"
                Result.success(output.toString())
            } else {
                _output.value += "\n[ERROR] Code de sortie: $exitCode\n"
                Result.failure(Exception("Script terminé avec le code $exitCode"))
            }
            
        } catch (e: Exception) {
            android.util.Log.e("TermuxExecutor", "Erreur Runtime.exec", e)
            _output.value += "\n[ERROR] ${e.message}\n"
            _output.value += "\n[INFO] Tentative d'ouverture de Termux...\n"
            
            // Fallback: Ouvrir Termux avec la commande
            openInTermux(scriptPath)
            Result.failure(e)
        }
    }
    
    /**
     * Ouvre Termux avec le script à exécuter
     */
    private fun openInTermux(scriptPath: String) {
        try {
            val intent = Intent().apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("termux://x/$scriptPath")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            _output.value += "\n[INFO] Termux ouvert. Exécutez manuellement le script.\n"
        } catch (e: Exception) {
            android.util.Log.e("TermuxExecutor", "Erreur ouverture Termux", e)
            _output.value += "\n[ERROR] Impossible d'ouvrir Termux: ${e.message}\n"
        }
    }
    
    /**
     * Arrête l'exécution du script
     */
    fun stopExecution() {
        _output.value += "\n[INFO] Arrêt du script...\n"
        _isRunning.value = false
    }
    
    /**
     * Efface la sortie du terminal
     */
    fun clearOutput() {
        _output.value = ""
        _error.value = null
    }
}


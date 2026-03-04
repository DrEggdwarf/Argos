package com.example.argos.executor

import android.content.Context
import android.content.Intent
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Exécute des scripts Python via Termux en utilisant les fichiers partagés
 */
class TermuxAPIExecutor(private val context: Context) {
    
    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()
    
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    // Dossier partagé pour la communication avec Termux
    // Utilise le dossier Download qui est accessible
    private val sharedDir = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        "Argos"
    )
    
    init {
        // Créer le dossier partagé
        if (!sharedDir.exists()) {
            sharedDir.mkdirs()
        }
        android.util.Log.d("TermuxAPIExecutor", "Dossier partagé: ${sharedDir.absolutePath}")
    }
    
    /**
     * Vérifie si Termux est installé
     */
    fun isTermuxInstalled(): Boolean {
        return try {
            val pm = context.packageManager
            
            // DEBUG : Lister tous les packages qui contiennent "termux"
            android.util.Log.d("TermuxAPIExecutor", "=== Recherche de Termux ===")
            val allPackages = pm.getInstalledPackages(0)
            val termuxRelated = allPackages.filter { pkg ->
                pkg.packageName.contains("termux", ignoreCase = true)
            }
            
            if (termuxRelated.isNotEmpty()) {
                android.util.Log.d("TermuxAPIExecutor", "Packages Termux trouvés:")
                termuxRelated.forEach { pkg ->
                    android.util.Log.d("TermuxAPIExecutor", "  - ${pkg.packageName}")
                }
            } else {
                android.util.Log.d("TermuxAPIExecutor", "Aucun package Termux trouvé dans les apps installées")
            }
            
            // Essayer plusieurs noms de package possibles
            val termuxPackages = listOf(
                "com.termux",
                "com.termux.app"
            )
            
            val found = termuxPackages.any { packageName ->
                try {
                    pm.getPackageInfo(packageName, 0)
                    android.util.Log.d("TermuxAPIExecutor", "Termux trouvé: $packageName")
                    true
                } catch (e: Exception) {
                    android.util.Log.d("TermuxAPIExecutor", "Package $packageName non trouvé")
                    false
                }
            }
            
            // Si aucun package standard trouvé, utiliser le premier package termux trouvé
            if (!found && termuxRelated.isNotEmpty()) {
                android.util.Log.d("TermuxAPIExecutor", "Utilisation du package: ${termuxRelated.first().packageName}")
                return true
            }
            
            android.util.Log.d("TermuxAPIExecutor", "Termux installé: $found")
            found
        } catch (e: Exception) {
            android.util.Log.e("TermuxAPIExecutor", "Erreur vérification Termux", e)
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
            _output.value = "▶ Exécution de: $scriptName\n\n"
            
            // 1. Écrire le script Python
            val scriptFile = File(sharedDir, "script.py")
            scriptFile.writeText(scriptContent)
            
            // 2. Créer un script shell pour lancer Python et capturer la sortie
            val launcherScript = """
                #!/data/data/com.termux/files/usr/bin/bash
                cd ${sharedDir.absolutePath}
                python script.py > output.txt 2>&1
                echo "DONE" >> output.txt
            """.trimIndent()
            
            val launcherFile = File(sharedDir, "run.sh")
            launcherFile.writeText(launcherScript)
            launcherFile.setExecutable(true)
            
            // 3. Nettoyer l'ancien output
            val outputFile = File(sharedDir, "output.txt")
            if (outputFile.exists()) {
                outputFile.delete()
            }
            
            // Lancer Termux en arrière-plan
            val launched = launchTermuxBackground(launcherFile.absolutePath)
            
            if (launched) {
                _output.value += "⏳ Exécution en cours...\n\n"
            } else {
                _output.value += "⚠️ Ouvrez Termux et collez la commande\n\n"
            }
            
            // 5. Attendre que l'exécution se termine
            var attempts = 0
            val maxAttempts = 30 // 30 secondes max
            
            while (attempts < maxAttempts) {
                delay(1000)
                attempts++
                
                if (outputFile.exists()) {
                    try {
                        val content = outputFile.readText()
                        
                        if (content.contains("DONE")) {
                            // Afficher uniquement le résultat, sans info supplémentaire
                            _output.value = "▶ Exécution de: $scriptName\n\n"
                            _output.value += "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                            _output.value += content.replace("DONE", "").trim()
                            _output.value += "\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                            _output.value += "\n✓ Terminé en ${attempts}s\n"
                            return@withContext Result.success(content)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("TermuxAPIExecutor", "Erreur lecture", e)
                    }
                }
                
                // Afficher un point toutes les secondes
                if (attempts % 5 == 0) {
                    _output.value += "${attempts}s "
                } else {
                    _output.value += "."
                }
            }
            
            _output.value += "\n\n⚠️ Aucun résultat après ${maxAttempts}s\n"
            Result.failure(Exception("Timeout"))
            
        } catch (e: Exception) {
            android.util.Log.e("TermuxAPIExecutor", "Erreur", e)
            val errorMessage = "Erreur: ${e.message}"
            _output.value += "\n[ERREUR] $errorMessage\n"
            _error.value = errorMessage
            Result.failure(e)
        } finally {
            _isRunning.value = false
        }
    }
    
    /**
     * Lance Termux en arrière-plan via RUN_COMMAND
     */
    private fun launchTermuxBackground(scriptPath: String): Boolean {
        android.util.Log.d("TermuxAPIExecutor", "Lancement de Termux: $scriptPath")
        
        // Méthode correcte selon la documentation Termux
        try {
            val intent = Intent()
            intent.action = "com.termux.RUN_COMMAND"
            intent.setClassName("com.termux", "com.termux.app.RunCommandService")
            intent.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            intent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf(scriptPath))
            intent.putExtra("com.termux.RUN_COMMAND_WORKDIR", sharedDir.absolutePath)
            intent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            intent.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0") // 0 = ne pas créer de session
            
            context.startService(intent)
            android.util.Log.d("TermuxAPIExecutor", "Intent envoyé au service")
            return true
        } catch (e: SecurityException) {
            android.util.Log.e("TermuxAPIExecutor", "Erreur de permission: ${e.message}")
            android.util.Log.e("TermuxAPIExecutor", "Vérifiez que ~/.termux/tasker/allow-external-apps existe")
            
            // Fallback : Ouvrir Termux
            openTermux()
            return false
        } catch (e: Exception) {
            android.util.Log.e("TermuxAPIExecutor", "Erreur lancement", e)
            openTermux()
            return false
        }
    }
    
    /**
     * Ouvre simplement Termux
     */
    private fun openTermux() {
        try {
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage("com.termux")
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                android.util.Log.d("TermuxAPIExecutor", "Termux ouvert")
            }
        } catch (e: Exception) {
            android.util.Log.e("TermuxAPIExecutor", "Impossible d'ouvrir Termux", e)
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

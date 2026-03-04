package com.example.argos.executor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Exécuteur manuel optimisé : crée les fichiers et copie la commande dans le presse-papier
 */
class ManualTermuxExecutor(private val context: Context) {
    
    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()
    
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    // Utilise le dossier Download qui est plus accessible
    private val sharedDir = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        "Argos"
    )
    
    init {
        if (!sharedDir.exists()) {
            sharedDir.mkdirs()
        }
        android.util.Log.d("ManualTermuxExecutor", "Dossier: ${sharedDir.absolutePath}")
    }
    
    /**
     * Exécute un script Python
     */
    suspend fun executeScript(
        scriptContent: String,
        scriptName: String = "script"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            _isRunning.value = true
            _error.value = null
            _output.value = "=== Préparation du script: $scriptName ===\n\n"
            
            // 1. Créer le script Python
            val scriptFile = File(sharedDir, "script.py")
            scriptFile.writeText(scriptContent)
            _output.value += "[✓] Script créé\n"
            
            // 2. Créer le runner bash
            val runScript = """
                #!/data/data/com.termux/files/usr/bin/bash
                cd ${sharedDir.absolutePath}
                python script.py > output.txt 2>&1
                echo "DONE" >> output.txt
            """.trimIndent()
            
            val runFile = File(sharedDir, "run.sh")
            runFile.writeText(runScript)
            runFile.setExecutable(true)
            _output.value += "[✓] Runner créé\n\n"
            
            // 3. Nettoyer l'ancien output
            val outputFile = File(sharedDir, "output.txt")
            if (outputFile.exists()) {
                outputFile.delete()
            }
            
            // 4. Calculer la commande Termux
            val command = "cd ~/storage/shared/Download/Argos && bash run.sh"
            
            // 5. Copier la commande dans le presse-papier
            withContext(Dispatchers.Main) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Commande Termux", command)
                clipboard.setPrimaryClip(clip)
                
                Toast.makeText(
                    context,
                    "Commande copiée ! Collez-la dans Termux",
                    Toast.LENGTH_LONG
                ).show()
            }
            
            _output.value += "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
            _output.value += "Commande copiée dans le presse-papier !\n"
            _output.value += "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n"
            _output.value += "1. Ouvrez Termux\n"
            _output.value += "2. Collez la commande (appui long)\n"
            _output.value += "3. Appuyez sur Entrée\n"
            _output.value += "4. Le résultat apparaîtra ici\n\n"
            _output.value += "Commande:\n"
            _output.value += "$command\n"
            _output.value += "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n"
            
            // 6. Ouvrir Termux
            try {
                val pm = context.packageManager
                val intent = pm.getLaunchIntentForPackage("com.termux")
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    _output.value += "[✓] Termux ouvert\n"
                }
            } catch (e: Exception) {
                android.util.Log.e("ManualTermuxExecutor", "Erreur ouverture Termux", e)
            }
            
            // 7. Attendre le résultat
            _output.value += "\n[INFO] En attente du résultat...\n"
            var attempts = 0
            val maxAttempts = 60 // 60 secondes
            
            while (attempts < maxAttempts) {
                delay(1000)
                attempts++
                
                if (outputFile.exists()) {
                    try {
                        val content = outputFile.readText()
                        if (content.contains("DONE")) {
                            _output.value += "\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                            _output.value += "Résultat:\n"
                            _output.value += "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                            _output.value += content.replace("DONE", "").trim()
                            _output.value += "\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                            return@withContext Result.success(content)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("ManualTermuxExecutor", "Erreur lecture", e)
                    }
                }
                
                if (attempts % 10 == 0) {
                    _output.value += " ${attempts}s"
                }
            }
            
            _output.value += "\n[INFO] En attente du résultat...\n"
            _output.value += "[INFO] Exécutez la commande dans Termux si ce n'est pas déjà fait\n"
            Result.failure(Exception("En attente"))
            
        } catch (e: Exception) {
            android.util.Log.e("ManualTermuxExecutor", "Erreur", e)
            _error.value = e.message
            Result.failure(e)
        } finally {
            _isRunning.value = false
        }
    }
    
    fun stopExecution() {
        _isRunning.value = false
    }
}

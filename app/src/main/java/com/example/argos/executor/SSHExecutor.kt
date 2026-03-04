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
 * Exécute des commandes SSH via Termux
 */
class SSHExecutor(private val context: Context) {
    
    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()
    
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    
    private val sharedDir = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        "Argos/ssh"
    )
    
    init {
        if (!sharedDir.exists()) {
            sharedDir.mkdirs()
        }
    }
    
    /**
     * Établit une connexion SSH
     */
    suspend fun connect(host: String, username: String, password: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            _output.value = "Connecting to $username@$host...\n"
            
            // Créer un script SSH avec clé (pas de mot de passe nécessaire)
            // Prérequis : Avoir copié la clé SSH avec ssh-copy-id
            val sshScript = """
                #!/data/data/com.termux/files/usr/bin/bash
                cd ${sharedDir.absolutePath}
                
                # Connexion SSH avec clé publique
                ssh -o StrictHostKeyChecking=no -o BatchMode=yes $username@$host "echo 'SSH_CONNECTED'; hostname; whoami; pwd" > ssh_output.txt 2>&1
                
                echo "DONE" >> ssh_output.txt
            """.trimIndent()
            
            val scriptFile = File(sharedDir, "ssh_connect.sh")
            scriptFile.writeText(sshScript)
            scriptFile.setExecutable(true)
            
            // Nettoyer l'ancien output
            val outputFile = File(sharedDir, "ssh_output.txt")
            if (outputFile.exists()) {
                outputFile.delete()
            }
            
            // Lancer via Termux
            launchTermux(scriptFile.absolutePath)
            
            // Attendre le résultat
            var attempts = 0
            while (attempts < 30) {
                delay(1000)
                attempts++
                
                if (outputFile.exists()) {
                    val content = outputFile.readText()
                    if (content.contains("DONE")) {
                        _output.value += content.replace("DONE", "").trim()
                        _output.value += "\n\n┌──(kali㉿kali-raspberry-pi)-[~]\n└─\$ "
                        _isConnected.value = true
                        return@withContext Result.success("Connecté")
                    }
                }
            }
            
            Result.failure(Exception("Timeout"))
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Envoie une commande SSH
     */
    suspend fun sendCommand(host: String, username: String, password: String, command: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Ajouter la commande à l'output
            _output.value += "$command\n"
            
            // Créer un script pour exécuter la commande
            val cmdScript = """
                #!/data/data/com.termux/files/usr/bin/bash
                cd ${sharedDir.absolutePath}
                
                ssh -o StrictHostKeyChecking=no $username@$host "$command" > ssh_cmd_output.txt 2>&1
                echo "DONE" >> ssh_cmd_output.txt
            """.trimIndent()
            
            val scriptFile = File(sharedDir, "ssh_cmd.sh")
            scriptFile.writeText(cmdScript)
            scriptFile.setExecutable(true)
            
            // Nettoyer l'ancien output
            val outputFile = File(sharedDir, "ssh_cmd_output.txt")
            if (outputFile.exists()) {
                outputFile.delete()
            }
            
            // Lancer via Termux
            launchTermux(scriptFile.absolutePath)
            
            // Attendre le résultat (timeout plus long pour commandes longues)
            var attempts = 0
            val maxAttempts = if (command.contains("apt") || command.contains("install")) 60 else 30
            
            while (attempts < maxAttempts) {
                delay(1000)
                attempts++
                
                if (outputFile.exists()) {
                    val content = outputFile.readText()
                    if (content.contains("DONE")) {
                        val result = content.replace("DONE", "").trim()
                        _output.value += "$result\n"
                        _output.value += "┌──(kali㉿kali-raspberry-pi)-[~]\n└─\$ "
                        return@withContext Result.success(result)
                    }
                }
                
                // Feedback visuel toutes les 5 secondes
                if (attempts % 5 == 0) {
                    android.util.Log.d("SSHExecutor", "En attente... ${attempts}s")
                }
            }
            
            _output.value += "Timeout après ${maxAttempts}s\n"
            _output.value += "┌──(kali㉿kali-raspberry-pi)-[~]\n└─\$ "
            Result.failure(Exception("Timeout"))
            
        } catch (e: Exception) {
            _output.value += "Error: ${e.message}\n"
            _output.value += "┌──(kali㉿kali-raspberry-pi)-[~]\n└─\$ "
            Result.failure(e)
        }
    }
    
    /**
     * Lance Termux avec un script
     */
    private fun launchTermux(scriptPath: String) {
        try {
            val intent = Intent()
            intent.action = "com.termux.RUN_COMMAND"
            intent.setClassName("com.termux", "com.termux.app.RunCommandService")
            intent.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            intent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf(scriptPath))
            intent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            
            context.startService(intent)
        } catch (e: Exception) {
            android.util.Log.e("SSHExecutor", "Erreur lancement Termux", e)
        }
    }
    
    /**
     * Déconnecte SSH
     */
    fun disconnect() {
        _isConnected.value = false
        _output.value += "\nConnection closed.\n"
    }
}

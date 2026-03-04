package com.example.argos.ssh

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Service pour gérer les templates HTML sur le Raspberry Pi
 */
class HTMLTemplateService(private val context: Context) {
    private val sshService = SSHService(context)
    
    /**
     * Liste tous les fichiers HTML disponveč dans /home/kali/argos/api/templates/custom/
     */
    suspend fun listHtmlFiles(): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("HTMLTemplateService", "Liste des templates HTML")
            
            val command = "ls -1 /home/kali/argos/api/templates/custom/*.html 2>/dev/null || echo 'NONE'"
            val result = sshService.executeCommand(command)
            
            if (result.isSuccess) {
                val output = result.getOrNull() ?: ""
                
                if (output.trim() == "NONE" || output.isBlank()) {
                    android.util.Log.d("HTMLTemplateService", "Aucun fichier trouvé")
                    return@withContext Result.success(emptyList())
                }
                
                // Parser la liste des fichiers
                val files = output.split("\n")
                    .filter { it.isNotBlank() && it.endsWith(".html") }
                    .map { it.trim() }
                    .map { it.substringAfterLast("/") } // Garder seulement le nom du fichier
                
                android.util.Log.d("HTMLTemplateService", "✓ ${files.size} fichiers trouvés")
                Result.success(files)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Erreur listing"))
            }
        } catch (e: Exception) {
            android.util.Log.e("HTMLTemplateService", "Erreur listing", e)
            Result.failure(e)
        }
    }
    
    /**
     * Supprime un fichier HTML
     */
    suspend fun deleteHtmlFile(fileName: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("HTMLTemplateService", "Suppression: $fileName")
            
            val command = "rm -f /home/kali/argos/api/templates/custom/$fileName"
            val result = sshService.executeCommand(command)
            
            if (result.isSuccess) {
                android.util.Log.d("HTMLTemplateService", "✓ Fichier supprimé")
                Result.success(Unit)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Erreur suppression"))
            }
        } catch (e: Exception) {
            android.util.Log.e("HTMLTemplateService", "Erreur suppression", e)
            Result.failure(e)
        }
    }
}


package com.example.argos.manager

import android.content.Context
import com.example.argos.data.Script
import com.example.argos.data.ScriptMetadata
import com.example.argos.data.SecurityType
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Gestionnaire des scripts basé sur les fichiers
 * Lit les scripts depuis assets/scripts/ et les fichiers locaux
 */
class ScriptFileManager(private val context: Context) {
    
    private val gson = Gson()
    private val scriptsDir = File(context.filesDir, "scripts")
    
    init {
        // Créer le dossier scripts s'il n'existe pas
        if (!scriptsDir.exists()) {
            scriptsDir.mkdirs()
        }
        android.util.Log.d("ScriptFileManager", "Dossier scripts: ${scriptsDir.absolutePath}")
    }
    
    /**
     * Charge tous les scripts disponibles
     */
    fun getAllScripts(): Flow<List<Script>> = flow {
        val scripts = mutableListOf<Script>()
        
        // Charger depuis assets (scripts par défaut)
        scripts.addAll(loadScriptsFromAssets())
        
        // Charger depuis le dossier local (scripts utilisateur)
        scripts.addAll(loadScriptsFromLocal())
        
        emit(scripts)
    }.flowOn(Dispatchers.IO)
    
    /**
     * Charge un script par son ID
     */
    suspend fun getScriptById(scriptId: String): Script? = withContext(Dispatchers.IO) {
        // Chercher d'abord dans les assets
        loadScriptFromAssets(scriptId) ?: loadScriptFromLocal(scriptId)
    }
    
    /**
     * Sauvegarde un script (crée le dossier + fichiers)
     */
    suspend fun saveScript(script: Script) = withContext(Dispatchers.IO) {
        val scriptDir = File(scriptsDir, script.id)
        if (!scriptDir.exists()) {
            scriptDir.mkdirs()
        }
        
        // Sauvegarder le contenu Python
        val scriptFile = File(scriptDir, "script.py")
        scriptFile.writeText(script.command)
        
        // Sauvegarder les métadonnées
        val metadata = ScriptMetadata.fromScript(script)
        val metadataFile = File(scriptDir, "metadata.json")
        metadataFile.writeText(gson.toJson(metadata))
    }
    
    /**
     * Crée un script à partir d'un fichier sélectionné
     */
    suspend fun createScriptFromFile(
        scriptName: String,
        fileUri: String,
        targetTypes: List<SecurityType>,
        isAutoEnabled: Boolean,
        isRaspberryOnly: Boolean
    ): Script = withContext(Dispatchers.IO) {
        // Lire le contenu du fichier depuis l'URI
        val scriptContent = try {
            val uri = android.net.Uri.parse(fileUri)
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw Exception("Impossible de lire le fichier")
        } catch (e: Exception) {
            android.util.Log.e("ScriptFileManager", "Erreur lecture fichier", e)
            throw e
        }
        
        android.util.Log.d("ScriptFileManager", "Contenu lu: ${scriptContent.length} caractères")
        
        // Créer le script
        val script = Script(
            id = "script_${System.currentTimeMillis()}",
            name = scriptName,
            description = "Script personnalisé",
            command = scriptContent,
            targetTypes = targetTypes,
            isAutoEnabled = isAutoEnabled,
            isRaspberryOnly = isRaspberryOnly,
            isRunning = false,
            lastOutput = "",
            lastExecutionTime = 0L
        )
        
        // Sauvegarder le script
        saveScript(script)
        
        android.util.Log.d("ScriptFileManager", "Script créé: ${script.id} dans ${scriptsDir.absolutePath}")
        
        script
    }
    
    /**
     * Supprime un script
     */
    suspend fun deleteScript(scriptId: String) = withContext(Dispatchers.IO) {
        val scriptDir = File(scriptsDir, scriptId)
        if (scriptDir.exists()) {
            scriptDir.deleteRecursively()
        }
    }
    
    /**
     * Met à jour les métadonnées d'un script
     */
    suspend fun updateScriptMetadata(scriptId: String, updateFn: (ScriptMetadata) -> ScriptMetadata) = withContext(Dispatchers.IO) {
        val scriptDir = File(scriptsDir, scriptId)
        val metadataFile = File(scriptDir, "metadata.json")
        
        if (metadataFile.exists()) {
            try {
                val currentMetadata = gson.fromJson(metadataFile.readText(), ScriptMetadata::class.java)
                val updatedMetadata = updateFn(currentMetadata)
                metadataFile.writeText(gson.toJson(updatedMetadata))
            } catch (e: Exception) {
                android.util.Log.e("ScriptFileManager", "Erreur mise à jour métadonnées", e)
            }
        }
    }
    
    /**
     * Charge les scripts depuis assets
     */
    private suspend fun loadScriptsFromAssets(): List<Script> = withContext(Dispatchers.IO) {
        val scripts = mutableListOf<Script>()
        
        try {
            val assets = context.assets.list("scripts")
            assets?.forEach { scriptFolder ->
                if (scriptFolder != null) {
                    loadScriptFromAssets(scriptFolder)?.let { script ->
                        scripts.add(script)
                    }
                }
            }
        } catch (e: IOException) {
            android.util.Log.e("ScriptFileManager", "Erreur lecture assets", e)
        }
        
        scripts
    }
    
    /**
     * Charge un script spécifique depuis assets
     */
    private suspend fun loadScriptFromAssets(scriptId: String): Script? = withContext(Dispatchers.IO) {
        try {
            // Charger les métadonnées
            val metadataJson = context.assets.open("scripts/$scriptId/metadata.json").bufferedReader().use { it.readText() }
            val metadata = gson.fromJson(metadataJson, ScriptMetadata::class.java)
            
            // Charger le contenu Python
            val scriptContent = context.assets.open("scripts/$scriptId/script.py").bufferedReader().use { it.readText() }
            
            metadata.toScript(scriptContent)
        } catch (e: Exception) {
            android.util.Log.e("ScriptFileManager", "Erreur chargement script $scriptId", e)
            null
        }
    }
    
    /**
     * Charge les scripts depuis le dossier local
     */
    private suspend fun loadScriptsFromLocal(): List<Script> = withContext(Dispatchers.IO) {
        val scripts = mutableListOf<Script>()
        
        if (scriptsDir.exists()) {
            scriptsDir.listFiles()?.forEach { scriptDir ->
                if (scriptDir.isDirectory) {
                    loadScriptFromLocal(scriptDir.name)?.let { script ->
                        scripts.add(script)
                    }
                }
            }
        }
        
        scripts
    }
    
    /**
     * Charge un script spécifique depuis le dossier local
     */
    private suspend fun loadScriptFromLocal(scriptId: String): Script? = withContext(Dispatchers.IO) {
        try {
            val scriptDir = File(scriptsDir, scriptId)
            val metadataFile = File(scriptDir, "metadata.json")
            val scriptFile = File(scriptDir, "script.py")
            
            if (metadataFile.exists() && scriptFile.exists()) {
                val metadataJson = metadataFile.readText()
                val metadata = gson.fromJson(metadataJson, ScriptMetadata::class.java)
                val scriptContent = scriptFile.readText()
                
                metadata.toScript(scriptContent)
            } else {
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("ScriptFileManager", "Erreur chargement script local $scriptId", e)
            null
        }
    }
}

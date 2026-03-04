package com.example.argos.repository

import com.example.argos.data.ArgosDatabase
import com.example.argos.data.Script
import com.example.argos.data.ScriptEntity
import com.example.argos.data.SecurityType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository pour gérer les scripts avec la base de données
 */
class ScriptRepository(
    private val database: ArgosDatabase
) {
    private val scriptDao = database.scriptDao()
    
    /**
     * Récupère tous les scripts
     */
    fun getAllScripts(): Flow<List<Script>> {
        return scriptDao.getAllScripts().map { entities ->
            entities.map { ScriptEntity.toScript(it) }
        }
    }
    
    /**
     * Récupère un script par son ID
     */
    suspend fun getScriptById(scriptId: String): Script? {
        val entity = scriptDao.getScriptById(scriptId)
        return entity?.let { ScriptEntity.toScript(it) }
    }
    
    /**
     * Récupère les scripts compatibles avec un type de sécurité
     */
    fun getScriptsBySecurityType(securityType: SecurityType): Flow<List<Script>> {
        return scriptDao.getScriptsBySecurityType("%${securityType.name}%").map { entities ->
            entities.map { ScriptEntity.toScript(it) }
        }
    }
    
    /**
     * Récupère les scripts activés pour l'auto-exécution
     */
    fun getAutoEnabledScripts(): Flow<List<Script>> {
        return scriptDao.getAutoEnabledScripts().map { entities ->
            entities.map { ScriptEntity.toScript(it) }
        }
    }
    
    /**
     * Récupère les scripts pour Raspberry Pi uniquement
     */
    fun getRaspberryOnlyScripts(): Flow<List<Script>> {
        return scriptDao.getRaspberryOnlyScripts().map { entities ->
            entities.map { ScriptEntity.toScript(it) }
        }
    }
    
    /**
     * Recherche des scripts par nom
     */
    fun searchScripts(query: String): Flow<List<Script>> {
        val searchQuery = "%$query%"
        return scriptDao.searchScripts(searchQuery).map { entities ->
            entities.map { ScriptEntity.toScript(it) }
        }
    }
    
    /**
     * Sauvegarde un script (insert ou update)
     */
    suspend fun saveScript(script: Script) {
        val entity = ScriptEntity.fromScript(script)
        scriptDao.insertOrUpdateScript(entity)
    }
    
    /**
     * Supprime un script
     */
    suspend fun deleteScript(script: Script) {
        val entity = ScriptEntity.fromScript(script)
        scriptDao.deleteScript(entity)
    }
    
    /**
     * Supprime un script par ID
     */
    suspend fun deleteScriptById(scriptId: String) {
        scriptDao.deleteScriptById(scriptId)
    }
    
    /**
     * Met à jour le statut d'auto-exécution d'un script
     */
    suspend fun updateAutoEnabled(scriptId: String, isEnabled: Boolean) {
        scriptDao.updateAutoEnabled(scriptId, isEnabled)
    }
    
    /**
     * Met à jour le statut Raspberry Pi d'un script
     */
    suspend fun updateRaspberryOnly(scriptId: String, isRaspberryOnly: Boolean) {
        scriptDao.updateRaspberryOnly(scriptId, isRaspberryOnly)
    }
    
    /**
     * Met à jour le contenu d'un script
     */
    suspend fun updateScriptContent(scriptId: String, content: String) {
        scriptDao.updateScriptContent(scriptId, content)
    }
    
    /**
     * Compte le nombre total de scripts
     */
    suspend fun getScriptCount(): Int {
        return scriptDao.getScriptCount()
    }
    
    /**
     * Supprime tous les scripts
     */
    suspend fun deleteAllScripts() {
        scriptDao.deleteAllScripts()
    }
}

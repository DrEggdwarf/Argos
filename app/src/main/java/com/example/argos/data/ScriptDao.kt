package com.example.argos.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object) pour les opérations sur la table scripts
 */
@Dao
interface ScriptDao {
    
    /**
     * Récupère tous les scripts
     */
    @Query("SELECT * FROM scripts ORDER BY updatedAt DESC")
    fun getAllScripts(): Flow<List<ScriptEntity>>
    
    /**
     * Récupère un script par son ID
     */
    @Query("SELECT * FROM scripts WHERE id = :scriptId")
    suspend fun getScriptById(scriptId: String): ScriptEntity?
    
    /**
     * Récupère les scripts par type de sécurité
     */
    @Query("SELECT * FROM scripts WHERE targetTypes LIKE :securityType ORDER BY updatedAt DESC")
    fun getScriptsBySecurityType(securityType: String): Flow<List<ScriptEntity>>
    
    /**
     * Récupère les scripts activés pour l'auto-exécution
     */
    @Query("SELECT * FROM scripts WHERE isAutoEnabled = 1 ORDER BY updatedAt DESC")
    fun getAutoEnabledScripts(): Flow<List<ScriptEntity>>
    
    /**
     * Récupère les scripts pour Raspberry Pi uniquement
     */
    @Query("SELECT * FROM scripts WHERE isRaspberryOnly = 1 ORDER BY updatedAt DESC")
    fun getRaspberryOnlyScripts(): Flow<List<ScriptEntity>>
    
    /**
     * Recherche des scripts par nom
     */
    @Query("SELECT * FROM scripts WHERE name LIKE :searchQuery ORDER BY updatedAt DESC")
    fun searchScripts(searchQuery: String): Flow<List<ScriptEntity>>
    
    /**
     * Insère ou met à jour un script
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateScript(script: ScriptEntity)
    
    /**
     * Supprime un script
     */
    @Delete
    suspend fun deleteScript(script: ScriptEntity)
    
    /**
     * Supprime un script par ID
     */
    @Query("DELETE FROM scripts WHERE id = :scriptId")
    suspend fun deleteScriptById(scriptId: String)
    
    /**
     * Met à jour le statut d'auto-exécution d'un script
     */
    @Query("UPDATE scripts SET isAutoEnabled = :isEnabled, updatedAt = :timestamp WHERE id = :scriptId")
    suspend fun updateAutoEnabled(scriptId: String, isEnabled: Boolean, timestamp: Long = System.currentTimeMillis())
    
    /**
     * Met à jour le statut Raspberry Pi d'un script
     */
    @Query("UPDATE scripts SET isRaspberryOnly = :isRaspberryOnly, updatedAt = :timestamp WHERE id = :scriptId")
    suspend fun updateRaspberryOnly(scriptId: String, isRaspberryOnly: Boolean, timestamp: Long = System.currentTimeMillis())
    
    /**
     * Met à jour le contenu d'un script
     */
    @Query("UPDATE scripts SET content = :content, updatedAt = :timestamp WHERE id = :scriptId")
    suspend fun updateScriptContent(scriptId: String, content: String, timestamp: Long = System.currentTimeMillis())
    
    /**
     * Compte le nombre total de scripts
     */
    @Query("SELECT COUNT(*) FROM scripts")
    suspend fun getScriptCount(): Int
    
    /**
     * Supprime tous les scripts
     */
    @Query("DELETE FROM scripts")
    suspend fun deleteAllScripts()
}

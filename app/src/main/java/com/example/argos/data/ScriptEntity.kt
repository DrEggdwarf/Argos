package com.example.argos.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Entité Room pour stocker les scripts dans la base de données SQLite
 */
@Entity(tableName = "scripts")
data class ScriptEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val content: String, // Code Python complet
    val targetTypes: String, // JSON array des SecurityType
    val isAutoEnabled: Boolean,
    val isRaspberryOnly: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    /**
     * Convertit les targetTypes JSON en liste de SecurityType
     */
    fun getTargetTypesList(): List<SecurityType> {
        return try {
            val gson = Gson()
            val type = object : TypeToken<List<String>>() {}.type
            val stringList: List<String> = gson.fromJson(targetTypes, type)
            stringList.mapNotNull { typeName ->
                SecurityType.values().find { it.name == typeName }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Convertit une liste de SecurityType en JSON string
     */
    fun setTargetTypesList(types: List<SecurityType>) {
        val gson = Gson()
        val typeNames = types.map { it.name }
        // Note: Cette fonction ne peut pas modifier directement l'entité
        // Elle est utilisée pour créer une nouvelle entité avec les bons types
    }
    
    companion object {
        /**
         * Crée une ScriptEntity à partir d'un Script
         */
        fun fromScript(script: Script): ScriptEntity {
            val gson = Gson()
            val typeNames = script.targetTypes.map { it.name }
            val targetTypesJson = gson.toJson(typeNames)
            
            return ScriptEntity(
                id = script.id,
                name = script.name,
                description = script.description,
                content = script.command, // Le command devient le content
                targetTypes = targetTypesJson,
                isAutoEnabled = script.isAutoEnabled,
                isRaspberryOnly = script.isRaspberryOnly,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }
        
        /**
         * Convertit une ScriptEntity en Script
         */
        fun toScript(entity: ScriptEntity): Script {
            return Script(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                command = entity.content, // Le content devient le command
                targetTypes = entity.getTargetTypesList(),
                isAutoEnabled = entity.isAutoEnabled,
                isRaspberryOnly = entity.isRaspberryOnly,
                isRunning = false,
                lastOutput = "",
                lastExecutionTime = 0L
            )
        }
    }
}

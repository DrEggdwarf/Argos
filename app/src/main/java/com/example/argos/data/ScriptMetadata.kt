package com.example.argos.data

import com.google.gson.annotations.SerializedName

/**
 * Métadonnées d'un script stockées dans le fichier JSON
 */
data class ScriptMetadata(
    val id: String,
    val name: String,
    val description: String,
    @SerializedName("targetTypes")
    val targetTypes: List<String>,
    @SerializedName("isAutoEnabled")
    val isAutoEnabled: Boolean,
    @SerializedName("isRaspberryOnly")
    val isRaspberryOnly: Boolean,
    @SerializedName("createdAt")
    val createdAt: Long,
    @SerializedName("updatedAt")
    val updatedAt: Long
) {
    /**
     * Convertit les targetTypes en liste de SecurityType
     */
    fun getTargetTypesList(): List<SecurityType> {
        return targetTypes.mapNotNull { typeName ->
            SecurityType.values().find { it.name == typeName }
        }
    }
    
    /**
     * Convertit en Script pour la compatibilité avec l'UI existante
     */
    fun toScript(scriptContent: String): Script {
        return Script(
            id = id,
            name = name,
            description = description,
            command = scriptContent,
            targetTypes = getTargetTypesList(),
            isAutoEnabled = isAutoEnabled,
            isRaspberryOnly = isRaspberryOnly,
            isRunning = false,
            lastOutput = "",
            lastExecutionTime = 0L
        )
    }
    
    companion object {
        /**
         * Crée un ScriptMetadata à partir d'un Script
         */
        fun fromScript(script: Script): ScriptMetadata {
            return ScriptMetadata(
                id = script.id,
                name = script.name,
                description = script.description,
                targetTypes = script.targetTypes.map { it.name },
                isAutoEnabled = script.isAutoEnabled,
                isRaspberryOnly = script.isRaspberryOnly,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }
    }
}

package com.example.argos.data

/**
 * Représente un script d'analyse pour le Lab
 */
data class Script(
    val id: String,
    val name: String,
    val description: String,
    val command: String,
    val targetTypes: List<SecurityType>, // Types de réseaux compatibles
    val isAutoEnabled: Boolean = false,
    val isRaspberryOnly: Boolean = false, // Nécessite un Raspberry Pi
    val isRunning: Boolean = false,
    val lastOutput: String = "",
    val lastExecutionTime: Long = 0L
)

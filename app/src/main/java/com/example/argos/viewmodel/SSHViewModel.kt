package com.example.argos.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.executor.SSHExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour gérer le terminal SSH
 */
class SSHViewModel(private val context: Context) : ViewModel() {
    
    private val sshExecutor = SSHExecutor(context)
    
    private var currentHost = ""
    private var currentUsername = ""
    private var currentPassword = ""
    
    val output: StateFlow<String> = sshExecutor.output
    val isConnected: StateFlow<Boolean> = sshExecutor.isConnected
    
    /**
     * Envoie une commande SSH au Raspberry Pi
     */
    fun sendCommand(command: String) {
        viewModelScope.launch {
            sshExecutor.sendCommand(currentHost, currentUsername, currentPassword, command)
        }
    }
    
    /**
     * Initialise la connexion SSH
     */
    fun connect(host: String, username: String, password: String) {
        currentHost = host
        currentUsername = username
        currentPassword = password
        
        viewModelScope.launch {
            sshExecutor.connect(host, username, password)
        }
    }
    
    /**
     * Déconnecte SSH
     */
    fun disconnect() {
        sshExecutor.disconnect()
    }
}

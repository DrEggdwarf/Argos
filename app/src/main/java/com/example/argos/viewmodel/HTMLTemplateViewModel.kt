package com.example.argos.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.argos.ssh.HTMLTemplateService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HTMLTemplateViewModel(private val context: Context) : ViewModel() {
    private val htmlTemplateService = HTMLTemplateService(context)
    
    private val _htmlFiles = MutableStateFlow<List<String>>(emptyList())
    val htmlFiles: StateFlow<List<String>> = _htmlFiles.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    init {
        loadHtmlFiles()
    }
    
    /**
     * Charge la liste des fichiers HTML depuis le Raspberry Pi
     */
    fun loadHtmlFiles() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                val result = htmlTemplateService.listHtmlFiles()
                
                if (result.isSuccess) {
                    _htmlFiles.value = result.getOrNull() ?: emptyList()
                    android.util.Log.d("HTMLTemplateVM", "✓ ${_htmlFiles.value.size} templates chargés")
                } else {
                    android.util.Log.e("HTMLTemplateVM", "Erreur chargement templates")
                }
            } catch (e: Exception) {
                android.util.Log.e("HTMLTemplateVM", "Erreur: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Supprime un fichier HTML
     */
    fun deleteHtmlFile(fileName: String) {
        viewModelScope.launch {
            try {
                val result = htmlTemplateService.deleteHtmlFile(fileName)
                
                if (result.isSuccess) {
                    // Recharger la liste
                    loadHtmlFiles()
                    android.util.Log.d("HTMLTemplateVM", "✓ $fileName supprimé")
                }
            } catch (e: Exception) {
                android.util.Log.e("HTMLTemplateVM", "Erreur suppression: ${e.message}")
            }
        }
    }
}


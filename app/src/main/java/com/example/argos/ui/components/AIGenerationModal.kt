package com.example.argos.ui.components

import android.webkit.WebView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun AIGenerationModal(
    isVisible: Boolean,
    isGenerating: Boolean,
    generatedHtml: String?,
    generationLogs: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onValidate: (htmlContent: String, fileName: String) -> Unit,
    onUpload: () -> Unit,
    onRegenerateWithComments: (comments: String) -> Unit
) {
    var fileName by remember { mutableStateOf("generated_page.html") }
    var htmlContent by remember(generatedHtml) { mutableStateOf(generatedHtml ?: "") }
    
    if (!isVisible) return
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header avec titre et croix
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        text = "Génération IA",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fermer"
                        )
                    }
                }
                
                Divider()
                
                when {
                    isGenerating -> {
                        // État de génération en cours
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(64.dp)
                            )
                            
                            Text(
                                text = "Génération en cours...",
                                style = MaterialTheme.typography.titleMedium
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Logs d'exécution
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = "Logs d'exécution:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    if (generationLogs.isEmpty()) {
                                        Text(
                                            text = "• Connexion au Raspberry Pi...\n• Lancement du script Python...\n• Scraping du site web...\n• Appel à l'API Claude...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        generationLogs.forEach { log ->
                                            Text(
                                                text = "• $log",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    
                    generatedHtml != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Preview de la page générée
                            Text(
                                text = "Aperçu de la page",
                                style = MaterialTheme.typography.titleMedium
                            )
                            
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                AndroidView(
                                    factory = { context ->
                                        WebView(context).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            loadDataWithBaseURL(null, generatedHtml, "text/html", "UTF-8", null)
                                        }
                                    },
                                    update = { webView ->
                                        webView.loadDataWithBaseURL(null, generatedHtml, "text/html", "UTF-8", null)
                                    }
                                )
                            }
                            
                            // Champ pour éditer le HTML (non fonctionnel pour l'instant)
                            OutlinedTextField(
                                value = htmlContent,
                                onValueChange = { htmlContent = it },
                                label = { Text("Code HTML (lecture seule pour l'instant)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                maxLines = 5,
                                readOnly = true,
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                            
                            // Boutons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onDismiss() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Retour")
                                }
                                
                                OutlinedButton(
                                    onClick = { onUpload() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("📤 Upload Pi")
                                }
                                
                                Button(
                                    onClick = { onValidate(htmlContent, fileName) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Valider")
                                }
                            }
                        }
                    }
                    
                    else -> {
                        // État initial (ne devrait pas arriver)
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            Text("En attente...")
                        }
                    }
                }
            }
        }
    }
}



package com.example.argos.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvilTwinConfigModal(
    network: com.example.argos.data.WiFiNetwork?,
    onDismiss: () -> Unit,
    onCreate: (ssid: String, channel: Int, htmlFile: String?, ssoProviders: List<String>) -> Unit,
    onGenerateWithAI: (url: String, ssoProviders: List<String>) -> Unit
) {
    val context = LocalContext.current
    val templateViewModel = remember { com.example.argos.viewmodel.HTMLTemplateViewModel(context) }
    
    val availableHtmlFiles by templateViewModel.htmlFiles.collectAsState()
    val isLoadingTemplates by templateViewModel.isLoading.collectAsState()
    
    // Utiliser remember(network) pour réinitialiser à chaque changement de réseau
    var ssid by remember(network) { mutableStateOf(network?.ssid ?: "") }
    var channel by remember(network) { mutableStateOf(6) }
    var selectedHtmlFile by remember(network) { mutableStateOf<String?>(null) }
    var selectedSSOProviders by remember(network) { mutableStateOf<List<String>>(emptyList()) }
    var targetUrl by remember(network) { mutableStateOf("") }
    var showHtmlDropdown by remember { mutableStateOf(false) }
    var showSSODropdown by remember { mutableStateOf(false) }
    var fileToDelete by remember { mutableStateOf<String?>(null) }
    
    // Liste des SSO providers disponibles
    val availableSSOProviders = listOf("Google", "Facebook", "Microsoft", "Instagram", "Twitter", "LinkedIn", "Apple", "GitHub", "Amazon")
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Créer Evil Twin",
                    style = MaterialTheme.typography.headlineSmall
                )
                
                // Row 1: SSID + Canal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ssid,
                        onValueChange = { ssid = it },
                        label = { Text("SSID") },
                        modifier = Modifier.weight(1f)
                    )
                    
                    OutlinedTextField(
                        value = channel.toString(),
                        onValueChange = { channel = it.toIntOrNull() ?: 6 },
                        label = { Text("Canal") },
                        modifier = Modifier.weight(0.5f)
                    )
                }
                
                // Row 2: Dropdown HTML + Bouton Add
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    ExposedDropdownMenuBox(
                        expanded = showHtmlDropdown,
                        onExpandedChange = { showHtmlDropdown = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedHtmlFile ?: "Sélectionner un fichier HTML",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Portail captif") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showHtmlDropdown) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        
                        ExposedDropdownMenu(
                            expanded = showHtmlDropdown,
                            onDismissRequest = { showHtmlDropdown = false }
                        ) {
                            if (availableHtmlFiles.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Aucun fichier disponible") },
                                    onClick = { },
                                    enabled = false
                                )
                            } else {
                                availableHtmlFiles.forEach { file ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                            ) {
                                                Text(file, modifier = Modifier.weight(1f))
                                                
                                                IconButton(
                                                    onClick = {
                                                        fileToDelete = file
                                                        showHtmlDropdown = false
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Supprimer",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            selectedHtmlFile = file
                                            showHtmlDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    
                    IconButton(onClick = { /* TODO: Add new HTML file */ }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Ajouter fichier HTML"
                        )
                    }
                }
                
                // Row 3: Dropdown SSO multi-sélection
                ExposedDropdownMenuBox(
                    expanded = showSSODropdown,
                    onExpandedChange = { showSSODropdown = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = if (selectedSSOProviders.isEmpty()) "Sélectionner SSO" else selectedSSOProviders.joinToString(", "),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("SSO Providers") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showSSODropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    
                    ExposedDropdownMenu(
                        expanded = showSSODropdown,
                        onDismissRequest = { showSSODropdown = false }
                    ) {
                        availableSSOProviders.forEach { provider ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = selectedSSOProviders.contains(provider),
                                            onCheckedChange = null
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(provider)
                                    }
                                },
                                onClick = {
                                    selectedSSOProviders = if (selectedSSOProviders.contains(provider)) {
                                        selectedSSOProviders - provider
                                    } else {
                                        selectedSSOProviders + provider
                                    }
                                }
                            )
                        }
                    }
                }
                
                // Row 4: URL + Bouton Génération IA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = targetUrl,
                        onValueChange = { targetUrl = it },
                        label = { Text("URL à émuler") },
                        placeholder = { Text("https://example.com") },
                        modifier = Modifier.weight(1f)
                    )
                    
                    Button(
                        onClick = { onGenerateWithAI(targetUrl, selectedSSOProviders) },
                        enabled = targetUrl.isNotBlank(),
                        modifier = Modifier.align(androidx.compose.ui.Alignment.CenterVertically)
                    ) {
                        Text("Générer IA")
                    }
                }
                
                Divider()
                
                // Row 5: Boutons Retour + Créer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Retour")
                    }
                    
                    Button(
                        onClick = { onCreate(ssid, channel, selectedHtmlFile, selectedSSOProviders) },
                        modifier = Modifier.weight(1f),
                        enabled = ssid.isNotBlank()
                    ) {
                        Text("Créer")
                    }
                }
            }
        }
    }
    
    // Dialog de confirmation de suppression
    if (fileToDelete != null) {
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text("Supprimer le template") },
            text = { Text("Êtes-vous sûr de vouloir supprimer \"$fileToDelete\" ?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        templateViewModel.deleteHtmlFile(fileToDelete!!)
                        fileToDelete = null
                        selectedHtmlFile = null
                    }
                ) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}


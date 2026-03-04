package com.example.argos.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.argos.data.Script
import com.example.argos.data.SecurityType
import com.example.argos.ui.components.AddScriptModal
import com.example.argos.ui.theme.*
import com.example.argos.viewmodel.ScriptFileViewModel
import com.example.argos.manager.ScriptFileManager
import java.io.File

@Composable
fun ScriptsScreen() {
    val context = LocalContext.current
    val scriptFileManager = remember { ScriptFileManager(context) }
    val viewModel: ScriptFileViewModel = remember { ScriptFileViewModel(scriptFileManager) }
    var showAddScriptModal by remember { mutableStateOf(false) }
    var editingScript by remember { mutableStateOf<Script?>(null) }
    
    // Récupération des données depuis les fichiers
    val scripts by viewModel.scripts.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scripts",
                style = MaterialTheme.typography.headlineMedium,
                color = text_primary,
                fontWeight = FontWeight.Bold
            )
            
            // Bouton de debug (temporaire)
            TextButton(
                onClick = {
                    android.util.Log.d("ScriptsScreen", "Dossier scripts: ${File(context.filesDir, "scripts").absolutePath}")
                }
            ) {
                Text("Debug", fontSize = 12.sp)
            }
            
            Text(
                text = "${scripts.size} script${if (scripts.size > 1) "s" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = text_secondary
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Liste des scripts
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Carte d'ajout (toujours en premier)
            item {
                AddScriptCard(
                    onClick = { showAddScriptModal = true }
                )
            }
            
            // Scripts existants
            items(scripts) { script ->
                ScriptCard(
                    script = script,
                    onEditClick = { editingScript = script },
                    onDeleteClick = { 
                        viewModel.deleteScript(script)
                    },
                    onAutoToggle = { isEnabled ->
                        viewModel.updateAutoEnabled(script.id, isEnabled)
                    },
                    onRaspberryToggle = { isRaspberryOnly ->
                        viewModel.updateRaspberryOnly(script.id, isRaspberryOnly)
                    }
                )
            }
        }
    }
    
    // Modal d'ajout de script
    if (showAddScriptModal) {
         AddScriptModal(
            onDismiss = { showAddScriptModal = false },
            onScriptAdded = { name, filePath, protocols, autoEnabled, raspberryOnly ->
                // Créer le script à partir du fichier sélectionné
                viewModel.createScriptFromFile(name, filePath, protocols, autoEnabled, raspberryOnly)
            }
        )
    }
    
    // Modal d'édition de script
    if (editingScript != null) {
        AddScriptModal(
            script = editingScript,
            onDismiss = { editingScript = null },
            onScriptAdded = { name, file, protocols, autoEnabled, raspberryOnly ->
                val updatedScript = editingScript!!.copy(
                    name = name,
                    command = file,
                    targetTypes = protocols,
                    isAutoEnabled = autoEnabled,
                    isRaspberryOnly = raspberryOnly
                )
                viewModel.saveScript(updatedScript)
                editingScript = null
            }
        )
    }
    
    // Gestion des erreurs
    error?.let { errorMessage ->
        LaunchedEffect(errorMessage) {
            // Ici on pourrait afficher un SnackBar ou une alerte
            viewModel.clearError()
        }
    }
}

@Composable
private fun AddScriptCard(
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1A1A)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = androidx.compose.foundation.BorderStroke(
            2.dp, 
            accent_blue.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Ajouter un script",
                tint = accent_blue,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Ajouter un nouveau script",
                style = MaterialTheme.typography.titleMedium,
                color = accent_blue,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ScriptCard(
    script: Script,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAutoToggle: (Boolean) -> Unit,
    onRaspberryToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1A1A)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header avec nom et actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = script.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = text_primary,
                    fontWeight = FontWeight.Bold
                )
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Bouton Edit
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Modifier",
                            modifier = Modifier.size(16.dp),
                            tint = accent_blue
                        )
                    }
                    
                    // Bouton Delete
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Supprimer",
                            modifier = Modifier.size(16.dp),
                            tint = risk_critical
                        )
                    }
                }
            }
            
            // Description
            Text(
                text = script.description,
                style = MaterialTheme.typography.bodyMedium,
                color = text_secondary
            )
            
            // Protocoles compatibles (chips)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                script.targetTypes.forEach { securityType ->
                    SecurityTypeChip(securityType = securityType)
                }
            }
            
            // Options (toggles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Auto-exécution
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Switch(
                        checked = script.isAutoEnabled,
                        onCheckedChange = onAutoToggle,
                        modifier = Modifier.scale(0.7f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = accent_blue,
                            checkedTrackColor = accent_blue.copy(alpha = 0.3f),
                            uncheckedThumbColor = text_disabled,
                            uncheckedTrackColor = Color(0xFF424242)
                        )
                    )
                    Text(
                        text = "Auto-exécution",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (script.isAutoEnabled) text_primary else text_disabled
                    )
                }
                
                // Raspberry Pi uniquement
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Switch(
                        checked = script.isRaspberryOnly,
                        onCheckedChange = onRaspberryToggle,
                        modifier = Modifier.scale(0.7f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = risk_high,
                            checkedTrackColor = risk_high.copy(alpha = 0.3f),
                            uncheckedThumbColor = text_disabled,
                            uncheckedTrackColor = Color(0xFF424242)
                        )
                    )
                    Text(
                        text = "Raspberry Pi",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (script.isRaspberryOnly) text_primary else text_disabled
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityTypeChip(
    securityType: SecurityType
) {
    val riskColor = when (securityType) {
        SecurityType.OPEN, SecurityType.WEP -> risk_critical
        SecurityType.WPA_WPS -> risk_high
        SecurityType.WPA -> risk_medium
        SecurityType.WPA2 -> risk_low
        SecurityType.WPA3, SecurityType.ENTERPRISE -> risk_low
        SecurityType.UNKNOWN -> risk_medium
    }
    
    Surface(
        color = riskColor.copy(alpha = 0.2f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = securityType.displayName,
            color = riskColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

package com.example.argos.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.argos.data.Script
import com.example.argos.data.SecurityType
import com.example.argos.ui.theme.*
import java.io.File

/**
 * Extrait le nom du fichier à partir d'une URI
 */
private fun getFileName(context: Context, uri: Uri): String {
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    return cursor?.use {
        val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        it.moveToFirst()
        it.getString(nameIndex) ?: "unknown_file.py"
    } ?: "unknown_file.py"
}

@Composable
fun AddScriptModal(
    script: Script? = null,
    onDismiss: () -> Unit,
    onScriptAdded: (String, String, List<SecurityType>, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var scriptName by remember { mutableStateOf(script?.name ?: "") }
    var selectedFile by remember { mutableStateOf<String?>(script?.command) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedProtocols by remember { mutableStateOf<Set<SecurityType>>(script?.targetTypes?.toSet() ?: setOf()) }
    var isAutoEnabled by remember { mutableStateOf(script?.isAutoEnabled ?: false) }
    var isRaspberryOnly by remember { mutableStateOf(script?.isRaspberryOnly ?: false) }

    // Launcher pour sélectionner un fichier
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = getFileName(context, it)
            if (fileName.endsWith(".py", ignoreCase = true)) {
                // Stocker l'URI pour pouvoir lire le contenu plus tard
                selectedFile = uri.toString()
                selectedFileName = fileName
                android.util.Log.d("AddScriptModal", "Fichier sélectionné: $fileName, URI: $uri")
            }
        }
    }


    Dialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .clickable { keyboardController?.hide() },
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (script != null) "Modifier le Script" else "Nouveau Script",
                        style = MaterialTheme.typography.headlineSmall,
                        color = text_primary,
                        fontWeight = FontWeight.Bold
                    )
                    
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fermer",
                            modifier = Modifier.size(20.dp),
                            tint = text_secondary
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Contenu scrollable
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Sélection du fichier
                    FileSelectionSection(
                        selectedFile = selectedFileName,
                        onFileSelected = { fileName ->
                            selectedFile = null
                            selectedFileName = null
                            if (scriptName.isEmpty()) {
                                scriptName = fileName.removeSuffix(".py")
                            }
                        },
                        onFilePickerClick = { filePickerLauncher.launch("*/*") }
                    )
                    
                    // Nom du script
                    ScriptNameSection(
                        scriptName = scriptName,
                        onNameChange = { scriptName = it }
                    )
                    
                    // Protocoles compatibles
                    ProtocolSelectionSection(
                        selectedProtocols = selectedProtocols,
                        onProtocolsChange = { selectedProtocols = it }
                    )
                    
                    // Options
                    OptionsSection(
                        isAutoEnabled = isAutoEnabled,
                        isRaspberryOnly = isRaspberryOnly,
                        onAutoEnabledChange = { isAutoEnabled = it },
                        onRaspberryOnlyChange = { isRaspberryOnly = it }
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Boutons d'action
                ActionButtons(
                    onCancel = onDismiss,
                    onValidate = {
                        val fileUri = selectedFile
                        val protocols: List<SecurityType> = selectedProtocols.toList()
                        if (fileUri != null && scriptName.isNotEmpty() && protocols.isNotEmpty()) {
                            onScriptAdded(
                                scriptName,
                                fileUri,
                                protocols,
                                isAutoEnabled,
                                isRaspberryOnly
                            )
                            onDismiss()
                        }
                    },
                    canValidate = selectedFile != null && scriptName.isNotEmpty() && selectedProtocols.size > 0,
                    isEditing = script != null
                )
            }
        }
    }
}

@Composable
private fun FileSelectionSection(
    selectedFile: String?,
    onFileSelected: (String) -> Unit,
    onFilePickerClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Fichier Python",
            style = MaterialTheme.typography.titleMedium,
            color = text_primary,
            fontWeight = FontWeight.Medium
        )
        
        if (selectedFile == null) {
            // Bouton de sélection de fichier
            OutlinedButton(
                onClick = onFilePickerClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = accent_blue
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent_blue)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choisir un fichier .py")
            }
        } else {
            // Fichier sélectionné
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = accent_blue.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent_blue)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = accent_blue
                        )
                        Text(
                            text = selectedFile,
                            color = text_primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onFilePickerClick,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Changer",
                                modifier = Modifier.size(16.dp),
                                tint = accent_blue
                            )
                        }
                        IconButton(
                            onClick = { onFileSelected("") },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Supprimer",
                                modifier = Modifier.size(16.dp),
                                tint = text_secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptNameSection(
    scriptName: String,
    onNameChange: (String) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Nom du script",
            style = MaterialTheme.typography.titleMedium,
            color = text_primary,
            fontWeight = FontWeight.Medium
        )
        
        OutlinedTextField(
            value = scriptName,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "Entrez le nom du script",
                    color = text_disabled
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = text_primary,
                unfocusedTextColor = text_primary,
                focusedBorderColor = accent_blue,
                unfocusedBorderColor = text_disabled,
                focusedLabelColor = accent_blue,
                unfocusedLabelColor = text_secondary
            )
        )
    }
}

@Composable
private fun ProtocolSelectionSection(
    selectedProtocols: Set<SecurityType>,
    onProtocolsChange: (Set<SecurityType>) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Protocoles compatibles",
            style = MaterialTheme.typography.titleMedium,
            color = text_primary,
            fontWeight = FontWeight.Medium
        )
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SecurityType.values().toList()) { protocol ->
                ProtocolChip(
                    protocol = protocol,
                    isSelected = selectedProtocols.contains(protocol),
                    onClick = {
                        val newSelection = if (selectedProtocols.contains(protocol)) {
                            selectedProtocols - protocol
                        } else {
                            selectedProtocols + protocol
                        }
                        onProtocolsChange(newSelection)
                    }
                )
            }
        }
    }
}

@Composable
private fun ProtocolChip(
    protocol: SecurityType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val riskColor = when (protocol) {
        SecurityType.OPEN, SecurityType.WEP -> risk_critical
        SecurityType.WPA_WPS -> risk_high
        SecurityType.WPA -> risk_medium
        SecurityType.WPA2 -> risk_low
        SecurityType.WPA3, SecurityType.ENTERPRISE -> risk_low
        SecurityType.UNKNOWN -> risk_medium
    }
    
    Surface(
        onClick = onClick,
        color = if (isSelected) riskColor else Color(0xFF2A2A2A),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, 
            if (isSelected) riskColor else text_disabled
        )
    ) {
        Text(
            text = protocol.displayName,
            color = if (isSelected) Color.White else text_secondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun OptionsSection(
    isAutoEnabled: Boolean,
    isRaspberryOnly: Boolean,
    onAutoEnabledChange: (Boolean) -> Unit,
    onRaspberryOnlyChange: (Boolean) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Options",
            style = MaterialTheme.typography.titleMedium,
            color = text_primary,
            fontWeight = FontWeight.Medium
        )
        
        // Auto-exécution
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = accent_blue
                )
                Column {
                    Text(
                        text = "Auto-exécution",
                        style = MaterialTheme.typography.bodyMedium,
                        color = text_primary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Exécuter automatiquement sur les réseaux compatibles",
                        style = MaterialTheme.typography.bodySmall,
                        color = text_secondary,
                        fontSize = 11.sp
                    )
                }
            }
            
            Switch(
                checked = isAutoEnabled,
                onCheckedChange = onAutoEnabledChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = accent_blue,
                    checkedTrackColor = accent_blue.copy(alpha = 0.3f),
                    uncheckedThumbColor = text_disabled,
                    uncheckedTrackColor = Color(0xFF424242)
                )
            )
        }
        
        // Raspberry Pi uniquement
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = risk_high
                )
                Column {
                    Text(
                        text = "Raspberry Pi uniquement",
                        style = MaterialTheme.typography.bodyMedium,
                        color = text_primary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Nécessite un Raspberry Pi pour l'exécution",
                        style = MaterialTheme.typography.bodySmall,
                        color = text_secondary,
                        fontSize = 11.sp
                    )
                }
            }
            
            Switch(
                checked = isRaspberryOnly,
                onCheckedChange = onRaspberryOnlyChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = risk_high,
                    checkedTrackColor = risk_high.copy(alpha = 0.3f),
                    uncheckedThumbColor = text_disabled,
                    uncheckedTrackColor = Color(0xFF424242)
                )
            )
        }
    }
}

@Composable
private fun ActionButtons(
    onCancel: () -> Unit,
    onValidate: () -> Unit,
    canValidate: Boolean,
    isEditing: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bouton Annuler
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = text_secondary
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, text_disabled)
        ) {
            Text("Annuler")
        }
        
        // Bouton Valider
        Button(
            onClick = onValidate,
            enabled = canValidate,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (canValidate) accent_blue else text_disabled,
                contentColor = Color.White
            )
        ) {
            Text(if (isEditing) "Modifier" else "Valider")
        }
    }
}

package com.example.argos.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.argos.data.Script
import com.example.argos.data.SecurityType
import com.example.argos.ui.components.SignalStrengthIndicator
import androidx.compose.animation.core.*
import com.example.argos.ui.theme.*
import com.example.argos.viewmodel.LabViewModel
import com.example.argos.viewmodel.ScriptFileViewModel
import com.example.argos.manager.ScriptFileManager

@Composable
fun LabScreen(labViewModel: LabViewModel) {
    val context = LocalContext.current
    val scriptFileManager = remember { ScriptFileManager(context) }
    val scriptViewModel = remember { ScriptFileViewModel(scriptFileManager) }
    val evilTwinViewModel = remember { com.example.argos.viewmodel.EvilTwinViewModel(context) }
    
    val currentNetwork by labViewModel.currentNetwork.collectAsState()
    val isAnalyzing by labViewModel.isAnalyzing.collectAsState()
    var showTerminal by remember { mutableStateOf(false) }
    var selectedScript by remember { mutableStateOf<Script?>(null) }
    var showEvilTwinModal by remember { mutableStateOf(false) }
    
    // Récupérer tous les scripts et filtrer par type de sécurité
    val allScripts by scriptViewModel.scripts.collectAsStateWithLifecycle()
    val compatibleScripts = remember(currentNetwork, allScripts) {
        currentNetwork?.let { network ->
            allScripts.filter { script ->
                script.targetTypes.contains(network.securityType)
            }
        } ?: emptyList()
    }
    
    // États d'exécution des scripts
    val runningScripts by labViewModel.runningScripts.collectAsState()
    val scriptOutputs by labViewModel.scriptOutputs.collectAsState()

    val network = currentNetwork
    if (network == null) {
        // Écran vide quand aucun réseau
        EmptyLabScreen()
    } else {
        // Écran avec le réseau analysé
        NetworkAnalysisScreen(
            network = network,
            isAnalyzing = isAnalyzing,
            compatibleScripts = compatibleScripts,
            runningScripts = runningScripts,
            onClearLab = { labViewModel.clearLab() },
            onTerminalClick = { script -> 
                selectedScript = script
                showTerminal = true 
            },
            onPlayClick = { script ->
                android.util.Log.d("LabScreen", "Play button clicked for script: ${script.name}")
                
                if (labViewModel.isScriptRunning(script.id)) {
                    android.util.Log.d("LabScreen", "Arrêt du script")
                    labViewModel.stopScript(script)
                } else {
                    android.util.Log.d("LabScreen", "Démarrage du script")
                    // Ouvrir le terminal automatiquement
                    selectedScript = script
                    showTerminal = true
                    // Exécuter le script
                    labViewModel.executeScript(script)
                }
            }
        )
    }

    // Modal Terminal
    if (showTerminal && selectedScript != null) {
        TerminalModal(
            script = selectedScript!!,
            output = scriptOutputs[selectedScript!!.id] ?: "",
            onDismiss = { 
                showTerminal = false
                selectedScript = null
            }
        )
    }
    
    // Modal Evil Twin
    if (showEvilTwinModal && currentNetwork != null) {
        // TODO: Implémenter la modal de configuration Evil Twin
        // Pour l'instant, on crée directement l'Evil Twin
        LaunchedEffect(Unit) {
            evilTwinViewModel.createEvilTwin(
                ssid = currentNetwork!!.ssid,
                channel = 6,
                htmlTemplate = null,
                ssoProviders = emptyList<String>()
            )
            showEvilTwinModal = false
        }
    }
}

@Composable
private fun EmptyLabScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Aucun réseau en analyse",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Swipez un réseau vers la droite depuis l'écran principal",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NetworkAnalysisScreen(
    network: com.example.argos.data.WiFiNetwork,
    isAnalyzing: Boolean,
    compatibleScripts: List<Script>,
    runningScripts: Map<String, Boolean>,
    onClearLab: () -> Unit,
    onTerminalClick: (Script) -> Unit,
    onPlayClick: (Script) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Carte du réseau cible
            NetworkTargetCard(
                network = network,
                onClearLab = onClearLab
            )
        }


        item {
            // Section des scripts
            ScriptsSection(
                network = network,
                compatibleScripts = compatibleScripts,
                runningScripts = runningScripts,
                onTerminalClick = onTerminalClick,
                onPlayClick = onPlayClick
            )
        }
    }
}

@Composable
private fun NetworkTargetCard(
    network: com.example.argos.data.WiFiNetwork,
    onClearLab: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1A1A)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cartouche du protocole de sécurité (en haut à gauche)
                Surface(
                    color = network.riskColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = network.securityType.displayName,
                        color = network.riskColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        textAlign = TextAlign.Center
                    )
                }

                // Bouton pour vider le Lab
                IconButton(
                    onClick = onClearLab,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Vider le Lab",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = network.ssid.ifEmpty { "Réseau caché" },
                style = MaterialTheme.typography.titleMedium,
                color = text_primary,
                fontWeight = FontWeight.Medium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                        // Signal strength avec barres
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SignalStrengthIndicator(
                                signalStrength = network.signalStrength,
                                modifier = Modifier.size(24.dp, 16.dp)
                            )
                            Text(
                                text = "~${-network.signalStrength} dBm",
                                style = MaterialTheme.typography.bodySmall,
                                color = text_secondary
                            )
                            Text(
                                text = network.bssid,
                                style = MaterialTheme.typography.bodySmall,
                                color = text_secondary,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                // Canal
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = text_secondary
                    )
                    Text(
                        text = "Ch.${network.channel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = text_secondary
                    )
                }
            }
            
        }
    }
}


@Composable
private fun ScriptsSection(
    network: com.example.argos.data.WiFiNetwork,
    compatibleScripts: List<Script>,
    runningScripts: Map<String, Boolean>,
    onTerminalClick: (Script) -> Unit,
    onPlayClick: (Script) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Scripts compatibles (${compatibleScripts.size})",
            style = MaterialTheme.typography.titleMedium,
            color = text_primary,
            fontWeight = FontWeight.Bold
        )

        if (compatibleScripts.isEmpty()) {
            // Message quand aucun script compatible
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1A1A1A)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = text_secondary
                    )
                    Text(
                        text = "Aucun script compatible avec ${network.securityType.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = text_secondary
                    )
                }
            }
        } else {
            // Afficher les scripts compatibles
            compatibleScripts.forEach { script ->
                ScriptCard(
                    script = script,
                    isRunning = runningScripts[script.id] ?: false,
                    onTerminalClick = { onTerminalClick(script) },
                    onPlayClick = { onPlayClick(script) }
                )
            }
        }
    }
}

@Composable
private fun ScriptCard(
    script: Script,
    isRunning: Boolean,
    onTerminalClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    var isAutoEnabled by remember { mutableStateOf(script.isAutoEnabled) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1A1A)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Badge Raspberry Pi en haut à gauche si nécessaire
            if (script.isRaspberryOnly) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(16.dp)
                        .background(Color(0xFFC7063D), androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(id = com.example.argos.R.drawable.ic_raspberry_pi),
                        contentDescription = "Raspberry Pi requis",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            // Toggle Auto
            Switch(
                checked = isAutoEnabled,
                onCheckedChange = { isAutoEnabled = it },
                modifier = Modifier.scale(0.7f),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF4CAF50),
                    checkedTrackColor = Color(0xFF4CAF50).copy(alpha = 0.3f),
                    uncheckedThumbColor = Color(0xFF9E9E9E),
                    uncheckedTrackColor = Color(0xFF424242)
                )
            )
            
            // Nom du script
            Text(
                text = script.name,
                style = MaterialTheme.typography.bodyMedium,
                color = text_primary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            
            // Bouton Terminal
            IconButton(
                onClick = onTerminalClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Terminal",
                    modifier = Modifier.size(16.dp),
                    tint = accent_blue
                )
            }
            
            // Bouton Play avec animation
            PlayButton(
                isRunning = isRunning,
                onClick = onPlayClick
            )
        }
        }
    }
}

/**
 * Bouton Play avec effet glowing comme celui de l'écran réseaux
 */
@Composable
private fun PlayButton(
    isRunning: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "glow")

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center
    ) {
        // Effet de glow (liseret lumineux)
        if (isRunning) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        accent_blue.copy(alpha = glowAlpha),
                        RoundedCornerShape(6.dp)
                    )
            )
        }

        // Bouton principal
        Surface(
            onClick = onClick,
            modifier = Modifier.size(28.dp),
            color = if (isRunning) risk_critical else accent_blue,
            shape = RoundedCornerShape(4.dp),
            shadowElevation = if (isRunning) 8.dp else 4.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Close else Icons.Default.PlayArrow,
                    contentDescription = if (isRunning) "Arrêter" else "Exécuter",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Modal Terminal pour afficher les logs du script
 */
@Composable
private fun TerminalModal(
    script: Script,
    output: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier
                .fillMaxHeight(0.9f)
                .fillMaxWidth(0.95f),
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header du terminal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Terminal - ${script.name}",
                        color = text_primary,
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Monospace,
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
                
                // Terminal (occupe tout l'espace restant)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    color = Color(0xFF000000),
                    shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Zone d'affichage des logs (scrollable)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(16.dp)
                        ) {
                            item {
                                Text(
                                    text = output.ifEmpty { "> En attente d'exécution...\n" },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                        
                        // Note: Zone de commande désactivée pour l'instant
                        // L'output vient uniquement de l'exécution du script Python
                    }
                }
            }
        }
    }
}
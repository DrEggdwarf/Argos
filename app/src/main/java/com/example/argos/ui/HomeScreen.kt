package com.example.argos.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.argos.data.WiFiNetwork
import com.example.argos.ui.components.WiFiTable
import com.example.argos.ui.theme.*
import com.example.argos.viewmodel.LabViewModel
import com.example.argos.viewmodel.WiFiViewModel

@Composable
fun HomeScreen(labViewModel: LabViewModel, trackerViewModel: com.example.argos.viewmodel.TrackerViewModel) {
    val context = LocalContext.current
    val wifiViewModel: WiFiViewModel = viewModel { WiFiViewModel(context) }
    val piViewModel = remember { com.example.argos.viewmodel.RaspberryPiViewModel(context) }

    // États
    var selectedNetwork by remember { mutableStateOf<WiFiNetwork?>(null) }
    var showPairingModal by remember { mutableStateOf<WiFiNetwork?>(null) }
    var showConnectionModal by remember { mutableStateOf(false) }
    var showSSHTerminal by remember { mutableStateOf(false) }
    val sshViewModel = remember { com.example.argos.viewmodel.SSHViewModel(context) }

            // Collecter les données du ViewModel
            val wifiNetworks by wifiViewModel.wifiNetworks.collectAsState()
            val isScanningState by wifiViewModel.isScanning.collectAsState()
            val totalNetworks by wifiViewModel.totalNetworks.collectAsState()
            val currentLabNetwork by labViewModel.currentNetwork.collectAsState()
            val trackedNetwork by trackerViewModel.trackedNetwork.collectAsState()
            val piConfig by piViewModel.config.collectAsState()
            val piConnectionState by piViewModel.connectionState.collectAsState()

    // Demande de permissions
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
                if (allGranted) {
                    wifiViewModel.startScan()
                }
    }

    LaunchedEffect(Unit) {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_WIFI_STATE,
            Manifest.permission.CHANGE_WIFI_STATE
        )

        val allPermissionsGranted = permissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }

        if (allPermissionsGranted) {
            wifiViewModel.startScan()
        } else {
            permissionLauncher.launch(permissions)
        }
    }

    // Afficher tous les réseaux (le tri se fait dans le tableau)
    val filteredNetworks = wifiNetworks

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header fin avec contrôles
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ARGOS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent_blue,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Bouton Raspberry Pi
                    RaspberryPiButton(
                        connectionState = piConnectionState,
                        onClick = { showConnectionModal = true }
                    )

                    // Bouton scan avec effet glowing
                    ScanButton(
                        isScanning = isScanningState,
                        onClick = {
                            if (isScanningState) {
                                wifiViewModel.stopScan()
                            } else {
                                wifiViewModel.startScan()
                            }
                        }
                    )
                }
            }
        }

        // Tableau des réseaux
                if (filteredNetworks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Aucun réseau détecté",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Assurez-vous que :",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "• Le WiFi est activé",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• La localisation est activée (requis)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• Les permissions sont accordées",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            // Bouton Refresh
                            Button(
                                onClick = {
                                    wifiViewModel.clearCache()
                                    wifiViewModel.startScan()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent_blue
                                ),
                                modifier = Modifier.padding(horizontal = 32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Actualiser",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Actualiser le scan",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                } else {
                    WiFiTable(
                        networks = filteredNetworks,
                        onNetworkClick = { selectedNetwork = it },
                        onTrackerClick = { network ->
                            trackerViewModel.startTracking(network)
                            android.widget.Toast.makeText(
                                context,
                                "📍 Tracking démarré pour ${network.ssid}",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                        onLabClick = { network ->
                            labViewModel.addNetworkToLab(network)
                        },
                        networksInLab = listOfNotNull(currentLabNetwork),
                        networkInTracker = trackedNetwork?.network,
                        pairingNetworkBssid = piConfig?.networkBssid,
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
        }
    }

    // Modal de détails du réseau
    selectedNetwork?.let { network ->
        NetworkDetailModal(
            network = network,
            isPairingNetwork = piViewModel.isPairingNetwork(network.bssid),
            onSetPairing = {
                showPairingModal = network
                selectedNetwork = null
            },
            onDismiss = { selectedNetwork = null }
        )
    }
    
    // Modal d'appairage Raspberry Pi
    showPairingModal?.let { network ->
        com.example.argos.ui.components.SetPairingNetworkModal(
            network = network,
            onDismiss = { showPairingModal = null },
            onConfirm = { password ->
                piViewModel.setPairingNetwork(network, password)
            }
        )
    }
    
    // Modal de connexion Raspberry Pi
    if (showConnectionModal && piConfig != null) {
        com.example.argos.ui.components.RaspberryPiConnectionModal(
            config = piConfig!!,
            connectionState = piConnectionState,
            onDismiss = { showConnectionModal = false },
            onConnect = { piViewModel.connect() },
            onOpenSSH = {
                // Ouvrir le terminal SSH
                showConnectionModal = false
                showSSHTerminal = true
                sshViewModel.connect(piConfig!!.sshHost, piConfig!!.sshUsername, piConfig!!.sshPassword)
            }
        )
    }
    
    // Terminal SSH
    if (showSSHTerminal && piConfig != null) {
        val output by sshViewModel.output.collectAsState()
        
        com.example.argos.ui.components.SSHTerminalModal(
            sshHost = piConfig!!.sshHost,
            output = output,
            onDismiss = {
                showSSHTerminal = false
                sshViewModel.disconnect()
            },
            onCommandSend = { cmd ->
                sshViewModel.sendCommand(cmd)
            }
        )
    }
}

@Composable
private fun NetworkDetailModal(
    network: WiFiNetwork,
    isPairingNetwork: Boolean,
    onSetPairing: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = network.ssid.ifEmpty { "Réseau caché" },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailRow("BSSID", network.bssid)
                DetailRow("Protocole", network.securityType.displayName)
                DetailRow("Niveau de risque", network.riskLevel.displayName)
                DetailRow("Puissance", "${network.signalStrength} dBm")
                DetailRow("Canal", "Ch.${network.channel}")
                DetailRow("Fréquence", "${network.frequency} MHz")
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                // Toggle appairage Raspberry Pi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.argos.R.drawable.ic_raspberry_pi),
                            contentDescription = "Raspberry Pi",
                            tint = Color(0xFFC7063D),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isPairingNetwork) "Appairage configuré" else "Définir comme appairage Pi",
                            fontSize = 13.sp
                        )
                    }
                    
                    Switch(
                        checked = isPairingNetwork,
                        onCheckedChange = { onSetPairing() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFC7063D),
                            checkedTrackColor = Color(0xFFC7063D).copy(alpha = 0.5f)
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Bouton de connexion Raspberry Pi
 */
@Composable
private fun RaspberryPiButton(
    connectionState: com.example.argos.data.RaspberryPiConnectionState,
    onClick: () -> Unit
) {
    val isConnected = connectionState == com.example.argos.data.RaspberryPiConnectionState.CONNECTED
    val isEnabled = connectionState != com.example.argos.data.RaspberryPiConnectionState.NOT_CONFIGURED
    
    IconButton(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier.size(40.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            // Effet de pulsation si connecté
            if (isConnected) {
                val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                val alpha by infiniteTransition.animateFloat(
                    initialValue = 0.3f,
                    targetValue = 0.8f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1500),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulse"
                )
                
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            Color(0xFFC7063D).copy(alpha = alpha),
                            CircleShape
                        )
                )
            }
            
            // Cercle principal
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        when {
                            !isEnabled -> Color(0xFFBDBDBD)
                            isConnected -> Color(0xFFC7063D)
                            else -> Color(0xFF9E9E9E)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(id = com.example.argos.R.drawable.ic_raspberry_pi),
                    contentDescription = "Raspberry Pi",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Bouton de scan avec effet glowing
 */
@Composable
private fun ScanButton(
    isScanning: Boolean,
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
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        // Effet de glow (liseret lumineux)
        if (isScanning) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        accent_blue.copy(alpha = glowAlpha),
                        RoundedCornerShape(8.dp)
                    )
            )
        }
        
        // Bouton principal
        Surface(
            onClick = onClick,
            modifier = Modifier.size(36.dp),
            color = if (isScanning) risk_critical else accent_blue,
            shape = RoundedCornerShape(6.dp),
            shadowElevation = if (isScanning) 8.dp else 4.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isScanning) Icons.Default.Close else Icons.Default.PlayArrow,
                    contentDescription = if (isScanning) "Arrêter" else "Scanner",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

package com.example.argos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.argos.data.RaspberryPiConnectionState
import com.example.argos.data.WiFiNetwork
import com.example.argos.ui.theme.*

/**
 * Modal pour définir un réseau comme réseau d'appairage Raspberry Pi
 */
@Composable
fun SetPairingNetworkModal(
    network: WiFiNetwork,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var wifiPassword by remember { mutableStateOf("") }
    var savePassword by remember { mutableStateOf(true) }
    
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight(),
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Appairage Raspberry Pi",
                        style = MaterialTheme.typography.titleLarge,
                        color = text_primary,
                        fontWeight = FontWeight.Bold
                    )
                    
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Fermer",
                            tint = text_secondary
                        )
                    }
                }
                
                // Logo Raspberry Pi
                Icon(
                    painter = androidx.compose.ui.res.painterResource(id = com.example.argos.R.drawable.ic_raspberry_pi),
                    contentDescription = "Raspberry Pi",
                    tint = Color(0xFFC7063D),
                    modifier = Modifier
                        .size(64.dp)
                        .align(Alignment.CenterHorizontally)
                )
                
                // Info réseau
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Réseau sélectionné",
                        color = text_secondary,
                        fontSize = 12.sp
                    )
                    Surface(
                        color = Color(0xFFC7063D).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = network.ssid,
                                color = text_primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = network.bssid,
                                color = text_secondary,
                                fontSize = 11.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }
                }
                
                // Mot de passe WiFi
                OutlinedTextField(
                    value = wifiPassword,
                    onValueChange = { wifiPassword = it },
                    label = { Text("Mot de passe WiFi") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFC7063D),
                        unfocusedBorderColor = text_disabled,
                        focusedTextColor = text_primary,
                        unfocusedTextColor = text_primary
                    )
                )
                
                // Checkbox sauvegarder
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = savePassword,
                        onCheckedChange = { savePassword = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color(0xFFC7063D)
                        )
                    )
                    Text(
                        text = "Sauvegarder le mot de passe",
                        color = text_secondary,
                        fontSize = 13.sp
                    )
                }
                
                // Info
                Surface(
                    color = Color(0xFFC7063D).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "ℹ️ Ce réseau sera utilisé pour se connecter à votre Raspberry Pi. Un seul réseau d'appairage à la fois.",
                        color = text_secondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                
                // Boutons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Annuler")
                    }
                    
                    Button(
                        onClick = {
                            onConfirm(if (savePassword && wifiPassword.isNotEmpty()) wifiPassword else null)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC7063D)
                        )
                    ) {
                        Text("Confirmer")
                    }
                }
            }
        }
    }
}

/**
 * Modal de connexion au Raspberry Pi
 */
@Composable
fun RaspberryPiConnectionModal(
    config: com.example.argos.data.RaspberryPiConfig,
    connectionState: RaspberryPiConnectionState,
    onDismiss: () -> Unit,
    onConnect: () -> Unit,
    onOpenSSH: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight(),
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Raspberry Pi",
                        style = MaterialTheme.typography.titleLarge,
                        color = text_primary,
                        fontWeight = FontWeight.Bold
                    )
                    
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Fermer",
                            tint = text_secondary
                        )
                    }
                }
                
                // Logo + État
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(id = com.example.argos.R.drawable.ic_raspberry_pi),
                        contentDescription = "Raspberry Pi",
                        tint = when (connectionState) {
                            RaspberryPiConnectionState.CONNECTED -> Color(0xFF4CAF50)
                            RaspberryPiConnectionState.ERROR -> Color(0xFFF44336)
                            else -> Color(0xFFC7063D)
                        },
                        modifier = Modifier.size(64.dp)
                    )
                    
                    Text(
                        text = when (connectionState) {
                            RaspberryPiConnectionState.CONFIGURED -> "Non connecté"
                            RaspberryPiConnectionState.CONNECTING -> "Connexion en cours..."
                            RaspberryPiConnectionState.CONNECTED -> "✓ Connecté"
                            RaspberryPiConnectionState.ERROR -> "Erreur de connexion"
                            else -> ""
                        },
                        color = when (connectionState) {
                            RaspberryPiConnectionState.CONNECTED -> Color(0xFF4CAF50)
                            RaspberryPiConnectionState.ERROR -> risk_critical
                            else -> text_secondary
                        },
                        fontWeight = FontWeight.Medium
                    )
                }
                
                // Info réseau
                Surface(
                    color = Color(0xFFC7063D).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SSID:", color = text_secondary, fontSize = 12.sp)
                            Text(config.networkSsid, color = text_primary, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("IP SSH:", color = text_secondary, fontSize = 12.sp)
                            Text(config.sshHost, color = text_primary, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
                
                // Bouton d'action
                Button(
                    onClick = {
                        when (connectionState) {
                            RaspberryPiConnectionState.CONFIGURED, RaspberryPiConnectionState.ERROR -> onConnect()
                            RaspberryPiConnectionState.CONNECTED -> onOpenSSH()
                            else -> {}
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = connectionState != RaspberryPiConnectionState.CONNECTING,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (connectionState == RaspberryPiConnectionState.CONNECTED) {
                            Color(0xFF4CAF50)
                        } else {
                            Color(0xFFC7063D)
                        }
                    )
                ) {
                    Text(
                        when (connectionState) {
                            RaspberryPiConnectionState.CONFIGURED, RaspberryPiConnectionState.ERROR -> "Se connecter"
                            RaspberryPiConnectionState.CONNECTING -> "Connexion..."
                            RaspberryPiConnectionState.CONNECTED -> "Ouvrir terminal"
                            else -> "Connexion"
                        }
                    )
                }
            }
        }
    }
}

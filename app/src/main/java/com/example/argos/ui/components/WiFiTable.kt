package com.example.argos.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.argos.data.WiFiNetwork
import com.example.argos.ui.theme.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Tableau des réseaux WiFi avec en-têtes cliquables pour le tri
 */
@Composable
fun WiFiTable(
    networks: List<WiFiNetwork>,
    onNetworkClick: (WiFiNetwork) -> Unit,
    onTrackerClick: (WiFiNetwork) -> Unit,
    onLabClick: (WiFiNetwork) -> Unit,
    networksInLab: List<WiFiNetwork> = emptyList(),
    networkInTracker: WiFiNetwork? = null,
    pairingNetworkBssid: String? = null,
    modifier: Modifier = Modifier
) {
    var sortColumn by remember { mutableStateOf("Puissance") }
    var sortAscending by remember { mutableStateOf(false) }

    val sortedNetworks = remember(networks, sortColumn, sortAscending) {
        val sorted = when (sortColumn) {
            "Signal" -> networks.sortedBy { it.signalStrength }
            "Nom" -> networks.sortedBy { it.ssid }
            "Puissance" -> networks.sortedBy { it.signalStrength }
            "Protocole" -> networks.sortedBy { it.securityType.displayName }
            else -> networks
        }
        if (sortAscending) sorted else sorted.reversed()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // En-têtes du tableau
        TableHeader(
            sortColumn = sortColumn,
            sortAscending = sortAscending,
            onSort = { column ->
                if (sortColumn == column) {
                    sortAscending = !sortAscending
                } else {
                    sortColumn = column
                    sortAscending = false
                }
            }
        )

        // Liste des réseaux
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
                    items(sortedNetworks) { network ->
                        SwipeableNetworkCard(
                            network = network,
                            isInLab = networksInLab.any { it.bssid == network.bssid },
                            isInTracker = networkInTracker?.bssid == network.bssid,
                            isPairingNetwork = pairingNetworkBssid == network.bssid,
                            onClick = { onNetworkClick(network) },
                            onTrackerClick = { onTrackerClick(network) },
                            onLabClick = { onLabClick(network) }
                        )
                    }
        }
    }
}

/**
 * En-tête du tableau avec colonnes cliquables
 */
@Composable
private fun TableHeader(
    sortColumn: String,
    sortAscending: Boolean,
    onSort: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF2A2A2A),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Signal
            HeaderCell(
                text = "Signal",
                isSelected = sortColumn == "Signal" || sortColumn == "Puissance",
                sortAscending = sortAscending,
                onClick = { onSort("Signal") },
                modifier = Modifier.weight(1f)
            )

            // Nom
            HeaderCell(
                text = "Nom",
                isSelected = sortColumn == "Nom",
                sortAscending = sortAscending,
                onClick = { onSort("Nom") },
                modifier = Modifier.weight(2f)
            )

            // Puissance
            HeaderCell(
                text = "dBm",
                isSelected = sortColumn == "Puissance",
                sortAscending = sortAscending,
                onClick = { onSort("Puissance") },
                modifier = Modifier.weight(1.2f)
            )

            // Protocole
            HeaderCell(
                text = "Protocole",
                isSelected = sortColumn == "Protocole",
                sortAscending = sortAscending,
                onClick = { onSort("Protocole") },
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}

/**
 * Cellule d'en-tête cliquable
 */
@Composable
private fun HeaderCell(
    text: String,
    isSelected: Boolean,
    sortAscending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) accent_blue else text_secondary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )

        if (isSelected) {
            Icon(
                imageVector = if (sortAscending) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = accent_blue,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Carte de réseau WiFi avec swipe horizontal
 */
@Composable
private fun SwipeableNetworkCard(
    network: WiFiNetwork,
    isInLab: Boolean = false,
    isInTracker: Boolean = false,
    isPairingNetwork: Boolean = false,
    onClick: () -> Unit,
    onTrackerClick: () -> Unit,
    onLabClick: () -> Unit
) {
    var offsetX by remember { mutableStateOf(0f) }
    val threshold = 60f // Seuil de déclenchement réduit pour une meilleure réactivité
    val maxSwipe = 120f // Distance maximale de swipe
    val hapticFeedback = LocalHapticFeedback.current

    val animatedOffset by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = tween(250), // Animation légèrement plus rapide
        label = "swipe"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        // Fond coloré pour le swipe
        Row(modifier = Modifier.fillMaxWidth()) {
            // Zone Lab (gauche - swipe left)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .background(Color(0xFF2196F3), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Lab",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Zone Tracker (droite - swipe right)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .background(Color(0xFF00BCD4), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tracker",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Contenu de la carte (swipeable)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset(x = animatedOffset.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                offsetX > threshold -> {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLabClick()
                                    offsetX = 0f
                                }
                                offsetX < -threshold -> {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTrackerClick()
                                    offsetX = 0f
                                }
                                else -> offsetX = 0f
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            // Limiter le swipe à maxSwipe dans les deux directions
                            offsetX = (offsetX + dragAmount).coerceIn(-maxSwipe, maxSwipe)
                        }
                    )
                }
                .clickable { onClick() }
                .then(
                    if (isPairingNetwork) {
                        Modifier.background(Color(0xFFC7063D).copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    } else {
                        Modifier
                    }
                ),
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 2.dp,
            border = if (isPairingNetwork) {
                BorderStroke(2.dp, Color(0xFFC7063D))
            } else null
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Badges en haut à gauche
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isInLab) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(accent_blue, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "Lab",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                    
                    if (isInTracker) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(Color(0xFFFF9800), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Tracker",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                    
                    if (isPairingNetwork) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(Color(0xFFC7063D), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = androidx.compose.ui.res.painterResource(id = com.example.argos.R.drawable.ic_raspberry_pi),
                                contentDescription = "Raspberry Pi",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
                
                // Contenu principal de la carte
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                // Signal
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    SignalStrengthIndicator(
                        signalStrength = network.signalStrength,
                        modifier = Modifier.size(28.dp, 20.dp)
                    )
                }

                // Nom
                Column(
                    modifier = Modifier.weight(2f)
                ) {
                    Text(
                        text = network.ssid.ifEmpty { "Réseau caché" },
                        color = text_primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = network.bssid,
                        color = text_secondary,
                        fontSize = 10.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Puissance
                Text(
                    text = "~${-network.signalStrength}",
                    color = text_secondary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1.2f),
                    textAlign = TextAlign.Center
                )

                // Protocole
                Surface(
                    modifier = Modifier.weight(1.3f),
                    color = network.riskColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = network.securityType.displayName,
                        color = network.riskColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
            }
    }
}

/**
 * Indicateur de force du signal WiFi
 */
@Composable
fun SignalStrengthIndicator(
    signalStrength: Int,
    modifier: Modifier = Modifier
) {
    val (activeBars, color) = when {
        signalStrength > -30 -> 5 to Color(0xFF4CAF50)
        signalStrength > -50 -> 4 to Color(0xFF8BC34A)
        signalStrength > -60 -> 3 to Color(0xFFFFC107)
        signalStrength > -70 -> 2 to Color(0xFFFF9800)
        signalStrength > -80 -> 1 to Color(0xFFF44336)
        else -> 0 to Color(0xFF9E9E9E)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        repeat(5) { index ->
            val height = (6 + index * 2).dp
            val isActive = index < activeBars

            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(height)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (isActive) color else Color(0xFF424242))
            )
        }
    }
}

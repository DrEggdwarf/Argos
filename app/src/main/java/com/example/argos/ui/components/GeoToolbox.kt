package com.example.argos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Boîte à outils de géolocalisation moderne avec menu déroulant
 */
@Composable
fun GeoToolbox(
    onLocationClick: () -> Unit,
    onZoomInClick: () -> Unit,
    onZoomOutClick: () -> Unit,
    onRadarClick: () -> Unit,
    isRadarActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Container unifié pour tous les boutons (sans l'engrenage)
        AnimatedVisibility(
            visible = isExpanded,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(400, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(300)),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(200))
        ) {
            // Fond moderne avec gradient et ombre
            Surface(
                modifier = Modifier.clip(RoundedCornerShape(28.dp)),
                color = Color(0xE6000000), // Fond noir plus opaque
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 12.dp
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    // Bouton Géolocalisation (recentrer)
                    ModernToolButton(
                        icon = Icons.Default.LocationOn,
                        contentDescription = "Recentrer",
                        onClick = onLocationClick,
                        backgroundColor = Color(0xFF1976D2),
                        isFirst = true
                    )

                    // Bouton Zoom Out (-)
                    ModernToolButtonWithText(
                        text = "−",
                        contentDescription = "Dézoomer",
                        onClick = onZoomOutClick,
                        backgroundColor = Color(0xFF424242)
                    )

                    // Bouton Zoom In (+)
                    ModernToolButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Zoomer",
                        onClick = onZoomInClick,
                        backgroundColor = Color(0xFF388E3C)
                    )

                    // Bouton Radar (mode attaque)
                    ModernToolButton(
                        icon = Icons.Default.Star,
                        contentDescription = "Mode Attaque",
                        onClick = onRadarClick,
                        backgroundColor = if (isRadarActive) Color(0xFFD32F2F) else Color(0xFF7B1FA2),
                        isActive = isRadarActive,
                        isLast = true
                    )
                }
            }
        }

        // Bouton principal (roue crantée) - toujours visible pour toggle
        FloatingActionButton(
            onClick = {
                isExpanded = !isExpanded
            },
            modifier = Modifier.size(56.dp),
            containerColor = Color(0xFF1E1E1E),
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 8.dp,
                pressedElevation = 12.dp
            )
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Outils",
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun ModernToolButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    contentColor: Color = Color.White,
    isActive: Boolean = false,
    isFirst: Boolean = false,
    isLast: Boolean = false
) {
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(24.dp)
        isFirst -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp)
        isLast -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(4.dp)
    }
    
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        color = backgroundColor,
        shape = shape,
        shadowElevation = if (isActive) 8.dp else 4.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ModernToolButtonWithText(
    text: String,
    contentDescription: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    contentColor: Color = Color.White,
    isActive: Boolean = false,
    isFirst: Boolean = false,
    isLast: Boolean = false
) {
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(24.dp)
        isFirst -> RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp)
        isLast -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(4.dp)
    }
    
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        color = backgroundColor,
        shape = shape,
        shadowElevation = if (isActive) 8.dp else 4.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = contentColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

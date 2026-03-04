package com.example.argos.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.argos.ui.theme.*
import com.example.argos.viewmodel.TrackerViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TrackerScreen(trackerViewModel: TrackerViewModel) {
    val trackedNetwork by trackerViewModel.trackedNetwork.collectAsState()
    val direction by trackerViewModel.relativeDirection.collectAsState()
    val userLocation by trackerViewModel.userLocation.collectAsState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        if (trackedNetwork == null) {
            // Écran vide quand aucun réseau tracké
            EmptyTrackerScreen()
        } else {
            // Écran avec le réseau tracké
            TrackerActiveScreen(
                trackedNetwork = trackedNetwork!!,
                direction = direction,
                userLocation = userLocation,
                onStopTracking = { trackerViewModel.stopTracking() }
            )
        }
    }
}

@Composable
private fun EmptyTrackerScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "📍",
                fontSize = 64.sp
            )
            Text(
                text = "Aucun réseau en tracking",
                style = MaterialTheme.typography.headlineSmall,
                color = text_primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Swipez un réseau vers la gauche\ndepuis l'écran Réseaux",
                style = MaterialTheme.typography.bodyMedium,
                color = text_secondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun TrackerActiveScreen(
    trackedNetwork: com.example.argos.data.TrackedNetwork,
    direction: Float,
    userLocation: android.location.Location?,
    onStopTracking: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header compact avec infos du réseau
        TrackedNetworkHeader(
            network = trackedNetwork.network,
            pointsCount = trackedNetwork.trackingPoints.size,
            onStopTracking = onStopTracking
        )
        
        // Map Google avec indicateurs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Google Map
            val defaultLocation = LatLng(48.8566, 2.3522) // Paris par défaut
            val currentLocation = userLocation?.let {
                LatLng(it.latitude, it.longitude)
            } ?: defaultLocation
            
            // Suivre automatiquement la position de l'utilisateur
            val cameraPositionState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(currentLocation, 18f)
            }
            
            LaunchedEffect(currentLocation) {
                cameraPositionState.position = CameraPosition.fromLatLngZoom(currentLocation, 18f)
            }
            
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = false,
                    mapType = MapType.NORMAL
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,
                    zoomControlsEnabled = false,
                    compassEnabled = false,
                    rotationGesturesEnabled = false
                )
            ) {
                // LIGNE DE VISÉE entre vous et le router (si triangulé)
                if (trackedNetwork.canTriangulate()) {
                    trackedNetwork.estimatedPosition?.let { position ->
                        val routerLocation = LatLng(position.latitude, position.longitude)
                        
                        // Ligne de visée
                        Polyline(
                            points = listOf(currentLocation, routerLocation),
                            color = Color(0xFF00FF00).copy(alpha = 0.5f),
                            width = 2f
                        )
                    }
                }
                
                // VOUS - Cercles concentriques bleus
                Circle(
                    center = currentLocation,
                    radius = 15.0,
                    fillColor = Color.Transparent,
                    strokeColor = accent_blue,
                    strokeWidth = 2f
                )
                
                Circle(
                    center = currentLocation,
                    radius = 8.0,
                    fillColor = Color.Transparent,
                    strokeColor = accent_blue.copy(alpha = 0.6f),
                    strokeWidth = 1f
                )
                
                Circle(
                    center = currentLocation,
                    radius = 3.0,
                    fillColor = accent_blue,
                    strokeColor = Color.White,
                    strokeWidth = 2f
                )
                
                // ROUTER - Cercle rouge classique (seulement si triangulé)
                if (trackedNetwork.canTriangulate()) {
                    trackedNetwork.estimatedPosition?.let { position ->
                        val routerLocation = LatLng(position.latitude, position.longitude)
                        
                        // Cercle de précision (zone d'incertitude)
                        Circle(
                            center = routerLocation,
                            radius = position.accuracy.coerceAtLeast(10.0),
                            fillColor = Color(0xFFF44336).copy(alpha = 0.15f),
                            strokeColor = Color(0xFFF44336).copy(alpha = 0.4f),
                            strokeWidth = 2f
                        )
                        
                        // Point rouge du router
                        Circle(
                            center = routerLocation,
                            radius = 5.0,
                            fillColor = Color(0xFFF44336),
                            strokeColor = Color.White,
                            strokeWidth = 2f
                        )
                    }
                }
            }
            
            // Flèche directionnelle en haut
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
            ) {
                DirectionalArrow(
                    direction = direction,
                    hasEstimation = trackedNetwork.canTriangulate()
                )
            }
            
            // Bouton recentrer en haut à droite
            IconButton(
                onClick = {
                    // Recentrer la caméra sur l'utilisateur
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color(0xFF1A1A1A).copy(alpha = 0.9f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Add, // TODO: Utiliser icône GPS
                    contentDescription = "Recentrer",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            // Texte informatif en bas
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            ) {
                if (trackedNetwork.canTriangulate()) {
                    trackedNetwork.estimatedPosition?.let { position ->
                        Surface(
                            color = Color(0xFF1A1A1A).copy(alpha = 0.9f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Router estimé à ~${position.accuracy.toInt()}m",
                                color = text_primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xFF1A1A1A).copy(alpha = 0.9f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Déplacez-vous pour collecter des points (${trackedNetwork.trackingPoints.size}/3)",
                            color = Color(0xFFFF9800),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackedNetworkHeader(
    network: com.example.argos.data.WiFiNetwork,
    pointsCount: Int,
    onStopTracking: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = network.ssid.ifEmpty { "Réseau caché" },
                    style = MaterialTheme.typography.titleMedium,
                    color = text_primary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$pointsCount pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (pointsCount >= 3) Color(0xFF4CAF50) else Color(0xFFFF9800),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "•",
                        color = text_disabled,
                        fontSize = 8.sp
                    )
                    Text(
                        text = network.bssid,
                        style = MaterialTheme.typography.bodySmall,
                        color = text_secondary,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
            
            IconButton(
                onClick = onStopTracking,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Arrêter",
                    tint = risk_critical,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DirectionalArrow(
    direction: Float,
    hasEstimation: Boolean
) {
    Canvas(
        modifier = Modifier.size(50.dp, 70.dp)
    ) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        
        // Flèche pointant vers la direction du réseau
        // Note: 0° = Nord (haut), 90° = Est (droite), etc.
        rotate(degrees = -direction, pivot = Offset(centerX, centerY)) {
            val arrowPath = Path().apply {
                val arrowLength = 32f
                val arrowWidth = 22f
                
                // Forme de la flèche
                moveTo(centerX, centerY - arrowLength) // Pointe
                lineTo(centerX - arrowWidth, centerY + 5f)
                lineTo(centerX - arrowWidth * 0.4f, centerY + 5f)
                lineTo(centerX - arrowWidth * 0.4f, centerY + arrowLength)
                lineTo(centerX + arrowWidth * 0.4f, centerY + arrowLength)
                lineTo(centerX + arrowWidth * 0.4f, centerY + 5f)
                lineTo(centerX + arrowWidth, centerY + 5f)
                close()
            }
            
            // Ombre portée
            drawPath(
                path = arrowPath,
                color = Color.Black.copy(alpha = 0.4f)
            )
            
            // Flèche noire
            drawPath(
                path = arrowPath,
                color = Color(0xFF212121)
            )
            
            // Fine bordure blanche pour le contraste
            drawPath(
                path = arrowPath,
                color = Color.White,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

package com.example.argos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.argos.viewmodel.CaptureViewModel
import kotlinx.coroutines.launch

/**
 * Écran Evil Twin - Attaques Evil Twin WiFi
 */
@Composable
fun EvilTwinScreen(
    labViewModel: com.example.argos.viewmodel.LabViewModel,
    evilTwinViewModel: com.example.argos.viewmodel.EvilTwinViewModel,
    captureViewModel: CaptureViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val aiGenerationViewModel = remember { com.example.argos.viewmodel.AIGenerationViewModel(context) }
    val currentNetwork by labViewModel.currentNetwork.collectAsState()
    val evilTwinSession by evilTwinViewModel.currentSession.collectAsState()
    val credentials by captureViewModel.credentials.collectAsState()
    val stats by captureViewModel.stats.collectAsState()
    val isLoading by captureViewModel.isLoading.collectAsState()
    val isConnected by captureViewModel.isConnected.collectAsState()
    val error by captureViewModel.error.collectAsState()
    
    // États AI Generation
    val isGenerating by aiGenerationViewModel.isGenerating.collectAsState()
    val generatedHtml by aiGenerationViewModel.generatedHtml.collectAsState()
    val generationError by aiGenerationViewModel.generationError.collectAsState()
    val generatedFilePath by aiGenerationViewModel.generatedFilePath.collectAsState()
    
    var selectedTab by remember { mutableStateOf(0) }
    var selectedCredential by remember { mutableStateOf<com.example.argos.api.Credential?>(null) }
    var showCreateModal by remember { mutableStateOf(false) }
    var showAIGenerationModal by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    
    val sshService = remember { com.example.argos.ssh.SSHService(context) }
    val scope = rememberCoroutineScope()
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Header - toujours visible
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            if (currentNetwork == null) {
                // Si aucun réseau dans le Lab
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showCreateModal = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Ajouter"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Créer un réseau")
                    }
                }
            } else {
                // Si un réseau existe
                val network = currentNetwork
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Pastille + Nom + Icônes
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Pastille de statut - affiche l'état de l'Evil Twin
                        val session = evilTwinSession
                        val statusColor = when (session?.status) {
                            com.example.argos.data.EvilTwinStatus.STARTING -> androidx.compose.ui.graphics.Color.Yellow
                            com.example.argos.data.EvilTwinStatus.ACTIVE -> androidx.compose.ui.graphics.Color.Green
                            com.example.argos.data.EvilTwinStatus.STOPPING -> androidx.compose.ui.graphics.Color.Red
                            else -> androidx.compose.ui.graphics.Color.Gray
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    color = statusColor,
                                    shape = CircleShape
                                )
                        )
                        
                        // Afficher le SSID de l'Evil Twin s'il est actif, sinon celui du Lab
                        val displaySsid = session?.networkSsid ?: network?.ssid ?: ""
                        
                        Text(
                            text = displaySsid,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        
                        // Badge du statut si Evil Twin actif
                        if (session != null) {
                            Text(
                                text = when (session.status) {
                                    com.example.argos.data.EvilTwinStatus.STARTING -> "Démarrage..."
                                    com.example.argos.data.EvilTwinStatus.ACTIVE -> "Actif"
                                    com.example.argos.data.EvilTwinStatus.STOPPING -> "Arrêt..."
                                    else -> ""
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        Spacer(modifier = Modifier.weight(1f))
                        
                        // Bouton éditer
                        IconButton(onClick = { showCreateModal = true }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Éditer",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        // Bouton on/off (toggle)
                        IconButton(
                            onClick = {
                                if (evilTwinViewModel.isActive()) {
                                    evilTwinViewModel.stopEvilTwin()
                                } else {
                                    // TODO: Start Evil Twin
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (evilTwinViewModel.isActive()) 
                                    Icons.Default.Close 
                                else 
                                    Icons.Default.PlayArrow,
                                contentDescription = if (evilTwinViewModel.isActive()) "Arrêter" else "Démarrer",
                                tint = if (evilTwinViewModel.isActive()) 
                                    MaterialTheme.colorScheme.error 
                                else 
                                    MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    
                    // Bouton Reset WiFi (🔄)
                    IconButton(
                        onClick = { showResetDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Reset WiFi",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    
                    // Bouton supprimer (croix en haut à droite)
                    IconButton(
                        onClick = { showDeleteDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Supprimer",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
        
        // Onglets
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { 
                    selectedTab = 0
                    selectedCredential = null
                },
                text = { Text("Devices (${credentials.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { 
                    selectedTab = 1
                },
                text = { Text("Détail") }
            )
        }
        
        // Contenu des onglets
        when (selectedTab) {
            0 -> VictimesScreen(
                credentials = credentials,
                isLoading = isLoading,
                onSelectVictim = { 
                    selectedCredential = it
                    selectedTab = 1
                },
                onClearCaptures = { captureViewModel.clearCaptures() }
            )
            1 -> DetailVictimeScreen(
                selectedCredential = selectedCredential,
                onBack = { 
                    selectedTab = 0
                    selectedCredential = null
                }
            )
        }
    }
    
    // Modal de création
    if (showCreateModal) {
        com.example.argos.ui.components.EvilTwinConfigModal(
            network = currentNetwork,
            onDismiss = { showCreateModal = false },
            onCreate = { ssid, channel, htmlFile, ssoProviders ->
                // Lancer la création dans le ViewModel
                evilTwinViewModel.createEvilTwin(ssid, channel, htmlFile, ssoProviders)
                // Fermer la modal APRÈS avoir lancé la création
                showCreateModal = false
                // L'état sera mis à jour automatiquement par le ViewModel via currentSession
            },
            onGenerateWithAI = { url, ssoProviders ->
                android.util.Log.d("EvilTwinScreen", "Générer avec IA: $url, SSO: $ssoProviders")
                showCreateModal = false
                showAIGenerationModal = true
                aiGenerationViewModel.generatePage(url, ssoProviders)
            }
        )
    }
    
    // Modal de génération IA
    val generationLogs by aiGenerationViewModel.generationLogs.collectAsState()
    
    com.example.argos.ui.components.AIGenerationModal(
        isVisible = showAIGenerationModal,
        isGenerating = isGenerating,
        generatedHtml = generatedHtml,
        generationLogs = generationLogs,
        onDismiss = {
            showAIGenerationModal = false
            showCreateModal = true
            aiGenerationViewModel.clearGeneration()
        },
        onValidate = { htmlContent, fileName ->
            android.util.Log.d("EvilTwinScreen", "Page validée: $fileName")
            // TODO: Utiliser le fichier généré pour créer l'Evil Twin
            showAIGenerationModal = false
            showCreateModal = true
        },
        onUpload = {
            aiGenerationViewModel.uploadTemplate()
        },
        onRegenerateWithComments = { comments ->
            // TODO: Régénérer avec commentaires
            android.util.Log.d("EvilTwinScreen", "Régénération avec commentaires: $comments")
        }
    )
    
    // Dialog de reset WiFi
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("🔄 Reset WiFi Management") },
            text = { Text("Remet à zéro le réseau Argos-Direct. Utilise cette fonction si tu n'arrives pas à te connecter au WiFi.\n\n⚠️ Tu dois être connecté en Ethernet (192.168.137.10)") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        scope.launch {
                            android.util.Log.d("EvilTwinScreen", "🔄 Lancement reset WiFi...")
                            val result = sshService.resetManagementNetwork()
                            if (result.isSuccess) {
                                android.util.Log.d("EvilTwinScreen", "✅ Reset OK")
                                android.widget.Toast.makeText(context, "✅ WiFi réinitialisé! Connecte-toi à Argos-Direct", android.widget.Toast.LENGTH_LONG).show()
                            } else {
                                android.util.Log.e("EvilTwinScreen", "❌ Reset échoué: ${result.exceptionOrNull()?.message}")
                                android.widget.Toast.makeText(context, "❌ Erreur reset", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.secondary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
    
    // Dialog de suppression
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Supprimer le réseau") },
            text = { Text("Êtes-vous sûr de vouloir supprimer ce réseau du Lab ?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        // TODO: Supprimer le réseau du Lab
                        showDeleteDialog = false
                    }
                ) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
fun VictimesScreen(
    credentials: List<com.example.argos.api.Credential>,
    isLoading: Boolean,
    onSelectVictim: (com.example.argos.api.Credential) -> Unit,
    onClearCaptures: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Header avec bouton clear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Devices capturés",
                style = MaterialTheme.typography.titleMedium
            )
            
            if (credentials.isNotEmpty()) {
                Button(
                    onClick = onClearCaptures,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Effacer tout")
                }
            }
        }
        
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (credentials.isEmpty()) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                        contentDescription = null,
                modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = "Aucun device capturé",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = "Les credentials apparaîtront ici quand des devices se connecteront",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(credentials) { credential ->
                    VictimCard(
                        credential = credential,
                        onClick = { onSelectVictim(credential) }
                    )
                }
            }
        }
    }
}

@Composable
fun VictimCard(
    credential: com.example.argos.api.Credential,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (credential.ssoProvider != "direct") 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = credential.email,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = "IP: ${credential.ipAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            
            Text(
                text = "Capturé: ${formatTimestamp(credential.timestamp)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            
            if (credential.ssoProvider != "direct") {
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.material3.AssistChip(
                    onClick = { },
                    label = { Text("Via ${credential.ssoProvider}") }
                )
            }
        }
    }
}

@Composable
fun DetailVictimeScreen(
    selectedCredential: com.example.argos.api.Credential?,
    onBack: () -> Unit
) {
    if (selectedCredential == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Sélectionnez un device dans l'onglet Devices",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Button(onClick = onBack) {
                    Text("Retour")
                }
            }
        }
        return
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header victime
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = selectedCredential.email,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "IP: ${selectedCredential.ipAddress}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Credentials capturés
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "🔐 Credentials",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = selectedCredential.email,
                    onValueChange = {},
                    label = { Text("Email") },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                var passwordVisible by remember { mutableStateOf(false) }
                
                OutlinedTextField(
                    value = selectedCredential.password,
                    onValueChange = {},
                    label = { Text("Mot de passe") },
                    readOnly = true,
                    visualTransformation = if (passwordVisible) 
                        VisualTransformation.None 
                    else 
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Text(
                                text = if (passwordVisible) "👁️" else "🙈",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "SSO Provider: ${selectedCredential.ssoProvider}",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Text(
                    text = "Capturé: ${selectedCredential.timestamp}",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Text(
                    text = "User Agent: ${selectedCredential.userAgent}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Retour à la liste")
        }
    }
}

private fun formatTimestamp(timestamp: String): String {
    return try {
        val instant = java.time.Instant.parse(timestamp)
        val formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
        java.time.ZoneId.systemDefault().let { zoneId ->
            instant.atZone(zoneId).format(formatter)
        }
    } catch (e: Exception) {
        timestamp
    }
}


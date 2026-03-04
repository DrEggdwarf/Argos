package com.example.argos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/**
 * Terminal SSH style Kali Linux
 */
@Composable
fun SSHTerminalModal(
    sshHost: String,
    output: String,
    onDismiss: () -> Unit,
    onCommandSend: (String) -> Unit
) {
    var command by remember { mutableStateOf("") }
    
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxHeight(0.9f)
                .fillMaxWidth(0.95f),
            color = Color(0xFF0D0D0D),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 16.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                // Header 
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0D0D0D))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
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
                            text = "SSH Terminal",
                            color = Color(0xFFE0E0E0),
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fermer",
                            modifier = Modifier.size(20.dp),
                            tint = Color(0xFF888888)
                        )
                    }
                }
                
                // Zone de sortie (terminal noir) - avec padding en bas pour le champ input
                SelectionContainer {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .background(Color(0xFF0D0D0D))
                            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 80.dp) // Espace pour le champ en bas
                    ) {
                        val scrollState = rememberScrollState()
                        
                        LaunchedEffect(output) {
                            scrollState.animateScrollTo(scrollState.maxValue)
                        }
                        
                        // Texte avec syntaxe colorée style Kali
                        Text(
                            text = output.ifEmpty { "┌──(kali㉿kali-raspberry-pi)-[~]\n└─\$ " },
                            color = Color(0xFFE0E0E0),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.verticalScroll(scrollState)
                        )
                    }
                }
                }
                
                // Barre de commande (position fixe en bas)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    color = Color(0xFF0D0D0D),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Input de commande
                        OutlinedTextField(
                            value = command,
                            onValueChange = { command = it },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    "└─\$ ",
                                    color = Color(0xFF00D9FF),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                )
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = Color(0xFFE0E0E0)
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF00D9FF),
                                unfocusedBorderColor = Color(0xFF333333),
                                cursorColor = Color(0xFF00D9FF),
                                focusedContainerColor = Color(0xFF1A1A1A),
                                unfocusedContainerColor = Color(0xFF1A1A1A)
                            ),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Send
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onSend = {
                                    if (command.isNotEmpty()) {
                                        onCommandSend(command)
                                        command = ""
                                    }
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}

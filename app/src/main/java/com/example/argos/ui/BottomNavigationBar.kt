package com.example.argos.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState

sealed class NavigationItem(var route: String, var icon: ImageVector, var title: String) {
    object Scripts : NavigationItem("scripts", Icons.Default.PlayArrow, "Scripts")
    object Tracker : NavigationItem("tracker", Icons.Default.LocationOn, "Tracker")
    object Network : NavigationItem("network", Icons.Default.Home, "Réseaux")
    object Lab : NavigationItem("lab", Icons.Default.Build, "Lab")
    object EvilTwin : NavigationItem("eviltwin", Icons.Default.Warning, "Evil Twin")
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    val items = listOf(
        NavigationItem.Scripts,
        NavigationItem.Tracker,
        NavigationItem.Network,
        NavigationItem.Lab,
        NavigationItem.EvilTwin
    )
    
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        
        items.forEach { item ->
            NavigationBarItem(
                icon = { 
                    Icon(
                        imageVector = item.icon, 
                        contentDescription = item.title
                    ) 
                },
                label = { 
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall
                    ) 
                },
                alwaysShowLabel = true,
                selected = currentRoute == item.route,
                onClick = {
                    navController.navigate(item.route) {
                        navController.graph.startDestinationRoute?.let { route ->
                            popUpTo(route) {
                                saveState = true
                            }
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

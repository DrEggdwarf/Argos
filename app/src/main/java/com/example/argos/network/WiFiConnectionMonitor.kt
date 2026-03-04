package com.example.argos.network

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Surveille l'état de connexion WiFi
 */
class WiFiConnectionMonitor(private val context: Context) {
    
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    
    /**
     * Flux qui émet le BSSID du réseau WiFi actuel
     */
    fun getCurrentNetworkBssid(): Flow<String?> = callbackFlow {
        val getCurrentBssid: () -> String? = {
            try {
                val wifiInfo = wifiManager.connectionInfo
                wifiInfo?.bssid?.takeIf { it != "02:00:00:00:00:00" }
            } catch (e: Exception) {
                null
            }
        }
        
        // Émettre la valeur initiale
        trySend(getCurrentBssid())
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // Android 7+ : Utiliser NetworkCallback
            val networkCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(getCurrentBssid())
                }
                
                override fun onLost(network: Network) {
                    trySend(null)
                }
                
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    trySend(getCurrentBssid())
                }
            }
            
            val networkRequest = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            
            connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
            
            awaitClose {
                connectivityManager.unregisterNetworkCallback(networkCallback)
            }
        } else {
            // Android 6 et inférieur : Utiliser BroadcastReceiver
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    trySend(getCurrentBssid())
                }
            }
            
            val intentFilter = IntentFilter().apply {
                addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
                addAction(WifiManager.SUPPLICANT_CONNECTION_CHANGE_ACTION)
            }
            
            context.registerReceiver(receiver, intentFilter)
            
            awaitClose {
                context.unregisterReceiver(receiver)
            }
        }
    }
}

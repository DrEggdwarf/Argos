package com.example.argos.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class WebScraperService(private val context: Context? = null) {
    
    /**
     * Obtient le réseau cellulaire (4G/5G) si disponible
     */
    private fun getCellularNetwork(): Network? {
        if (context == null) return null
        
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        
        // Chercher un réseau avec capacité TRANSPORT_CELLULAR
        connectivityManager.allNetworks.forEach { network ->
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) {
                android.util.Log.d("WebScraperService", "✓ Réseau 4G trouvé")
                return network
            }
        }
        
        android.util.Log.w("WebScraperService", "⚠ Pas de réseau 4G, utilisation réseau par défaut")
        return null
    }
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun scrapeContent(url: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                .build()

            android.util.Log.d("WebScraperService", "📡 Scraping de $url...")
            val response = client.newCall(request).execute()
            
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP Error: ${response.code}"))
            }

            val html = response.body?.string() ?: ""
            android.util.Log.d("WebScraperService", "✓ Scraping réussi: ${html.length} caractères")
            
            Result.success(html)
        } catch (e: Exception) {
            android.util.Log.e("WebScraperService", "❌ Erreur scraping: ${e.message}")
            Result.failure(e)
        }
    }
}

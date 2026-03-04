package com.example.argos.api

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ClaudeService(private val context: Context? = null) {
    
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
                android.util.Log.d("ClaudeService", "✓ Réseau 4G trouvé pour Claude API")
                return network
            }
        }
        
        android.util.Log.w("ClaudeService", "⚠ Pas de réseau 4G, utilisation réseau par défaut")
        return null
    }
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(180, TimeUnit.SECONDS) // Long timeout pour la génération
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    // Set your Anthropic API key here or via BuildConfig / environment variable
    private val apiKey = BuildConfig.ANTHROPIC_API_KEY
    private val apiUrl = "https://api.anthropic.com/v1/messages"

    suspend fun generateHtml(
        targetUrl: String,
        htmlContent: String,
        ssoProviders: List<String>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Limiter la taille du HTML envoyé pour ne pas exploser le contexte
            val truncatedHtml = if (htmlContent.length > 50000) htmlContent.take(50000) + "...(truncated)" else htmlContent
            
            val ssoList = if (ssoProviders.isEmpty()) "None" else ssoProviders.joinToString(", ")
            
            val prompt = """
                You are an expert web developer and security researcher.
                Your task is to create a realistic captive portal login page that mimics the style of: $targetUrl
                
                I will provide you with the HTML source code of the target page.
                You must generate a SINGLE HTML file that includes all CSS and JavaScript inline.
                
                The page must have:
                1. A login form with 'email' and 'password' fields.
                2. The form must submit via POST to '/login'.
                3. It must look exactly like the original site (colors, fonts, layout).
                4. It must include buttons for these SSO providers: $ssoList.
                5. The SSO buttons should just open a modal or alert saying "SSO Login" for now.
                
                IMPORTANT:
                - Do NOT include any explanation.
                - Output ONLY the raw HTML code.
                - Start with <!DOCTYPE html>
                - End with </html>
                
                Here is the source HTML to analyze for style:
                ```html
                $truncatedHtml
                ```
            """.trimIndent()

            val jsonBody = JSONObject().apply {
                // Utilisation du modèle spécifié par l'utilisateur
                put("model", "claude-haiku-4-5-20251001")
                put("max_tokens", 4096)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    })
                })
            }

            val request = Request.Builder()
                .url(apiUrl)
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("API Error ${response.code}: $responseBody"))
            }

            val jsonResponse = JSONObject(responseBody)
            val content = jsonResponse.getJSONArray("content").getJSONObject(0).getString("text")
            
            // Extraire le HTML si Claude a mis du texte autour
            val htmlMatch = Regex("<!DOCTYPE html>.*</html>", RegexOption.DOT_MATCHES_ALL).find(content)
            val finalHtml = htmlMatch?.value ?: content

            android.util.Log.d("ClaudeService", "✓ HTML généré par Claude: ${finalHtml.length} caractères")
            Result.success(finalHtml)
        } catch (e: Exception) {
            android.util.Log.e("ClaudeService", "❌ Erreur Claude API: ${e.message}")
            Result.failure(e)
        }
    }
}

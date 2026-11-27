package com.hosteday.sdk.core.connectivity

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.HttpURLConnection
import java.net.URL

class DefaultConnectivity(
    private val checkUrl: String? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) : HostedayConnectivity {

    private val _isOnline = MutableStateFlow(true)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var pingJob: Job? = null

    init {
        scope.launch { checkNow() }
        startPeriodicCheck()
    }

    private fun startPeriodicCheck() {
        pingJob = scope.launch {
            while (isActive) {
                delay(4000)
                checkNow()
            }
        }
    }

    suspend fun checkNow(): Boolean = withContext(Dispatchers.IO) {
        val primaryUrl = checkUrl?.takeIf { it.isNotBlank() } ?: "https://hosteday.com"
        var reachable = pingSingleUrl(primaryUrl)
        if (!reachable && primaryUrl != "https://hosteday.com" && !primaryUrl.contains("localhost") && !primaryUrl.contains("10.0.2.2")) {
            reachable = pingSingleUrl("https://hosteday.com")
        }
        _isOnline.value = reachable
        return@withContext reachable
    }

    private fun pingSingleUrl(urlString: String): Boolean {
        return try {
            val urlToUse = if (!urlString.startsWith("http://") && !urlString.startsWith("https://")) {
                "https://$urlString"
            } else {
                urlString
            }
            val connection = (URL(urlToUse).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3000
                readTimeout = 3000
                requestMethod = "HEAD"
                instanceFollowRedirects = false
            }
            val code = try {
                connection.responseCode
            } catch (e: Exception) {
                val getConn = (URL(urlToUse).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3000
                    readTimeout = 3000
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                }
                val c = getConn.responseCode
                try { getConn.disconnect() } catch (_: Exception) {}
                c
            } finally {
                try { connection.disconnect() } catch (_: Exception) {}
            }
            code != -1
        } catch (e: Exception) {
            false
        }
    }

    override fun onNetworkResult(success: Boolean) {
        _isOnline.value = success
    }

    override fun dispose() {
        pingJob?.cancel()
        scope.cancel()
    }
}

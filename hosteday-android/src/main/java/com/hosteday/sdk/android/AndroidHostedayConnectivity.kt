package com.hosteday.sdk.android

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.hosteday.sdk.core.connectivity.HostedayConnectivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.HttpURLConnection
import java.net.URL

class AndroidHostedayConnectivity(
    private val context: Context,
    private val checkUrl: String? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) : HostedayConnectivity {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkInitialNetworkState())
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var pingJob: Job? = null

    init {
        registerNetworkCallback()
        scope.launch { checkNow() }
        startPeriodicPing()
    }

    private fun checkInitialNetworkState(): Boolean {
        val cm = connectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkCallback() {
        val cm = connectivityManager ?: return
        val builder = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                scope.launch { checkNow() }
            }

            override fun onLost(network: Network) {
                _isOnline.value = false
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                if (hasInternet) {
                    _isOnline.value = true
                }
            }
        }

        try {
            cm.registerNetworkCallback(builder.build(), callback)
            networkCallback = callback
        } catch (_: Exception) {
        }
    }

    private fun startPeriodicPing() {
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
        pingJob = null
        networkCallback?.let { callback ->
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
        networkCallback = null
        scope.cancel()
    }
}

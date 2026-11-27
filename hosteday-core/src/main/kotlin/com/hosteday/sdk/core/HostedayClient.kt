package com.hosteday.sdk.core

import com.hosteday.sdk.core.auth.HostedayAuth
import com.hosteday.sdk.core.auth.HostedayAuthStorage
import com.hosteday.sdk.core.auth.MemoryHostedayAuthStorage
import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.connectivity.DefaultConnectivity
import com.hosteday.sdk.core.connectivity.HostedayConnectivity
import com.hosteday.sdk.core.http.HostedayCombinedTokenProvider
import com.hosteday.sdk.core.http.HostedayHttpClient
import com.hosteday.sdk.core.jobs.HostedayJobsClient
import com.hosteday.sdk.core.notifications.IHostedayNotificationClient
import com.hosteday.sdk.core.realtime.IHostedayRealtimeClient
import okhttp3.OkHttpClient

class HostedayClient(
    val config: HostedayConfig,
    val authStorage: HostedayAuthStorage = MemoryHostedayAuthStorage(),
    val connectivity: HostedayConnectivity = DefaultConnectivity(checkUrl = config.apiBaseUrl),
    customOkHttpClient: OkHttpClient? = null,
    realtimeClientFactory: ((HostedayClient) -> IHostedayRealtimeClient)? = null,
    notificationClientFactory: ((HostedayClient) -> IHostedayNotificationClient)? = null
) {
    val tokenProvider: HostedayCombinedTokenProvider = HostedayCombinedTokenProvider(authStorage, config.apiToken)
    val httpClient: HostedayHttpClient = HostedayHttpClient(
        config = config,
        tokenProvider = tokenProvider,
        connectivity = connectivity,
        okHttpClient = customOkHttpClient ?: HostedayHttpClient.defaultOkHttpClient()
    )
    val auth: HostedayAuth = HostedayAuth(httpClient, authStorage)
    val jobs: HostedayJobsClient = HostedayJobsClient(httpClient)

    var realtime: IHostedayRealtimeClient? = realtimeClientFactory?.invoke(this)
        internal set

    var notifications: IHostedayNotificationClient? = notificationClientFactory?.invoke(this)
        internal set

    init {
        auth.onSessionActivated = { _ ->
            try {
                val accessToken = auth.idTokenChanges.value ?: authStorage.getToken()
                notifications?.syncDeviceToken(accessToken = accessToken)
            } catch (_: Exception) {
                // Isolated error
            }
            try {
                if (config.connectRealtime && config.features.realtimeWebsockets) {
                    realtime?.connect()
                }
            } catch (_: Exception) {
                // Isolated error
            }
        }

        auth.onBeforeSignOut = {
            try {
                val accessToken = auth.idTokenChanges.value ?: authStorage.getToken()
                notifications?.unregisterDeviceToken(action = "unlink", logoutOnly = true, accessToken = accessToken)
            } catch (_: Exception) {
                // Isolated error
            }
        }

        auth.onSessionCleared = {
            try {
                realtime?.disconnect()
            } catch (_: Exception) {
                // Isolated error
            }
        }
    }

    suspend fun initialize() {
        if (config.connectRealtime && config.features.realtimeWebsockets) {
            realtime?.connect()
        }
    }

    fun dispose() {
        // Dispose sequence:
        // connectivity -> notifications -> jobs -> realtime -> auth -> httpClient
        try { connectivity.dispose() } catch (_: Exception) {}
        try { notifications?.dispose() } catch (_: Exception) {}
        try { jobs.dispose() } catch (_: Exception) {}
        try { realtime?.disconnect() } catch (_: Exception) {}
        try { auth.dispose() } catch (_: Exception) {}
        try {
            httpClient.okHttpClient.dispatcher.executorService.shutdown()
            httpClient.okHttpClient.connectionPool.evictAll()
        } catch (_: Exception) {}
    }
}

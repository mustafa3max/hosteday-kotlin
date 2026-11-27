package com.hosteday.sdk.core

import com.hosteday.sdk.core.auth.HostedayAuth
import com.hosteday.sdk.core.auth.HostedayAuthStorage
import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.config.HostedayFeatures
import com.hosteday.sdk.core.connectivity.HostedayConnectivity
import com.hosteday.sdk.core.http.HostedayHttpClient
import com.hosteday.sdk.core.jobs.HostedayJobsClient
import com.hosteday.sdk.core.notifications.IHostedayNotificationClient
import com.hosteday.sdk.core.realtime.IHostedayRealtimeClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient

object Hosteday {

    @Volatile
    private var _instance: HostedayClient? = null

    private val initMutex = Mutex()
    private var inFlightInit: CompletableDeferred<HostedayClient>? = null

    val isInitialized: Boolean
        get() = _instance != null

    val client: HostedayClient
        get() = _instance ?: throw IllegalStateException("Hosteday SDK has not been initialized. Call Hosteday.initializeApp(...) first.")

    val auth: HostedayAuth
        get() = client.auth

    val http: HostedayHttpClient
        get() = client.httpClient

    val realtime: IHostedayRealtimeClient?
        get() = client.realtime

    val notifications: IHostedayNotificationClient?
        get() = client.notifications

    val jobs: HostedayJobsClient
        get() = client.jobs

    val features: HostedayFeatures
        get() = client.config.features

    val connectivity: HostedayConnectivity
        get() = client.connectivity

    val isOnline: Boolean
        get() = client.connectivity.isOnline.value

    val config: HostedayConfig
        get() = client.config

    suspend fun publishPresenceEvent(
        channel: String,
        event: String,
        payload: JsonObject
    ): JsonObject {
        val realtimeClient = realtime
            ?: throw IllegalStateException("Realtime client is not initialized.")
        return realtimeClient.publishPresenceEvent(channel = channel, event = event, payload = payload)
    }

    suspend fun initializeApp(
        config: HostedayConfig,
        authStorage: HostedayAuthStorage? = null,
        connectivity: HostedayConnectivity? = null,
        customOkHttpClient: OkHttpClient? = null,
        realtimeClientFactory: ((HostedayClient) -> IHostedayRealtimeClient)? = null,
        notificationClientFactory: ((HostedayClient) -> IHostedayNotificationClient)? = null
    ): HostedayClient {
        val deferredToAwait: CompletableDeferred<HostedayClient>?
        var isLeader = false

        initMutex.withLock {
            if (_instance != null) {
                throw IllegalStateException("Hosteday SDK is already initialized. Call Hosteday.dispose() first before re-initializing.")
            }
            if (inFlightInit != null) {
                deferredToAwait = inFlightInit
            } else {
                val deferred = CompletableDeferred<HostedayClient>()
                inFlightInit = deferred
                deferredToAwait = deferred
                isLeader = true
            }
        }

        if (!isLeader) {
            return deferredToAwait!!.await()
        }

        var appClient: HostedayClient? = null
        try {
            appClient = HostedayClient(
                config = config,
                authStorage = authStorage ?: com.hosteday.sdk.core.auth.MemoryHostedayAuthStorage(),
                connectivity = connectivity ?: com.hosteday.sdk.core.connectivity.DefaultConnectivity(checkUrl = config.apiBaseUrl),
                customOkHttpClient = customOkHttpClient,
                realtimeClientFactory = realtimeClientFactory,
                notificationClientFactory = notificationClientFactory
            )

            appClient.initialize()

            initMutex.withLock {
                _instance = appClient
                inFlightInit?.complete(appClient)
                inFlightInit = null
            }
            return appClient
        } catch (e: Exception) {
            appClient?.dispose()
            initMutex.withLock {
                _instance = null
                inFlightInit?.completeExceptionally(e)
                inFlightInit = null
            }
            throw e
        }
    }

    fun dispose() {
        val currentInstance = _instance
        _instance = null
        currentInstance?.dispose()
    }
}

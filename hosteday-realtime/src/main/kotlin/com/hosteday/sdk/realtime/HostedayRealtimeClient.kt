package com.hosteday.sdk.realtime

import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.http.HostedayHttpClient
import com.hosteday.sdk.core.realtime.IHostedayRealtimeClient
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class HostedayRealtimeClient(
    val config: HostedayConfig,
    val httpClient: HostedayHttpClient,
    val authDelegate: HostedayChannelAuthorizationDelegate = HostedayChannelAuthorizationDelegate(httpClient),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) : IHostedayRealtimeClient, WebSocketListener() {

    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }

    private val _connectionState = MutableStateFlow(RealtimeConnectionState.DISCONNECTED)
    val connectionState: StateFlow<RealtimeConnectionState> = _connectionState.asStateFlow()

    override val isConnected: Boolean
        get() = _connectionState.value == RealtimeConnectionState.CONNECTED

    @Volatile
    var socketId: String? = null
        private set

    private var webSocket: WebSocket? = null
    private val channels = ConcurrentHashMap<String, HostedayChannel>()
    internal var rawMessageSender: ((String) -> Unit)? = null

    private val lastActivityTime = AtomicLong(System.currentTimeMillis())
    @Volatile
    internal var pingIntervalSeconds: Long = 25L
        private set
    private var heartbeatJob: Job? = null
    private var pongJob: Job? = null
    private var reconnectJob: Job? = null
    private var reconnectDelayMs = 1000L

    override suspend fun connect() {
        if (_connectionState.value == RealtimeConnectionState.CONNECTED || _connectionState.value == RealtimeConnectionState.CONNECTING) {
            return
        }

        val pusherKey = config.pusherKey ?: config.wsKey ?: ""
        val scheme = config.urlResolver.realtimeScheme
        val host = config.urlResolver.realtimeHost
        val port = config.urlResolver.realtimePort

        val url = "$scheme://$host:$port/app/$pusherKey?protocol=7&client=hosteday-kotlin&version=1.0.0&flash=false"
        _connectionState.value = RealtimeConnectionState.CONNECTING

        val request = Request.Builder().url(url).build()
        webSocket = httpClient.okHttpClient.newWebSocket(request, this)

        startHeartbeatTimer()
    }

    override fun disconnect() {
        stopHeartbeatTimer()
        reconnectJob?.cancel()
        reconnectJob = null

        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        socketId = null
        _connectionState.value = RealtimeConnectionState.DISCONNECTED
    }

    suspend fun subscribe(channelName: String): HostedayChannel {
        val normalized = channelName.trim()
        val existing = channels[normalized]
        if (existing != null) {
            val needsResubscribe = existing is PresenceChannel && !existing.isSubscribed
            if (needsResubscribe && isConnected && !socketId.isNullOrBlank()) {
                subscribeChannelOnSocket(normalized)
            }
            return existing
        }

        val channel = if (normalized.startsWith("presence-")) {
            PresenceChannel(normalized, this, scope)
        } else {
            HostedayChannel(normalized, this)
        }

        channels[normalized] = channel

        if (isConnected && !socketId.isNullOrBlank()) {
            try {
                subscribeChannelOnSocket(normalized)
            } catch (e: Exception) {
                channels.remove(normalized)
                channel.clearListeners()
                throw e
            }
        }

        return channel
    }

    suspend fun subscribePresence(channelName: String): PresenceChannel {
        val trimmed = channelName.trim()
        val name = if (trimmed.startsWith("presence-")) trimmed else "presence-$trimmed"
        val channel = subscribe(name)
        return channel as PresenceChannel
    }

    fun unsubscribe(channelName: String) {
        val normalized = channelName.trim()
        val resolvedName = when {
            channels.containsKey(normalized) -> normalized
            !normalized.startsWith("presence-") && channels.containsKey("presence-$normalized") -> "presence-$normalized"
            !normalized.startsWith("private-") && channels.containsKey("private-$normalized") -> "private-$normalized"
            else -> normalized
        }
        val removedChannel = channels.remove(resolvedName)
        removedChannel?.clearListeners()
        if (isConnected) {
            val payload = buildJsonObject {
                put("event", "pusher:unsubscribe")
                put("data", buildJsonObject { put("channel", resolvedName) })
            }
            sendRaw(payload.toString())
        }
    }

    fun getChannel(channelName: String): HostedayChannel? = channels[channelName.trim()]

    internal fun sendEvent(eventName: String, channelName: String, data: JsonObject) {
        val payload = buildJsonObject {
            put("event", eventName)
            put("channel", channelName)
            put("data", data)
        }
        sendRaw(payload.toString())
    }

    suspend fun publishPublicEvent(channel: String, event: String, data: Map<String, Any?>): JsonObject {
        val body = mapOf("channel" to channel, "event" to event, "data" to data)
        return httpClient.post("/api/realtime/events/public", body = body, withAuth = false)
    }

    suspend fun publishPrivateEvent(channel: String, event: String, data: Map<String, Any?>): JsonObject {
        val body = mapOf("channel" to channel, "event" to event, "data" to data)
        return httpClient.post("/api/realtime/events/private", body = body, withAuth = true)
    }

    suspend fun publishPresenceEvent(channel: String, event: String, data: Map<String, Any?>): JsonObject {
        val trimmed = channel.trim()
        val normalized = if (trimmed.startsWith("presence-")) trimmed else "presence-$trimmed"
        val body = mapOf("channel" to normalized, "event" to event, "data" to data, "payload" to data)
        return httpClient.post("/api/realtime/events/presence", body = body, withAuth = true)
    }

    override suspend fun publishPresenceEvent(channel: String, event: String, payload: JsonObject): JsonObject {
        val trimmed = channel.trim()
        val normalized = if (trimmed.startsWith("presence-")) trimmed else "presence-$trimmed"
        val body = buildJsonObject {
            put("channel", normalized)
            put("event", event)
            put("data", payload)
            put("payload", payload)
        }
        return httpClient.post("/api/realtime/events/presence", body = body, withAuth = true)
    }

    private fun sendRaw(text: String) {
        lastActivityTime.set(System.currentTimeMillis())
        val customSender = rawMessageSender
        if (customSender != null) {
            customSender(text)
        } else {
            webSocket?.send(text)
        }
    }

    private suspend fun subscribeChannelOnSocket(channelName: String) {
        val isNonPublic = channelName.startsWith("private-") || channelName.startsWith("presence-")

        val dataObj = buildJsonObject {
            put("channel", channelName)
            if (isNonPublic) {
                val currentSocketId = socketId ?: return
                val authData = authDelegate.authorize(currentSocketId, channelName)
                put("auth", authData.auth)
                if (authData.channelData != null) {
                    put("channel_data", authData.channelData)
                }
            }
        }

        val subscribeMsg = buildJsonObject {
            put("event", "pusher:subscribe")
            put("data", dataObj)
        }

        sendRaw(subscribeMsg.toString())
    }

    override fun onOpen(webSocket: WebSocket, response: Response) {
        lastActivityTime.set(System.currentTimeMillis())
        reconnectDelayMs = 1000L
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        lastActivityTime.set(System.currentTimeMillis())
        pongJob?.cancel()
        pongJob = null
        handleIncomingMessage(text)
    }

    internal fun handleIncomingMessage(text: String) {
        try {
            val jsonElement = jsonParser.parseToJsonElement(text) as? JsonObject ?: return
            val rawEvent = jsonElement["event"]?.jsonPrimitive?.contentOrNull ?: return
            val event = normalizeEventName(rawEvent)
            val channelName = jsonElement["channel"]?.jsonPrimitive?.contentOrNull?.trim()
            val dataObj = decodeEventData(jsonElement["data"])

            when (event) {
                "pusher:connection_established" -> {
                    val sId = dataObj["socket_id"]?.jsonPrimitive?.contentOrNull
                    socketId = sId
                    val serverTimeout = dataObj["activity_timeout"]?.jsonPrimitive?.let { prim ->
                        prim.longOrNull ?: prim.contentOrNull?.trim()?.toLongOrNull()
                    }
                    pingIntervalSeconds = if (serverTimeout != null && serverTimeout > 0L) {
                        minOf(serverTimeout, 25L)
                    } else {
                        25L
                    }
                    _connectionState.value = RealtimeConnectionState.CONNECTED
                    lastActivityTime.set(System.currentTimeMillis())
                    startHeartbeatTimer()
                    resubscribeAllChannels()
                }
                "pusher:pong" -> {
                    // Pong received, reset
                }
                "pusher:error" -> {
                    // Pusher protocol error
                }
                else -> {
                    if (!channelName.isNullOrBlank()) {
                        channels[channelName]?.onEvent(event, dataObj)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    internal fun normalizeEventName(event: String): String {
        return when (event) {
            "pusher_internal:subscription_succeeded" -> "pusher:subscription_succeeded"
            "pusher_internal:member_added" -> "pusher:member_added"
            "pusher_internal:member_removed" -> "pusher:member_removed"
            else -> if (event.startsWith("pusher_internal:")) {
                "pusher:" + event.removePrefix("pusher_internal:")
            } else {
                event
            }
        }
    }

    internal fun decodeEventData(rawData: JsonElement?): JsonObject {
        if (rawData == null) return JsonObject(emptyMap())
        return when (rawData) {
            is JsonObject -> rawData
            is JsonPrimitive -> {
                if (rawData.isString) {
                    parseStringifiedJsonObject(rawData.content)
                } else {
                    buildJsonObject { put("value", rawData) }
                }
            }
            is JsonArray -> buildJsonObject { put("items", rawData) }
            else -> JsonObject(emptyMap())
        }
    }

    private fun parseStringifiedJsonObject(rawString: String, depth: Int = 0): JsonObject {
        val trimmed = rawString.trim()
        if (trimmed.isEmpty()) return JsonObject(emptyMap())
        return try {
            when (val parsed = jsonParser.parseToJsonElement(trimmed)) {
                is JsonObject -> parsed
                is JsonPrimitive -> {
                    if (parsed.isString && depth < 2) {
                        parseStringifiedJsonObject(parsed.content, depth + 1)
                    } else {
                        buildJsonObject { put("value", parsed) }
                    }
                }
                is JsonArray -> buildJsonObject { put("items", parsed) }
                else -> JsonObject(emptyMap())
            }
        } catch (_: Exception) {
            buildJsonObject { put("raw", rawString) }
        }
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        handleDisconnectAndReconnect()
    }

    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
        if (_connectionState.value != RealtimeConnectionState.DISCONNECTED) {
            handleDisconnectAndReconnect()
        }
    }

    private fun handleDisconnectAndReconnect() {
        stopHeartbeatTimer()
        webSocket = null
        socketId = null
        _connectionState.value = RealtimeConnectionState.RECONNECTING

        if (reconnectJob?.isActive == true) return

        reconnectJob = scope.launch {
            delay(reconnectDelayMs)
            reconnectDelayMs = (reconnectDelayMs * 2).coerceAtMost(30000L)
            connect()
        }
    }

    private fun resubscribeAllChannels() {
        val currentChannels = channels.keys().toList()
        scope.launch {
            for (channelName in currentChannels) {
                try {
                    subscribeChannelOnSocket(channelName)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun startHeartbeatTimer() {
        stopHeartbeatTimer()
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(1000L)
                if (!isConnected) continue
                val intervalMs = pingIntervalSeconds.coerceAtLeast(5L) * 1000L
                val idleMs = System.currentTimeMillis() - lastActivityTime.get()
                if (idleMs >= intervalMs && pongJob?.isActive != true) {
                    sendPing()
                }
            }
        }
    }

    private fun sendPing() {
        val pingPayload = buildJsonObject {
            put("event", "pusher:ping")
            put("data", JsonObject(emptyMap()))
        }
        sendRaw(pingPayload.toString())

        // Wait 10s for pusher:pong
        pongJob?.cancel()
        pongJob = scope.launch {
            delay(10000L)
            // If pong not received within 10s, trigger reconnect
            webSocket?.close(1001, "Pong timeout")
            handleDisconnectAndReconnect()
        }
    }

    private fun stopHeartbeatTimer() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        pongJob?.cancel()
        pongJob = null
    }
}

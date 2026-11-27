package com.hosteday.sdk.core.realtime

import kotlinx.serialization.json.JsonObject

interface IHostedayRealtimeClient {
    val isConnected: Boolean
    suspend fun connect()
    fun disconnect()
    suspend fun publishPresenceEvent(channel: String, event: String, payload: JsonObject): JsonObject
}

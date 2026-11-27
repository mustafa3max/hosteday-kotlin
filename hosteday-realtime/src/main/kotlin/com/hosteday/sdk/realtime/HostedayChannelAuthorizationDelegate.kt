package com.hosteday.sdk.realtime

import com.hosteday.sdk.core.http.HostedayHttpClient
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class ChannelAuthData(
    val auth: String,
    val channelData: String? = null
)

class HostedayChannelAuthorizationDelegate(
    private val httpClient: HostedayHttpClient
) {
    suspend fun authorize(socketId: String, channelName: String): ChannelAuthData {
        val formParams = mapOf(
            "socket_id" to socketId,
            "channel_name" to channelName
        )

        val rawJson = httpClient.postForm("/api/broadcasting/auth-manual", formParams, withAuth = true)

        val dataObj = if (rawJson.containsKey("data") && rawJson["data"] is JsonObject) {
            rawJson["data"]!!.jsonObject
        } else {
            rawJson
        }

        val authString = dataObj["auth"]?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("Channel authorization failed: 'auth' string missing in response for channel '$channelName'")

        val channelDataString = dataObj["channel_data"]?.let {
            if (it is JsonObject) it.toString()
            else it.jsonPrimitive.contentOrNull
        }

        return ChannelAuthData(auth = authString, channelData = channelDataString)
    }
}

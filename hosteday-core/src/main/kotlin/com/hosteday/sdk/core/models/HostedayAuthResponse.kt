package com.hosteday.sdk.core.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class HostedayAuthResponse(
    val token: String,
    val user: HostedayUser,
    val rawJson: JsonObject = JsonObject(emptyMap())
) {
    companion object {
        fun fromJsonObject(jsonObject: JsonObject): HostedayAuthResponse {
            // Flexible token lookup: "token", "access_token" in root or data
            val dataObj = jsonObject["data"]?.let {
                if (it is JsonObject) it else null
            }

            val tokenStr = jsonObject["token"]?.jsonPrimitive?.contentOrNull
                ?: jsonObject["access_token"]?.jsonPrimitive?.contentOrNull
                ?: dataObj?.get("token")?.jsonPrimitive?.contentOrNull
                ?: dataObj?.get("access_token")?.jsonPrimitive?.contentOrNull
                ?: ""

            val userObj = when {
                jsonObject.containsKey("user") && jsonObject["user"] is JsonObject -> jsonObject["user"]!!.jsonObject
                dataObj != null && dataObj.containsKey("user") && dataObj["user"] is JsonObject -> dataObj["user"]!!.jsonObject
                dataObj != null -> dataObj
                else -> jsonObject
            }

            val user = HostedayUser.fromJsonObject(userObj)

            return HostedayAuthResponse(
                token = tokenStr,
                user = user,
                rawJson = jsonObject
            )
        }
    }
}

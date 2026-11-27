package com.hosteday.sdk.core.jobs

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class HostedayJob(
    val id: String,
    val name: String,
    val status: String,
    val payload: JsonObject = JsonObject(emptyMap()),
    val result: JsonObject? = null,
    val createdAt: String? = null,
    val rawJson: JsonObject = JsonObject(emptyMap())
) {
    companion object {
        fun fromJsonObject(jsonObject: JsonObject): HostedayJob {
            val idStr = jsonObject["id"]?.jsonPrimitive?.contentOrNull ?: ""
            val nameStr = jsonObject["name"]?.jsonPrimitive?.contentOrNull
                ?: jsonObject["job_name"]?.jsonPrimitive?.contentOrNull
                ?: ""
            val statusStr = jsonObject["status"]?.jsonPrimitive?.contentOrNull ?: "pending"
            val payloadObj = jsonObject["payload"] as? JsonObject ?: JsonObject(emptyMap())
            val resultObj = jsonObject["result"] as? JsonObject
            val createdAtStr = jsonObject["created_at"]?.jsonPrimitive?.contentOrNull

            return HostedayJob(
                id = idStr,
                name = nameStr,
                status = statusStr,
                payload = payloadObj,
                result = resultObj,
                createdAt = createdAtStr,
                rawJson = jsonObject
            )
        }
    }
}

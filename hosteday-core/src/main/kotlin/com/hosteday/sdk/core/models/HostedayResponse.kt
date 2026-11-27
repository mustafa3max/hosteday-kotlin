package com.hosteday.sdk.core.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class HostedayResponse<T>(
    val success: Boolean,
    val data: T?,
    val message: String? = null,
    val rawJson: JsonObject = JsonObject(emptyMap())
)

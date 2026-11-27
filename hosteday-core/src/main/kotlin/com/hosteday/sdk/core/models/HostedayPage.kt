package com.hosteday.sdk.core.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class HostedayPage<T>(
    val data: List<T>,
    val currentPage: Int,
    val perPage: Int,
    val total: Int,
    val lastPage: Int,
    val nextPageUrl: String? = null,
    val prevPageUrl: String? = null,
    val rawJson: JsonObject = JsonObject(emptyMap())
) {
    operator fun get(key: String): JsonElement? = rawJson[key]
}

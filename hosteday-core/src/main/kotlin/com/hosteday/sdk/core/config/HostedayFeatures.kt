package com.hosteday.sdk.core.config

import kotlinx.serialization.Serializable

@Serializable
data class HostedayFeatures(
    val pushNotifications: Boolean = true,
    val realtimeWebsockets: Boolean = true,
    val databaseManagement: Boolean = true
)

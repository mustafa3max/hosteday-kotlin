package com.hosteday.sdk.core.notifications

import kotlinx.serialization.json.JsonObject

interface IHostedayNotificationClient {
    suspend fun syncDeviceToken(
        deviceToken: String? = null,
        deviceId: String? = null,
        deviceName: String? = null,
        deviceType: String? = null,
        accessToken: String? = null
    )
    suspend fun registerDeviceToken(
        deviceToken: String,
        provider: String = "fcm",
        deviceId: String? = null,
        deviceName: String? = null,
        deviceType: String? = null,
        accessToken: String? = null
    )
    suspend fun unregisterDeviceToken(
        deviceToken: String? = null,
        action: String = "unlink",
        logoutOnly: Boolean = false,
        deviceId: String? = null,
        accessToken: String? = null
    )
    suspend fun sendNotification(targetToken: String, title: String, body: String, data: Map<String, String> = emptyMap(), recipientUserId: String? = null): JsonObject
    suspend fun subscribeToTopic(topic: String)
    suspend fun unsubscribeFromTopic(topic: String)
    fun dispose()
}

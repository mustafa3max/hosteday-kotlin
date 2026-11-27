package com.hosteday.sdk.notifications

import com.hosteday.sdk.core.exceptions.HostedayException
import com.hosteday.sdk.core.http.HostedayHttpClient
import com.hosteday.sdk.core.notifications.IHostedayNotificationClient
import kotlinx.serialization.json.JsonObject
import java.util.UUID

class HostedayNotificationClient(
    private val httpClient: HostedayHttpClient
) : IHostedayNotificationClient {

    @Volatile
    var cachedDeviceToken: String? = null

    @Volatile
    var defaultDeviceId: String? = null

    @Volatile
    var defaultDeviceName: String? = null

    @Volatile
    var defaultDeviceType: String = "android"

    var deviceIdProvider: (() -> String)? = null
    var deviceNameProvider: (() -> String)? = null
    var deviceTokenProvider: (suspend () -> String?)? = null
    var onSubscribeToTopic: (suspend (String) -> Unit)? = null
    var onUnsubscribeFromTopic: (suspend (String) -> Unit)? = null

    private val defaultGeneratedDeviceId: String by lazy {
        UUID.randomUUID().toString()
    }

    override suspend fun syncDeviceToken(
        deviceToken: String?,
        deviceId: String?,
        deviceName: String?,
        deviceType: String?,
        accessToken: String?
    ) {
        val tokenToSync = deviceToken?.takeIf { it.isNotBlank() }
            ?: cachedDeviceToken?.takeIf { it.isNotBlank() }
            ?: try {
                deviceTokenProvider?.invoke()?.takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                null
            }
        if (!tokenToSync.isNullOrBlank()) {
            registerDeviceToken(
                deviceToken = tokenToSync,
                provider = "fcm",
                deviceId = deviceId,
                deviceName = deviceName,
                deviceType = deviceType,
                accessToken = accessToken
            )
        }
    }

    override suspend fun registerDeviceToken(
        deviceToken: String,
        provider: String,
        deviceId: String?,
        deviceName: String?,
        deviceType: String?,
        accessToken: String?
    ): Unit {
        cachedDeviceToken = deviceToken

        val effectiveDeviceId = deviceId?.takeIf { it.isNotBlank() }
            ?: defaultDeviceId?.takeIf { it.isNotBlank() }
            ?: deviceIdProvider?.invoke()?.takeIf { it.isNotBlank() }
            ?: defaultGeneratedDeviceId

        val effectiveDeviceName = deviceName?.takeIf { it.isNotBlank() }
            ?: defaultDeviceName?.takeIf { it.isNotBlank() }
            ?: deviceNameProvider?.invoke()?.takeIf { it.isNotBlank() }
            ?: "Android Device"

        val effectiveDeviceType = deviceType?.takeIf { it.isNotBlank() } ?: defaultDeviceType
        val effectiveAuthToken = accessToken?.takeIf { it.isNotBlank() }
            ?: httpClient.currentAuthToken()?.takeIf { it.isNotBlank() }
        val useAuth = !effectiveAuthToken.isNullOrBlank()

        val body = mapOf(
            "device_id" to effectiveDeviceId,
            "device_token" to deviceToken,
            "token" to deviceToken,
            "provider" to provider,
            "device_type" to effectiveDeviceType,
            "device_name" to effectiveDeviceName
        )

        val endpoints = listOf(
            "/api/notifications/devices/register",
            "/api/device-tokens",
            "/api/notifications/register"
        )

        var lastException: HostedayException? = null
        for (endpoint in endpoints) {
            try {
                httpClient.post(
                    endpoint,
                    body = body,
                    withAuth = useAuth,
                    authTokenOverride = effectiveAuthToken
                )
                return
            } catch (e: HostedayException) {
                lastException = e
                val isNotFoundOrDisabled = e.statusCode == 404 ||
                        e.message.contains("not found", ignoreCase = true) ||
                        e.message.contains("disabled", ignoreCase = true)
                if (!isNotFoundOrDisabled) {
                    throw e
                }
            }
        }
        if (lastException != null) throw lastException
    }

    override suspend fun unregisterDeviceToken(
        deviceToken: String?,
        action: String,
        logoutOnly: Boolean,
        deviceId: String?,
        accessToken: String?
    ): Unit {
        val effectiveDeviceId = deviceId?.takeIf { it.isNotBlank() }
            ?: defaultDeviceId?.takeIf { it.isNotBlank() }
            ?: deviceIdProvider?.invoke()?.takeIf { it.isNotBlank() }
            ?: defaultGeneratedDeviceId

        val tokenToUnregister = deviceToken ?: cachedDeviceToken ?: ""
        val effectiveAuthToken = accessToken?.takeIf { it.isNotBlank() }
            ?: httpClient.currentAuthToken()?.takeIf { it.isNotBlank() }
        val useAuth = !effectiveAuthToken.isNullOrBlank()

        val body = mapOf(
            "device_id" to effectiveDeviceId,
            "device_token" to tokenToUnregister,
            "token" to tokenToUnregister,
            "action" to action,
            "logout_only" to logoutOnly
        )

        val endpoints = listOf(
            "/api/notifications/devices/unregister",
            "/api/device-tokens",
            "/api/notifications/unregister"
        )

        var lastException: HostedayException? = null
        for (endpoint in endpoints) {
            try {
                if (endpoint == "/api/device-tokens") {
                    httpClient.delete(
                        endpoint,
                        body = body,
                        withAuth = useAuth,
                        authTokenOverride = effectiveAuthToken
                    )
                } else {
                    httpClient.post(
                        endpoint,
                        body = body,
                        withAuth = useAuth,
                        authTokenOverride = effectiveAuthToken
                    )
                }
                return
            } catch (e: HostedayException) {
                lastException = e
                val isNotFoundOrDisabled = e.statusCode == 404 ||
                        e.message.contains("not found", ignoreCase = true) ||
                        e.message.contains("disabled", ignoreCase = true)
                if (!isNotFoundOrDisabled) {
                    throw e
                }
            }
        }
        if (lastException != null) throw lastException
    }

    suspend fun getRegisteredDevices(): JsonObject {
        return httpClient.get("/api/notifications/devices", withAuth = true)
    }

    override suspend fun sendNotification(
        targetToken: String,
        title: String,
        body: String,
        data: Map<String, String>,
        recipientUserId: String?
    ): JsonObject {
        val payload = mutableMapOf<String, Any?>(
            "target_token" to targetToken,
            "device_token" to targetToken,
            "token" to targetToken,
            "title" to title,
            "body" to body,
            "data" to data
        )
        if (!recipientUserId.isNullOrBlank()) {
            payload["recipient_user_id"] = recipientUserId
            payload["user_id"] = recipientUserId
        }

        val endpoints = listOf(
            "/api/notifications/send",
            "/api/notifications/devices/send",
            "/api/notifications/test",
            "/api/notifications/push",
            "/api/device-tokens/send"
        )

        var lastException: HostedayException? = null
        for (endpoint in endpoints) {
            try {
                return httpClient.post(endpoint, body = payload, withAuth = true)
            } catch (e: HostedayException) {
                lastException = e
                val isNotFoundOrDisabled = e.statusCode == 404 ||
                        e.message.contains("not found", ignoreCase = true) ||
                        e.message.contains("disabled", ignoreCase = true)
                if (!isNotFoundOrDisabled) {
                    throw e
                }
            }
        }
        throw lastException ?: HostedayException(statusCode = 404, message = "Notification endpoint not found or disabled.")
    }

    override suspend fun subscribeToTopic(topic: String) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) return

        onSubscribeToTopic?.invoke(cleanTopic)

        val token = cachedDeviceToken
            ?: try { deviceTokenProvider?.invoke() } catch (_: Exception) { null }
            ?: ""
        val payload = mapOf("topic" to cleanTopic, "device_token" to token)
        val useAuth = !httpClient.currentAuthToken().isNullOrBlank()
        try {
            httpClient.post("/api/notifications/topics/subscribe", body = payload, withAuth = useAuth)
        } catch (_: Exception) {
        }
    }

    override suspend fun unsubscribeFromTopic(topic: String) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) return

        onUnsubscribeFromTopic?.invoke(cleanTopic)

        val token = cachedDeviceToken
            ?: try { deviceTokenProvider?.invoke() } catch (_: Exception) { null }
            ?: ""
        val payload = mapOf("topic" to cleanTopic, "device_token" to token)
        val useAuth = !httpClient.currentAuthToken().isNullOrBlank()
        try {
            httpClient.post("/api/notifications/topics/unsubscribe", body = payload, withAuth = useAuth)
        } catch (_: Exception) {
        }
    }

    override fun dispose() {
        cachedDeviceToken = null
    }
}

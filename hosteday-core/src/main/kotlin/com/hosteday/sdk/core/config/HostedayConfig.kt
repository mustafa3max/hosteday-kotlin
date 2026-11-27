package com.hosteday.sdk.core.config

import com.hosteday.sdk.core.url.HostedayUrlResolver
import kotlinx.serialization.json.*

data class HostedayConfig(
    val projectDomain: String? = null,
    val baseUrl: String? = null,
    val apiToken: String? = null,
    val pusherKey: String? = null,
    val realtimeHost: String? = null,
    val realtimeScheme: String = "wss",
    val realtimePort: Int? = null,
    val connectRealtime: Boolean = true,
    val appName: String? = null,
    val slug: String? = null,
    val environmentId: String? = null,
    val wsHost: String? = null,
    val wsPort: Int? = null,
    val wsScheme: String = "wss",
    val wsKey: String? = null,
    val wsChannel: String? = null,
    val pushNotificationsEnabled: Boolean = true,
    val realtimeWebsocketsEnabled: Boolean = true,
    val firebaseProjectId: String? = null,
    val firebaseApiKey: String? = null,
    val firebaseAppId: String? = null,
    val firebaseMessagingSenderId: String? = null,
    val defaultNotificationTopic: String? = null,
    val features: HostedayFeatures = HostedayFeatures(
        pushNotifications = pushNotificationsEnabled,
        realtimeWebsockets = realtimeWebsocketsEnabled
    ),
    val options: Map<String, Any?> = emptyMap()
) {
    init {
        require(!projectDomain.isNullOrBlank() || !baseUrl.isNullOrBlank()) {
            "Either projectDomain or baseUrl must be specified in hosteday_config.json."
        }
    }

    val effectivePusherKey: String?
        get() = pusherKey ?: wsKey

    val effectiveRealtimeHost: String?
        get() = realtimeHost ?: wsHost

    val urlResolver: HostedayUrlResolver by lazy {
        HostedayUrlResolver(this)
    }

    val apiBaseUrl: String by lazy {
        urlResolver.apiBaseUrl
    }

    val effectiveRealtimePort: Int
        get() = realtimePort ?: wsPort ?: if (realtimeScheme.lowercase() == "wss") 443 else 80

    companion object {
        fun fromMap(map: Map<String, Any?>): HostedayConfig {
            val appName = map["app_name"]?.toString() ?: map["appName"]?.toString()
            val slug = map["slug"]?.toString()
            val projectDomain = map[HostedayOptionKeys.PROJECT_DOMAIN]?.toString() ?: map["projectDomain"]?.toString()
            val baseUrl = map[HostedayOptionKeys.BASE_URL]?.toString() ?: map["baseUrl"]?.toString() ?: map["base_url"]?.toString()
            val apiToken = map[HostedayOptionKeys.API_TOKEN]?.toString() ?: map["apiToken"]?.toString() ?: map["api_token"]?.toString()
            val envId = map["environment_id"]?.toString() ?: map["environmentId"]?.toString()

            val pusherKey = map[HostedayOptionKeys.PUSHER_KEY]?.toString()
                ?: map[HostedayOptionKeys.REALTIME_APP_KEY]?.toString()
                ?: map["pusherKey"]?.toString()
                ?: map["pusher_key"]?.toString()
                ?: map["ws_key"]?.toString()
                ?: map["wsKey"]?.toString()

            val realtimeHost = map[HostedayOptionKeys.REALTIME_HOST]?.toString()
                ?: map["realtimeHost"]?.toString()
                ?: map["realtime_host"]?.toString()
                ?: map["ws_host"]?.toString()
                ?: map["wsHost"]?.toString()

            val realtimeScheme = map[HostedayOptionKeys.REALTIME_SCHEME]?.toString()
                ?: map["realtimeScheme"]?.toString()
                ?: map["realtime_scheme"]?.toString()
                ?: map["ws_scheme"]?.toString()
                ?: map["wsScheme"]?.toString()
                ?: "wss"

            val realtimePort = (map[HostedayOptionKeys.REALTIME_PORT] as? Number)?.toInt()
                ?: map[HostedayOptionKeys.REALTIME_PORT]?.toString()?.toIntOrNull()
                ?: map["realtimePort"]?.toString()?.toIntOrNull()
                ?: map["realtime_port"]?.toString()?.toIntOrNull()
                ?: map["ws_port"]?.toString()?.toIntOrNull()
                ?: map["wsPort"]?.toString()?.toIntOrNull()

            val connectRealtime = (map[HostedayOptionKeys.CONNECT_REALTIME] as? Boolean)
                ?: map[HostedayOptionKeys.CONNECT_REALTIME]?.toString()?.toBooleanStrictOrNull()
                ?: true

            val pushNotifs = (map[HostedayOptionKeys.PUSH_NOTIFICATIONS] as? Boolean)
                ?: map["push_notifications"]?.toString()?.toBooleanStrictOrNull()
                ?: map["notifications_enabled"]?.toString()?.toBooleanStrictOrNull()
                ?: map[HostedayOptionKeys.PUSH_NOTIFICATIONS]?.toString()?.toBooleanStrictOrNull()
                ?: true

            val realtimeWs = (map[HostedayOptionKeys.REALTIME_WEBSOCKETS] as? Boolean)
                ?: map["realtime_websockets"]?.toString()?.toBooleanStrictOrNull()
                ?: map[HostedayOptionKeys.REALTIME_WEBSOCKETS]?.toString()?.toBooleanStrictOrNull()
                ?: true

            val dbMgmt = (map[HostedayOptionKeys.DATABASE_MANAGEMENT] as? Boolean)
                ?: map[HostedayOptionKeys.DATABASE_MANAGEMENT]?.toString()?.toBooleanStrictOrNull()
                ?: true

            val firebaseProjectId = map["firebase_project_id"]?.toString() ?: map["firebaseProjectId"]?.toString()
            val firebaseApiKey = map["firebase_api_key"]?.toString() ?: map["firebaseApiKey"]?.toString()
            val firebaseAppId = map["firebase_app_id"]?.toString() ?: map["firebaseAppId"]?.toString()
            val firebaseSenderId = map["firebase_messaging_sender_id"]?.toString() ?: map["firebaseMessagingSenderId"]?.toString()
            val defaultNotificationTopic = map["default_notification_topic"]?.toString() ?: map["defaultNotificationTopic"]?.toString()
            val wsChannel = map["ws_channel"]?.toString() ?: map["wsChannel"]?.toString()

            return HostedayConfig(
                appName = appName,
                slug = slug,
                projectDomain = projectDomain,
                baseUrl = baseUrl,
                apiToken = apiToken,
                environmentId = envId,
                pusherKey = pusherKey,
                realtimeHost = realtimeHost,
                realtimeScheme = realtimeScheme,
                realtimePort = realtimePort,
                connectRealtime = connectRealtime,
                wsHost = realtimeHost,
                wsPort = realtimePort,
                wsScheme = realtimeScheme,
                wsKey = pusherKey,
                wsChannel = wsChannel,
                pushNotificationsEnabled = pushNotifs,
                realtimeWebsocketsEnabled = realtimeWs,
                firebaseProjectId = firebaseProjectId,
                firebaseApiKey = firebaseApiKey,
                firebaseAppId = firebaseAppId,
                firebaseMessagingSenderId = firebaseSenderId,
                defaultNotificationTopic = defaultNotificationTopic,
                features = HostedayFeatures(
                    pushNotifications = pushNotifs,
                    realtimeWebsockets = realtimeWs,
                    databaseManagement = dbMgmt
                ),
                options = map
            )
        }

        fun fromJsonObject(jsonObject: JsonObject): HostedayConfig {
            val map = mutableMapOf<String, Any?>()
            for ((key, value) in jsonObject) {
                map[key] = when (value) {
                    is JsonPrimitive -> {
                        if (value.isString) value.content
                        else value.booleanOrNull ?: value.longOrNull ?: value.doubleOrNull
                    }
                    else -> value.toString()
                }
            }
            return fromMap(map)
        }

        fun fromJsonString(jsonString: String): HostedayConfig {
            val jsonObject = Json.parseToJsonElement(jsonString).jsonObject
            return fromJsonObject(jsonObject)
        }
    }
}

package com.hosteday.sdk.android

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.core.HostedayClient
import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.notifications.HostedayNotificationClient
import com.hosteday.sdk.realtime.HostedayRealtimeClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object HostedayAndroid {

    private const val TAG = "HostedayAndroid"

    suspend fun initialize(
        context: Context,
        customOkHttpClient: OkHttpClient? = null
    ): HostedayClient {
        val appContext = context.applicationContext
        val config = loadConfigFromAssets(appContext)

        val authStorage = EncryptedHostedayAuthStorage(appContext)
        val connectivity = AndroidHostedayConnectivity(appContext, checkUrl = config.apiBaseUrl)

        val persistentDeviceId = getOrCreatePersistentDeviceId(appContext)
        val deviceName = getDeviceName()

        val appClient = Hosteday.initializeApp(
            config = config,
            authStorage = authStorage,
            connectivity = connectivity,
            customOkHttpClient = customOkHttpClient,
            realtimeClientFactory = { client ->
                HostedayRealtimeClient(client.config, client.httpClient)
            },
            notificationClientFactory = { client ->
                val notificationClient = HostedayNotificationClient(client.httpClient)
                notificationClient.defaultDeviceId = persistentDeviceId
                notificationClient.defaultDeviceName = deviceName
                notificationClient.defaultDeviceType = "android"
                notificationClient.deviceTokenProvider = { fetchFcmToken(appContext) }
                notificationClient.onSubscribeToTopic = { topic ->
                    subscribeFirebaseTopic(appContext, topic)
                }
                notificationClient.onUnsubscribeFromTopic = { topic ->
                    unsubscribeFirebaseTopic(appContext, topic)
                }
                notificationClient
            }
        )

        syncFcmTokenIfAvailable(appContext, config)

        return appClient
    }

    private fun getOrCreatePersistentDeviceId(context: Context): String {
        val prefs = context.getSharedPreferences("hosteday_device_info_prefs", Context.MODE_PRIVATE)
        var deviceId = prefs.getString("hosteday.notifications.device_id", null)
        if (deviceId.isNullOrBlank()) {
            deviceId = UUID.randomUUID().toString()
            prefs.edit().putString("hosteday.notifications.device_id", deviceId).apply()
        }
        return deviceId
    }

    private fun getDeviceName(): String {
        val manufacturer = Build.MANUFACTURER ?: ""
        val model = Build.MODEL ?: ""
        return if (model.startsWith(manufacturer, ignoreCase = true)) {
            model.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        } else {
            "${manufacturer.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }} $model".trim()
        }
    }

    private fun syncFcmTokenIfAvailable(context: Context, config: HostedayConfig) {
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                val defaultTopic = config.defaultNotificationTopic?.takeIf { it.isNotBlank() } ?: "all"
                FirebaseMessaging.getInstance().token
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val token = task.result
                            if (!token.isNullOrBlank()) {
                                CoroutineScope(Dispatchers.IO).launch {
                                    try {
                                        Hosteday.notifications?.syncDeviceToken(token)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "FCM token initial sync error: ${e.message}")
                                    }
                                    try {
                                        Hosteday.notifications?.subscribeToTopic(defaultTopic)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Default topic '$defaultTopic' subscription error: ${e.message}")
                                    }
                                }
                            }
                        }
                    }
            }
        } catch (e: Exception) {
            Log.d(TAG, "FirebaseApp not initialized: ${e.message}")
        }
    }

    private suspend fun fetchFcmToken(context: Context): String? {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        return suspendCancellableCoroutine { cont ->
            try {
                FirebaseMessaging.getInstance().token
                    .addOnCompleteListener { task ->
                        if (!cont.isActive) return@addOnCompleteListener
                        if (task.isSuccessful) {
                            cont.resume(task.result)
                        } else {
                            Log.e(TAG, "Failed to fetch FCM token: ${task.exception?.message}")
                            cont.resume(null)
                        }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "FirebaseMessaging.getInstance().token error: ${e.message}")
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private suspend fun subscribeFirebaseTopic(context: Context, topic: String) {
        if (FirebaseApp.getApps(context).isEmpty()) return
        suspendCancellableCoroutine<Unit> { cont ->
            FirebaseMessaging.getInstance().subscribeToTopic(topic)
                .addOnCompleteListener { task ->
                    if (!cont.isActive) return@addOnCompleteListener
                    if (task.isSuccessful) {
                        Log.d(TAG, "Subscribed to FCM topic '$topic'")
                        cont.resume(Unit)
                    } else {
                        val err = task.exception ?: RuntimeException("Failed to subscribe to FCM topic '$topic'")
                        Log.e(TAG, "Failed to subscribe to FCM topic '$topic': ${err.message}", err)
                        cont.resumeWithException(err)
                    }
                }
        }
    }

    private suspend fun unsubscribeFirebaseTopic(context: Context, topic: String) {
        if (FirebaseApp.getApps(context).isEmpty()) return
        suspendCancellableCoroutine<Unit> { cont ->
            FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
                .addOnCompleteListener { task ->
                    if (!cont.isActive) return@addOnCompleteListener
                    if (task.isSuccessful) {
                        Log.d(TAG, "Unsubscribed from FCM topic '$topic'")
                        cont.resume(Unit)
                    } else {
                        val err = task.exception ?: RuntimeException("Failed to unsubscribe from FCM topic '$topic'")
                        Log.e(TAG, "Failed to unsubscribe from FCM topic '$topic': ${err.message}", err)
                        cont.resumeWithException(err)
                    }
                }
        }
    }

    private fun loadConfigFromAssets(context: Context): HostedayConfig {
        return try {
            val jsonString = context.assets.open("hosteday_config.json").bufferedReader().use { it.readText() }
            HostedayConfig.fromJsonString(jsonString)
        } catch (e: Exception) {
            throw IllegalStateException(
                "Missing or invalid configuration file 'hosteday_config.json' in app/src/main/assets/. " +
                "Please download hosteday_config.json from your HosteDay dashboard and place it in app/src/main/assets/hosteday_config.json",
                e
            )
        }
    }
}

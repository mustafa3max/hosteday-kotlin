package com.hosteday.sdk.notifications

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HostedayFcmHandler(
    private val notificationClient: HostedayNotificationClient,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    fun onNewToken(token: String) {
        scope.launch {
            try {
                notificationClient.registerDeviceToken(token, provider = "fcm")
            } catch (_: Exception) {
            }
        }
    }
}

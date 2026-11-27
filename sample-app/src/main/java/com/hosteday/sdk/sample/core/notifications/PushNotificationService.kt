package com.hosteday.sdk.sample.core.notifications

import com.hosteday.sdk.core.Hosteday

class PushNotificationService {
    suspend fun registerDeviceToken(token: String) {
        Hosteday.notifications?.registerDeviceToken(token, provider = "fcm")
    }

    suspend fun unregisterDeviceToken() {
        Hosteday.notifications?.unregisterDeviceToken(action = "unlink", logoutOnly = false)
    }
}

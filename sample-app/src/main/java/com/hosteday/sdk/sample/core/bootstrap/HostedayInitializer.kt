package com.hosteday.sdk.sample.core.bootstrap

import android.content.Context
import com.hosteday.sdk.android.HostedayAndroid
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.core.HostedayClient

object HostedayInitializer {

    suspend fun initialize(context: Context): HostedayClient {
        if (Hosteday.isInitialized) {
            return Hosteday.client
        }
        return HostedayAndroid.initialize(context = context.applicationContext)
    }
}

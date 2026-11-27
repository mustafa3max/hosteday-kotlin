package com.hosteday.sdk.core.connectivity

import kotlinx.coroutines.flow.StateFlow

interface HostedayConnectivity {
    val isOnline: StateFlow<Boolean>
    fun onNetworkResult(success: Boolean)
    fun dispose()
}

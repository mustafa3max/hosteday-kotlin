package com.hosteday.sdk.core.http

import com.hosteday.sdk.core.auth.HostedayAuthStorage

class HostedayCombinedTokenProvider(
    private val authStorage: HostedayAuthStorage,
    private val staticApiToken: String?
) {
    fun getAuthToken(): String? {
        return authStorage.getToken()
    }

    fun getApiToken(): String? {
        return staticApiToken
    }
}

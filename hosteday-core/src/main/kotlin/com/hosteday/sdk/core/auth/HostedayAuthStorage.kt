package com.hosteday.sdk.core.auth

import com.hosteday.sdk.core.models.HostedayUser

interface HostedayAuthStorage {
    fun getToken(): String?
    fun setToken(token: String?)
    fun getUser(): HostedayUser?
    fun setUser(user: HostedayUser?)
    fun clear()
}

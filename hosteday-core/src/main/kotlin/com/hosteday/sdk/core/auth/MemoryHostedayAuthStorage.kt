package com.hosteday.sdk.core.auth

import com.hosteday.sdk.core.models.HostedayUser

class MemoryHostedayAuthStorage : HostedayAuthStorage {
    @Volatile
    private var token: String? = null

    @Volatile
    private var user: HostedayUser? = null

    override fun getToken(): String? = token

    override fun setToken(token: String?) {
        this.token = token
    }

    override fun getUser(): HostedayUser? = user

    override fun setUser(user: HostedayUser?) {
        this.user = user
    }

    override fun clear() {
        token = null
        user = null
    }
}

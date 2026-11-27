package com.hosteday.sdk.core.auth

import com.hosteday.sdk.core.http.HostedayHttpClient
import com.hosteday.sdk.core.models.HostedayAuthResponse
import com.hosteday.sdk.core.models.HostedayUser
import com.hosteday.sdk.core.utils.KotlinBase64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class HostedayAuth(
    val httpClient: HostedayHttpClient,
    val authStorage: HostedayAuthStorage
) {
    private val _authState = MutableStateFlow<HostedayUser?>(authStorage.getUser())
    val authStateChanges: StateFlow<HostedayUser?> = _authState.asStateFlow()

    private val _idToken = MutableStateFlow<String?>(authStorage.getToken())
    val idTokenChanges: StateFlow<String?> = _idToken.asStateFlow()

    private val _userState = MutableStateFlow<HostedayUser?>(authStorage.getUser())
    val userChanges: StateFlow<HostedayUser?> = _userState.asStateFlow()

    val currentUser: HostedayUser?
        get() = _userState.value

    var onSessionActivated: (suspend (HostedayUser) -> Unit)? = null
    var onBeforeSignOut: (suspend () -> Unit)? = null
    var onSessionCleared: (() -> Unit)? = null

    suspend fun signInWithEmailAndPassword(email: String, password: String): HostedayAuthResponse {
        val body = mapOf("email" to email, "password" to password)
        val rawJson = httpClient.post("/api/auth/login", body = body, withAuth = false)
        val response = HostedayAuthResponse.fromJsonObject(rawJson)

        saveSession(response.token, response.user)
        onSessionActivated?.invoke(response.user)
        return response
    }

    suspend fun createUserWithEmailAndPassword(email: String, password: String, name: String): HostedayAuthResponse {
        val body = mapOf("email" to email, "password" to password, "name" to name)
        val rawJson = httpClient.post("/api/auth/register", body = body, withAuth = false)
        val response = HostedayAuthResponse.fromJsonObject(rawJson)

        saveSession(response.token, response.user)
        onSessionActivated?.invoke(response.user)
        return response
    }

    suspend fun signOut() {
        try {
            onBeforeSignOut?.invoke()
        } catch (_: Exception) {
            // Error isolation on before sign out hook
        }

        try {
            httpClient.post("/api/logout", body = null, withAuth = true)
        } catch (_: Exception) {
            // Clear local session unconditionally even if network call fails
        } finally {
            clearSession()
            onSessionCleared?.invoke()
        }
    }

    suspend fun reload(): HostedayUser {
        val rawJson = httpClient.get("/api/user", withAuth = true)
        val userObj = if (rawJson.containsKey("user") && rawJson["user"] is JsonObject) {
            rawJson["user"]!!.jsonObject
        } else if (rawJson.containsKey("data") && rawJson["data"] is JsonObject) {
            rawJson["data"]!!.jsonObject
        } else {
            rawJson
        }

        val user = HostedayUser.fromJsonObject(userObj)
        authStorage.setUser(user)
        _authState.value = user
        _userState.value = user
        return user
    }

    suspend fun updateProfile(name: String? = null, extraFields: Map<String, Any?> = emptyMap()): HostedayUser {
        val body = mutableMapOf<String, Any?>()
        if (name != null) body["name"] = name
        body.putAll(extraFields)

        val rawJson = httpClient.put("/api/user", body = body, withAuth = true)
        val userObj = if (rawJson.containsKey("user") && rawJson["user"] is JsonObject) {
            rawJson["user"]!!.jsonObject
        } else if (rawJson.containsKey("data") && rawJson["data"] is JsonObject) {
            rawJson["data"]!!.jsonObject
        } else {
            rawJson
        }

        val updatedUser = HostedayUser.fromJsonObject(userObj)
        authStorage.setUser(updatedUser)
        _authState.value = updatedUser
        _userState.value = updatedUser
        return updatedUser
    }

    suspend fun updateAvatar(bytes: ByteArray, fileExtension: String = "png"): HostedayUser {
        val base64Str = KotlinBase64.encode(bytes)
        return updateAvatar(base64Data = base64Str, fileExtension = fileExtension)
    }

    suspend fun updateAvatar(base64Data: String, fileExtension: String = "png"): HostedayUser {
        val cleanBase64 = base64Data
            .substringAfter("base64,")
            .replace("\r", "")
            .replace("\n", "")

        val cleanExt = fileExtension.removePrefix(".")

        val body = mapOf(
            "bytes" to cleanBase64,
            "avatar" to cleanBase64,
            "base64" to cleanBase64,
            "data" to cleanBase64,
            "extension" to cleanExt,
            "ext" to cleanExt,
            "format" to cleanExt
        )

        val rawJson = httpClient.post("/api/user/avatar", body = body, withAuth = true)
        val userObj = if (rawJson.containsKey("user") && rawJson["user"] is JsonObject) {
            rawJson["user"]!!.jsonObject
        } else if (rawJson.containsKey("data") && rawJson["data"] is JsonObject) {
            rawJson["data"]!!.jsonObject
        } else {
            rawJson
        }

        val updatedUser = HostedayUser.fromJsonObject(userObj)
        authStorage.setUser(updatedUser)
        _authState.value = updatedUser
        _userState.value = updatedUser
        return updatedUser
    }

    suspend fun deleteUser() {
        try {
            httpClient.delete("/api/user", body = null, withAuth = true)
        } finally {
            clearSession()
            onSessionCleared?.invoke()
        }
    }

    suspend fun sendPasswordResetEmail(email: String) {
        val body = mapOf("email" to email)
        httpClient.post("/api/auth/forgot-password", body = body, withAuth = false)
    }

    suspend fun sendCurrentUserPasswordResetEmail() {
        httpClient.post("/api/user/password-reset-email", body = null, withAuth = true)
    }

    suspend fun sendEmailVerification() {
        httpClient.post("/api/email/verification-notification", body = null, withAuth = true)
    }

    fun saveSession(token: String, user: HostedayUser) {
        authStorage.setToken(token)
        authStorage.setUser(user)
        _authState.value = user
        _idToken.value = token
        _userState.value = user
    }

    fun clearSession() {
        authStorage.clear()
        _authState.value = null
        _idToken.value = null
        _userState.value = null
    }

    fun dispose() {
        // Clear references
        onSessionActivated = null
        onBeforeSignOut = null
        onSessionCleared = null
    }
}

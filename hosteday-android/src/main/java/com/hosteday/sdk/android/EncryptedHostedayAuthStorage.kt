package com.hosteday.sdk.android

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.hosteday.sdk.core.auth.HostedayAuthStorage
import com.hosteday.sdk.core.models.HostedayUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class EncryptedHostedayAuthStorage(private val context: Context) : HostedayAuthStorage {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val prefs: SharedPreferences by lazy {
        val appContext = context.applicationContext
        try {
            createEncryptedSharedPreferences(appContext)
        } catch (e: Exception) {
            try {
                // If Keystore key or file is corrupted on emulator/device, reset file and retry
                appContext.deleteSharedPreferences(PREF_FILE_NAME)
                createEncryptedSharedPreferences(appContext)
            } catch (_: Exception) {
                appContext.getSharedPreferences(FALLBACK_PREF_FILE_NAME, Context.MODE_PRIVATE)
            }
        }
    }

    private fun createEncryptedSharedPreferences(appContext: Context): SharedPreferences {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        return EncryptedSharedPreferences.create(
            PREF_FILE_NAME,
            masterKeyAlias,
            appContext,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override fun getToken(): String? = runBlocking(Dispatchers.IO) {
        try {
            prefs.getString(KEY_TOKEN, null)
        } catch (_: Exception) {
            null
        }
    }

    override fun setToken(token: String?) {
        runBlocking(Dispatchers.IO) {
            try {
                if (token == null) {
                    prefs.edit().remove(KEY_TOKEN).commit()
                } else {
                    prefs.edit().putString(KEY_TOKEN, token).commit()
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun getUser(): HostedayUser? = runBlocking(Dispatchers.IO) {
        val userJsonStr = try {
            prefs.getString(KEY_USER, null)
        } catch (_: Exception) {
            null
        } ?: return@runBlocking null

        return@runBlocking try {
            val jsonObject = json.parseToJsonElement(userJsonStr).jsonObject
            HostedayUser.fromJsonObject(jsonObject)
        } catch (_: Exception) {
            null
        }
    }

    override fun setUser(user: HostedayUser?) {
        runBlocking(Dispatchers.IO) {
            try {
                if (user == null) {
                    prefs.edit().remove(KEY_USER).commit()
                } else {
                    val jsonStr = user.rawJson.toString()
                    prefs.edit().putString(KEY_USER, jsonStr).commit()
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun clear() {
        runBlocking(Dispatchers.IO) {
            try {
                prefs.edit().clear().commit()
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        private const val PREF_FILE_NAME = "hosteday_encrypted_auth_prefs"
        private const val FALLBACK_PREF_FILE_NAME = "hosteday_auth_fallback_prefs"
        private const val KEY_TOKEN = "hosteday_auth_token"
        private const val KEY_USER = "hosteday_auth_user"
    }
}

package com.hosteday.sdk.sample.features.settings.viewmodels

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.core.exceptions.HostedayException
import com.hosteday.sdk.sample.core.localization.AppStrings
import com.hosteday.sdk.sample.core.viewmodels.BaseHostedayViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel : BaseHostedayViewModel() {

    private val _fcmToken = MutableStateFlow("")
    val fcmToken: StateFlow<String> = _fcmToken.asStateFlow()

    private val _lastNotificationResponse = MutableStateFlow<String?>(null)
    val lastNotificationResponse: StateFlow<String?> = _lastNotificationResponse.asStateFlow()

    private val _isSubscribedToAllTopic = MutableStateFlow(true)
    val isSubscribedToAllTopic: StateFlow<Boolean> = _isSubscribedToAllTopic.asStateFlow()

    init {
        fetchFcmToken()
    }

    fun fetchFcmToken() {
        try {
            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val token = task.result
                        if (!token.isNullOrBlank()) {
                            _fcmToken.value = token
                            Log.d(TAG, "Retrieved real FCM token: $token")
                        }
                    } else {
                        val errMsg = task.exception?.message ?: "Unknown error"
                        Log.e(TAG, "Failed to retrieve FCM token: $errMsg", task.exception)
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "FirebaseMessaging unavailable: ${e.message}", e)
        }
    }

    fun updateFcmToken(newToken: String) {
        _fcmToken.value = newToken
    }

    fun syncDeviceToken(strings: AppStrings) {
        executeSafely(strings, strings.tokenSyncedSuccess) {
            Hosteday.notifications?.registerDeviceToken(_fcmToken.value, provider = "fcm")
        }
    }

    fun unregisterDeviceToken(strings: AppStrings) {
        executeSafely(strings, strings.tokenUnregisteredSuccess) {
            Hosteday.notifications?.unregisterDeviceToken(action = "unlink", logoutOnly = false)
        }
    }

    fun toggleAllTopicSubscription(strings: AppStrings) {
        val currentlySubscribed = _isSubscribedToAllTopic.value
        val successMsg = if (currentlySubscribed) {
            strings.topicUnsubscribedSuccess
        } else {
            strings.topicSubscribedSuccess
        }
        executeSafely(strings, successMsg) {
            if (currentlySubscribed) {
                Hosteday.notifications?.unsubscribeFromTopic("all")
                _isSubscribedToAllTopic.value = false
            } else {
                Hosteday.notifications?.subscribeToTopic("all")
                _isSubscribedToAllTopic.value = true
            }
        }
    }

    fun sendTestNotification(strings: AppStrings) {
        val currentUserId = Hosteday.auth.currentUser?.id
        viewModelScope.launch {
            setLoading(true)
            clearMessages()
            _lastNotificationResponse.value = null
            try {
                val client = Hosteday.notifications
                    ?: throw IllegalStateException("Notification client is not initialized.")

                val response = client.sendNotification(
                    targetToken = _fcmToken.value,
                    title = "HosteDay Alert",
                    body = "Test push notification from HosteDay SDK.",
                    recipientUserId = currentUserId
                )

                val details = "HTTP Status: 200 OK\nResponse Body: $response"
                Log.d(TAG, "Test notification response -> $details")
                _lastNotificationResponse.value = details
                setSuccessMessage("${strings.testNotificationSent}\n$details")
            } catch (e: HostedayException) {
                val extraDetails = buildString {
                    if (e.statusCode == 404) {
                        append(strings.testNotification404Hint)
                        append("\n\n")
                    }
                    append("HTTP Status: ${e.statusCode}\n")
                    append("Response Body: ${e.message}")
                    if (!e.displayMessage.isNullOrBlank() && e.displayMessage != e.message) {
                        append("\nDisplay Message: ${e.displayMessage}")
                    }
                    if (e.validationErrors.isNotEmpty()) {
                        append("\nValidation Errors: ${e.validationErrors}")
                    }
                }
                Log.e(TAG, "Test notification failed -> $extraDetails", e)
                _lastNotificationResponse.value = extraDetails
                setErrorMessage(extraDetails)
            } catch (e: Exception) {
                val details = "HTTP Status: N/A\nResponse Body: ${e.message ?: e::class.simpleName}"
                Log.e(TAG, "Test notification error -> $details", e)
                _lastNotificationResponse.value = details
                setErrorMessage(details)
            } finally {
                setLoading(false)
            }
        }
    }

    companion object {
        private const val TAG = "SettingsViewModel"
    }
}

package com.hosteday.sdk.sample.features.auth.viewmodels

import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.core.localization.AppStrings
import com.hosteday.sdk.sample.core.navigation.AuthScreenRoute
import com.hosteday.sdk.sample.core.viewmodels.BaseHostedayViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthViewModel : BaseHostedayViewModel() {

    private val _route = MutableStateFlow(AuthScreenRoute.LOGIN)
    val route: StateFlow<AuthScreenRoute> = _route.asStateFlow()

    fun navigateTo(route: AuthScreenRoute) {
        clearMessages()
        _route.value = route
    }

    fun signIn(email: String, password: String, strings: AppStrings) {
        if (email.isBlank() || password.isBlank()) {
            return
        }
        executeSafely(strings, strings.signInSuccess) {
            val response = Hosteday.auth.signInWithEmailAndPassword(email.trim(), password)
            try {
                Hosteday.notifications?.syncDeviceToken(accessToken = response.token)
            } catch (_: Exception) {
            }
        }
    }

    fun signUp(email: String, password: String, name: String, strings: AppStrings) {
        if (email.isBlank() || password.isBlank() || name.isBlank()) {
            return
        }
        executeSafely(strings, strings.signUpSuccess) {
            val response = Hosteday.auth.createUserWithEmailAndPassword(email.trim(), password, name.trim())
            try {
                Hosteday.notifications?.syncDeviceToken(accessToken = response.token)
            } catch (_: Exception) {
            }
        }
    }

    fun sendPasswordReset(email: String, strings: AppStrings) {
        if (email.isBlank()) {
            return
        }
        executeSafely(strings, strings.passwordResetSent) {
            Hosteday.auth.sendPasswordResetEmail(email.trim())
        }
    }
}

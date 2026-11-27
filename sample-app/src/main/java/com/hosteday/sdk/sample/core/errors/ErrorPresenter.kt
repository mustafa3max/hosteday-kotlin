package com.hosteday.sdk.sample.core.errors

import com.hosteday.sdk.core.exceptions.HostedayAuthException
import com.hosteday.sdk.core.exceptions.HostedayException
import com.hosteday.sdk.core.exceptions.HostedayNetworkException
import com.hosteday.sdk.sample.core.localization.AppStrings

object ErrorPresenter {

    fun formatError(e: Throwable, strings: AppStrings): String {
        return when (e) {
            is HostedayAuthException -> {
                e.displayMessage
                    ?: e.validationErrors.values.firstOrNull()?.firstOrNull()
                    ?: e.message
            }
            is HostedayNetworkException -> {
                strings.noInternetConnection
            }
            is HostedayException -> {
                e.displayMessage
                    ?: e.validationErrors.values.firstOrNull()?.firstOrNull()
                    ?: e.message
            }
            else -> {
                e.message ?: strings.unknownError
            }
        }
    }
}

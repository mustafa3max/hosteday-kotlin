package com.hosteday.sdk.core.exceptions

class HostedayAuthException(
    val errorCode: String,
    message: String,
    statusCode: Int = 401,
    validationErrors: Map<String, List<String>> = emptyMap(),
    displayMessage: String? = null,
    cause: Throwable? = null
) : HostedayException(
    statusCode = statusCode,
    message = message,
    validationErrors = validationErrors,
    displayMessage = displayMessage,
    cause = cause
)

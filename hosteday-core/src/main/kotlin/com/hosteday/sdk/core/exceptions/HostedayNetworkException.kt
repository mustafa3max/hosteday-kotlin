package com.hosteday.sdk.core.exceptions

class HostedayNetworkException(
    message: String,
    cause: Throwable? = null
) : HostedayException(
    statusCode = 0,
    message = message,
    cause = cause
)

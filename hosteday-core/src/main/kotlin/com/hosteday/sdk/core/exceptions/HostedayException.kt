package com.hosteday.sdk.core.exceptions

open class HostedayException(
    val statusCode: Int = 0,
    override val message: String,
    val validationErrors: Map<String, List<String>> = emptyMap(),
    val displayMessage: String? = null,
    cause: Throwable? = null
) : Exception(message, cause)

package com.hosteday.sdk.core.http

data class HostedayFilter(
    val field: String,
    val values: List<String>
) {
    constructor(field: String, value: String) : this(field, listOf(value))
}

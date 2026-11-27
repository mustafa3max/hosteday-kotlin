package com.hosteday.sdk.sample.features.live_bidding.models

data class BidEventModel(
    val id: String,
    val bidderId: String = "",
    val bidderName: String,
    val amount: Double,
    val increment: Double = 0.0,
    val platform: String = "android",
    val timestamp: String
) {
    val numericId: Long?
        get() = id.toLongOrNull()

    val platformLabel: String
        get() = when (platform.lowercase()) {
            "android", "kotlin" -> "Android"
            "flutter", "dart" -> "Flutter"
            else -> platform.replaceFirstChar { it.uppercase() }
        }
}

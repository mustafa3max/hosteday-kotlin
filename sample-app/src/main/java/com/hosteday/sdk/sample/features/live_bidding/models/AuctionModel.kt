package com.hosteday.sdk.sample.features.live_bidding.models

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

data class AuctionModel(
    val id: String,
    val roomId: String,
    val title: String,
    val startingPrice: Double,
    val currentPrice: Double,
    val durationSeconds: Long,
    val status: String,
    val winnerId: String? = null,
    val winnerName: String? = null,
    val endsAt: String? = null,
    val endsAtMillis: Long? = null
) {
    val numericId: Long?
        get() = id.toLongOrNull()

    companion object {
        fun fromJsonObject(json: JsonObject, parseEndsAt: (String?) -> Long?): AuctionModel {
            val id = json["id"].asStringOrNull() ?: ""
            val roomId = json["room_id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: "auction.room"
            val title = json["title"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: "Auction #$id"
            val startingPrice = json["starting_price"].asDoubleOrNull() ?: 1000.0
            val currentPrice = json["current_price"].asDoubleOrNull() ?: startingPrice
            val durationSeconds = (json["duration_seconds"].asLongOrNull() ?: 120L).coerceAtLeast(10L)
            val status = json["status"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: "pending"
            val winnerId = json["winner_id"].asStringOrNull()?.takeIf { it.isNotBlank() }
            val winnerName = json["winner_name"].asStringOrNull()?.takeIf { it.isNotBlank() }
            val endsAt = json["ends_at"].asStringOrNull()?.takeIf { it.isNotBlank() }

            return AuctionModel(
                id = id,
                roomId = roomId,
                title = title,
                startingPrice = startingPrice,
                currentPrice = currentPrice,
                durationSeconds = durationSeconds,
                status = status,
                winnerId = winnerId,
                winnerName = winnerName,
                endsAt = endsAt,
                endsAtMillis = parseEndsAt(endsAt)
            )
        }

        private fun JsonElement?.asStringOrNull(): String? {
            val primitive = this as? JsonPrimitive ?: return null
            return primitive.contentOrNull
        }

        private fun JsonElement?.asDoubleOrNull(): Double? {
            val primitive = this as? JsonPrimitive ?: return null
            return primitive.doubleOrNull ?: primitive.contentOrNull?.trim()?.toDoubleOrNull()
        }

        private fun JsonElement?.asLongOrNull(): Long? {
            val primitive = this as? JsonPrimitive ?: return null
            return primitive.longOrNull
                ?: primitive.doubleOrNull?.toLong()
                ?: primitive.contentOrNull?.trim()?.toLongOrNull()
        }
    }
}

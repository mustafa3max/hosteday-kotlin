package com.hosteday.sdk.core.models

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

@Serializable(with = HostedayUserSerializer::class)
data class HostedayUser(
    val id: String,
    val email: String,
    val name: String,
    val avatarUrl: String? = null,
    val emailVerifiedAt: String? = null,
    val rawJson: JsonObject = JsonObject(emptyMap())
) {
    operator fun get(key: String): JsonElement? = rawJson[key]

    companion object {
        fun fromJsonObject(jsonObject: JsonObject): HostedayUser {
            val idStr = jsonObject["id"]?.jsonPrimitive?.contentOrNull
                ?: jsonObject["user_id"]?.jsonPrimitive?.contentOrNull
                ?: ""
            val emailStr = jsonObject["email"]?.jsonPrimitive?.contentOrNull ?: ""
            val nameStr = jsonObject["name"]?.jsonPrimitive?.contentOrNull
                ?: jsonObject["display_name"]?.jsonPrimitive?.contentOrNull
                ?: jsonObject["full_name"]?.jsonPrimitive?.contentOrNull
                ?: ""
            val avatarStr = jsonObject["avatar_url"]?.jsonPrimitive?.contentOrNull
                ?: jsonObject["photo_url"]?.jsonPrimitive?.contentOrNull
                ?: jsonObject["avatar"]?.jsonPrimitive?.contentOrNull
            val verifiedAtStr = jsonObject["email_verified_at"]?.jsonPrimitive?.contentOrNull

            return HostedayUser(
                id = idStr,
                email = emailStr,
                name = nameStr,
                avatarUrl = avatarStr,
                emailVerifiedAt = verifiedAtStr,
                rawJson = jsonObject
            )
        }
    }
}

object HostedayUserSerializer : KSerializer<HostedayUser> {
    override val descriptor: SerialDescriptor = JsonObject.serializer().descriptor

    override fun serialize(encoder: Encoder, value: HostedayUser) {
        JsonObject.serializer().serialize(encoder, value.rawJson)
    }

    override fun deserialize(decoder: Decoder): HostedayUser {
        val jsonObject = JsonObject.serializer().deserialize(decoder)
        return HostedayUser.fromJsonObject(jsonObject)
    }
}

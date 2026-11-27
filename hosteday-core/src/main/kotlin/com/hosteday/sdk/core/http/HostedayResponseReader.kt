package com.hosteday.sdk.core.http

import com.hosteday.sdk.core.exceptions.HostedayAuthException
import com.hosteday.sdk.core.exceptions.HostedayException
import com.hosteday.sdk.core.models.HostedayPage
import okhttp3.Response
import kotlinx.serialization.json.*

object HostedayResponseReader {

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseJsonObject(response: Response): JsonObject {
        val bodyString = response.body?.string() ?: ""
        val code = response.code

        if (!response.isSuccessful) {
            handleErrorResponse(code, bodyString)
        }

        if (bodyString.isBlank()) {
            return JsonObject(emptyMap())
        }

        return try {
            val jsonElement = jsonParser.parseToJsonElement(bodyString)
            if (jsonElement is JsonObject) {
                jsonElement
            } else {
                buildJsonObject { put("data", jsonElement) }
            }
        } catch (e: Exception) {
            if (response.isSuccessful) {
                JsonObject(emptyMap())
            } else {
                throw HostedayException(statusCode = code, message = "Failed to parse response: ${e.message}", cause = e)
            }
        }
    }

    fun <T> parsePage(
        response: Response,
        itemMapper: (JsonObject) -> T
    ): HostedayPage<T> {
        val rootJson = parseJsonObject(response)

        val success = rootJson["success"]?.jsonPrimitive?.booleanOrNull ?: true
        if (!success) {
            val msg = rootJson["message"]?.jsonPrimitive?.contentOrNull ?: "Page request failed."
            throw HostedayException(statusCode = response.code, message = msg)
        }

        val pageMetaObj = rootJson["meta"]?.jsonObject ?: rootJson

        val currentPage = pageMetaObj["current_page"]?.jsonPrimitive?.intOrNull
            ?: rootJson["current_page"]?.jsonPrimitive?.intOrNull
            ?: 1
        val perPage = pageMetaObj["per_page"]?.jsonPrimitive?.intOrNull
            ?: rootJson["per_page"]?.jsonPrimitive?.intOrNull
            ?: 15
        val total = pageMetaObj["total"]?.jsonPrimitive?.intOrNull
            ?: rootJson["total"]?.jsonPrimitive?.intOrNull
            ?: 0
        val lastPage = pageMetaObj["last_page"]?.jsonPrimitive?.intOrNull
            ?: rootJson["last_page"]?.jsonPrimitive?.intOrNull
            ?: 1

        require(currentPage >= 1) { "Invalid current_page in response: $currentPage" }
        require(perPage >= 1) { "Invalid per_page in response: $perPage" }

        val nextPageUrl = pageMetaObj["next_page_url"]?.jsonPrimitive?.contentOrNull
            ?: rootJson["next_page_url"]?.jsonPrimitive?.contentOrNull
        val prevPageUrl = pageMetaObj["prev_page_url"]?.jsonPrimitive?.contentOrNull
            ?: rootJson["prev_page_url"]?.jsonPrimitive?.contentOrNull

        val rawDataElement = rootJson["data"] ?: rootJson["items"]

        val itemsList = mutableListOf<T>()
        if (rawDataElement is JsonArray) {
            for (element in rawDataElement) {
                if (element is JsonObject) {
                    itemsList.add(itemMapper(element))
                }
            }
        }

        return HostedayPage(
            data = itemsList,
            currentPage = currentPage,
            perPage = perPage,
            total = total,
            lastPage = lastPage,
            nextPageUrl = nextPageUrl,
            prevPageUrl = prevPageUrl,
            rawJson = rootJson
        )
    }

    private fun handleErrorResponse(code: Int, bodyString: String): Nothing {
        var message = "HTTP $code Request Failed"
        var displayMessage: String? = null
        val validationErrors = mutableMapOf<String, List<String>>()

        if (bodyString.isNotBlank()) {
            try {
                val jsonElement = jsonParser.parseToJsonElement(bodyString)
                if (jsonElement is JsonObject) {
                    message = jsonElement["message"]?.jsonPrimitive?.contentOrNull
                        ?: jsonElement["error"]?.jsonPrimitive?.contentOrNull
                        ?: message

                    displayMessage = jsonElement["display_message"]?.jsonPrimitive?.contentOrNull
                        ?: jsonElement["user_message"]?.jsonPrimitive?.contentOrNull

                    val errorsElement = jsonElement["errors"]
                    if (errorsElement is JsonObject) {
                        for ((key, value) in errorsElement) {
                            if (value is JsonArray) {
                                validationErrors[key] = value.mapNotNull { it.jsonPrimitive.contentOrNull }
                            } else if (value is JsonPrimitive) {
                                validationErrors[key] = listOf(value.content)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val errorCode = when (code) {
            401 -> "unauthenticated"
            403 -> "unauthorized"
            404 -> "not-found"
            422 -> "validation-failed"
            else -> "http-$code"
        }

        if (code == 401 || code == 403 || code == 422) {
            throw HostedayAuthException(
                errorCode = errorCode,
                message = message,
                statusCode = code,
                validationErrors = validationErrors,
                displayMessage = displayMessage
            )
        } else {
            throw HostedayException(
                statusCode = code,
                message = message,
                validationErrors = validationErrors,
                displayMessage = displayMessage
            )
        }
    }
}

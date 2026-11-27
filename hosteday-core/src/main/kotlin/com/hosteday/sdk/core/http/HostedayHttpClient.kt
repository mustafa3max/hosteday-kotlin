package com.hosteday.sdk.core.http

import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.connectivity.HostedayConnectivity
import com.hosteday.sdk.core.exceptions.HostedayAuthException
import com.hosteday.sdk.core.exceptions.HostedayNetworkException
import com.hosteday.sdk.core.models.HostedayPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class HostedayHttpClient(
    val config: HostedayConfig,
    private val tokenProvider: HostedayCombinedTokenProvider,
    private val connectivity: HostedayConnectivity,
    val okHttpClient: OkHttpClient = defaultOkHttpClient()
) {
    companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val FORM_MEDIA_TYPE = "application/x-www-form-urlencoded".toMediaType()
        private val FIELD_REGEX = Regex("^[a-zA-Z0-9_]+$")

        fun defaultOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()
        }
    }

    private val json = Json { ignoreUnknownKeys = true }

    fun currentAuthToken(): String? = tokenProvider.getAuthToken()

    suspend fun get(
        endpoint: String,
        withAuth: Boolean = false,
        id: String? = null,
        search: String? = null,
        relationField: String? = null,
        relationValue: String? = null,
        filters: List<HostedayFilter>? = null
    ): JsonObject {
        val request = buildRequest("GET", endpoint, null, withAuth, id, search, relationField, relationValue, filters)
        return execute(request)
    }

    suspend fun <T> getPage(
        endpoint: String,
        withAuth: Boolean = false,
        search: String? = null,
        relationField: String? = null,
        relationValue: String? = null,
        filters: List<HostedayFilter>? = null,
        itemMapper: (JsonObject) -> T
    ): HostedayPage<T> {
        val request = buildRequest("GET", endpoint, null, withAuth, null, search, relationField, relationValue, filters)
        return executeForPage(request, itemMapper)
    }

    suspend fun post(
        endpoint: String,
        body: Any? = null,
        withAuth: Boolean = false,
        authTokenOverride: String? = null
    ): JsonObject {
        val requestBody = createJsonRequestBody(body)
        val request = buildRequest("POST", endpoint, requestBody, withAuth, authTokenOverride = authTokenOverride)
        return execute(request)
    }

    suspend fun post(
        endpoint: String,
        body: JsonObject,
        withAuth: Boolean = false,
        authTokenOverride: String? = null
    ): JsonObject {
        val requestBody = body.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = buildRequest("POST", endpoint, requestBody, withAuth, authTokenOverride = authTokenOverride)
        return execute(request)
    }

    suspend fun postForm(
        endpoint: String,
        formBody: Map<String, String>,
        withAuth: Boolean = false
    ): JsonObject {
        val builder = FormBody.Builder()
        for ((key, value) in formBody) {
            builder.add(key, value)
        }
        val request = buildRequest("POST", endpoint, builder.build(), withAuth)
        return execute(request)
    }

    suspend fun put(
        endpoint: String,
        body: Any? = null,
        withAuth: Boolean = false
    ): JsonObject {
        val requestBody = createJsonRequestBody(body)
        val request = buildRequest("PUT", endpoint, requestBody, withAuth)
        return execute(request)
    }

    suspend fun put(
        endpoint: String,
        body: JsonObject,
        withAuth: Boolean = false
    ): JsonObject {
        val requestBody = body.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = buildRequest("PUT", endpoint, requestBody, withAuth)
        return execute(request)
    }

    suspend fun patch(
        endpoint: String,
        body: Any? = null,
        withAuth: Boolean = false
    ): JsonObject {
        val requestBody = createJsonRequestBody(body)
        val request = buildRequest("PATCH", endpoint, requestBody, withAuth)
        return execute(request)
    }

    suspend fun patch(
        endpoint: String,
        body: JsonObject,
        withAuth: Boolean = false
    ): JsonObject {
        val requestBody = body.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = buildRequest("PATCH", endpoint, requestBody, withAuth)
        return execute(request)
    }

    suspend fun delete(
        endpoint: String,
        body: Any? = null,
        withAuth: Boolean = false,
        authTokenOverride: String? = null
    ): JsonObject {
        val requestBody = if (body != null) createJsonRequestBody(body) else RequestBody.create(null, ByteArray(0))
        val request = buildRequest("DELETE", endpoint, requestBody, withAuth, authTokenOverride = authTokenOverride)
        return execute(request)
    }

    suspend fun postMultipart(
        endpoint: String,
        fileParamName: String,
        fileName: String,
        fileBytes: ByteArray,
        mimeType: String,
        extraParams: Map<String, String> = emptyMap(),
        withAuth: Boolean = true
    ): JsonObject {
        val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
        for ((k, v) in extraParams) {
            builder.addFormDataPart(k, v)
        }
        val mediaType = mimeType.toMediaType()
        builder.addFormDataPart(fileParamName, fileName, fileBytes.toRequestBody(mediaType))

        val request = buildRequest("POST", endpoint, builder.build(), withAuth)
        return execute(request)
    }

    private fun buildRequest(
        method: String,
        endpoint: String,
        body: RequestBody?,
        withAuth: Boolean,
        id: String? = null,
        search: String? = null,
        relationField: String? = null,
        relationValue: String? = null,
        filters: List<HostedayFilter>? = null,
        authTokenOverride: String? = null
    ): Request {
        val authToken = if (withAuth) {
            val token = authTokenOverride?.takeIf { it.isNotBlank() } ?: tokenProvider.getAuthToken()
            if (token.isNullOrBlank()) {
                throw HostedayAuthException(
                    errorCode = "unauthenticated",
                    message = "Authentication token is required.",
                    statusCode = 401
                )
            }
            token
        } else null

        validateRelationAndFilters(id, relationField, relationValue, filters)

        val resolvedUrl = config.urlResolver.resolveUrl(endpoint)
        val urlBuilder = (if (id != null) {
            val encodedId = URLEncoder.encode(id, "UTF-8").replace("+", "%20")
            val baseUrlWithId = if (resolvedUrl.endsWith("/")) "$resolvedUrl$encodedId" else "$resolvedUrl/$encodedId"
            baseUrlWithId.toHttpUrl().newBuilder()
        } else {
            resolvedUrl.toHttpUrl().newBuilder()
        })

        if (!search.isNullOrBlank()) {
            urlBuilder.addQueryParameter("search", search.trim())
        }

        if (relationField != null && relationValue != null) {
            urlBuilder.addQueryParameter("relation_field", relationField)
            urlBuilder.addQueryParameter("relation_value", relationValue)
        }

        if (filters != null && id == null) {
            for (filter in filters) {
                val distinctValues = filter.values.distinct().take(100)
                if (distinctValues.size == 1) {
                    urlBuilder.addQueryParameter("filters[${filter.field}]", distinctValues.first())
                } else {
                    for (valItem in distinctValues) {
                        urlBuilder.addQueryParameter("filters[${filter.field}][]", valItem)
                    }
                }
            }
        }

        val finalUrl = urlBuilder.build()

        val requestBuilder = Request.Builder()
            .url(finalUrl)
            .header("Accept", "application/json")

        if (body != null && body.contentType()?.subtype == "json") {
            requestBuilder.header("Content-Type", "application/json")
        }

        val apiToken = tokenProvider.getApiToken()
        if (!apiToken.isNullOrBlank()) {
            requestBuilder.header("X-Api-Token", apiToken)
        }

        if (authToken != null) {
            requestBuilder.header("Authorization", "Bearer $authToken")
        }

        when (method.uppercase()) {
            "GET" -> requestBuilder.get()
            "POST" -> requestBuilder.post(body ?: RequestBody.create(null, ByteArray(0)))
            "PUT" -> requestBuilder.put(body ?: RequestBody.create(null, ByteArray(0)))
            "PATCH" -> requestBuilder.patch(body ?: RequestBody.create(null, ByteArray(0)))
            "DELETE" -> requestBuilder.delete(body)
            else -> requestBuilder.method(method, body)
        }

        return requestBuilder.build()
    }

    private fun validateRelationAndFilters(
        id: String?,
        relationField: String?,
        relationValue: String?,
        filters: List<HostedayFilter>?
    ) {
        if ((relationField != null && relationValue == null) || (relationField == null && relationValue != null)) {
            throw IllegalArgumentException("relationField and relationValue must both be specified or both be null.")
        }

        if (filters != null) {
            if (id != null) {
                throw IllegalArgumentException("Filters are only allowed for index GET requests (where id is null).")
            }
            if (filters.size > 20) {
                throw IllegalArgumentException("Maximum of 20 filters allowed.")
            }
            for (filter in filters) {
                if (!FIELD_REGEX.matches(filter.field)) {
                    throw IllegalArgumentException("Filter field '${filter.field}' must match pattern ^[a-zA-Z0-9_]+$")
                }
            }
        }
    }

    private fun createJsonRequestBody(body: Any?): RequestBody {
        if (body == null) return "".toRequestBody(JSON_MEDIA_TYPE)
        return when (body) {
            is String -> body.toRequestBody(JSON_MEDIA_TYPE)
            is JsonElement -> body.toString().toRequestBody(JSON_MEDIA_TYPE)
            is Map<*, *> -> mapToJsonObject(body).toString().toRequestBody(JSON_MEDIA_TYPE)
            else -> body.toString().toRequestBody(JSON_MEDIA_TYPE)
        }
    }

    private fun mapToJsonObject(map: Map<*, *>): JsonObject {
        return buildJsonObject {
            for ((key, value) in map) {
                val keyStr = key?.toString() ?: continue
                put(keyStr, anyToJsonElement(value))
            }
        }
    }

    private fun listToJsonArray(list: List<*>): JsonArray {
        return buildJsonArray {
            for (item in list) {
                add(anyToJsonElement(item))
            }
        }
    }

    private fun anyToJsonElement(value: Any?): JsonElement {
        return when (value) {
            null -> JsonNull
            is JsonElement -> value
            is String -> JsonPrimitive(value)
            is Boolean -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            is Map<*, *> -> mapToJsonObject(value)
            is List<*> -> listToJsonArray(value)
            else -> JsonPrimitive(value.toString())
        }
    }

    private suspend fun execute(request: Request): JsonObject = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = okHttpClient.newCall(request).execute()
            connectivity.onNetworkResult(true)
            HostedayResponseReader.parseJsonObject(response)
        } catch (e: IOException) {
            connectivity.onNetworkResult(false)
            val detail = e.message?.takeIf { it.isNotBlank() }
                ?: e.cause?.message?.takeIf { it.isNotBlank() }
                ?: e::class.qualifiedName
                ?: "Network I/O error"
            throw HostedayNetworkException("Network error while executing request to ${request.url}: $detail", e)
        } catch (e: Exception) {
            if (e is HostedayAuthException || e is com.hosteday.sdk.core.exceptions.HostedayException) throw e
            val detail = e.message?.takeIf { it.isNotBlank() }
                ?: e.cause?.message?.takeIf { it.isNotBlank() }
                ?: e::class.qualifiedName
                ?: "Unknown network error"
            throw com.hosteday.sdk.core.exceptions.HostedayException(
                message = "Request execution error: $detail",
                cause = e
            )
        }
    }

    private suspend fun <T> executeForPage(request: Request, itemMapper: (JsonObject) -> T): HostedayPage<T> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = okHttpClient.newCall(request).execute()
            connectivity.onNetworkResult(true)
            HostedayResponseReader.parsePage(response, itemMapper)
        } catch (e: IOException) {
            connectivity.onNetworkResult(false)
            val detail = e.message?.takeIf { it.isNotBlank() }
                ?: e.cause?.message?.takeIf { it.isNotBlank() }
                ?: e::class.qualifiedName
                ?: "Network I/O error"
            throw HostedayNetworkException("Network error while executing request to ${request.url}: $detail", e)
        } catch (e: Exception) {
            if (e is HostedayAuthException || e is com.hosteday.sdk.core.exceptions.HostedayException) throw e
            val detail = e.message?.takeIf { it.isNotBlank() }
                ?: e.cause?.message?.takeIf { it.isNotBlank() }
                ?: e::class.qualifiedName
                ?: "Unknown network error"
            throw com.hosteday.sdk.core.exceptions.HostedayException(
                message = "Request execution error: $detail",
                cause = e
            )
        }
    }
}

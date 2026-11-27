package com.hosteday.sdk.core

import com.hosteday.sdk.core.auth.MemoryHostedayAuthStorage
import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.connectivity.DefaultConnectivity
import com.hosteday.sdk.core.exceptions.HostedayAuthException
import com.hosteday.sdk.core.http.HostedayCombinedTokenProvider
import com.hosteday.sdk.core.http.HostedayFilter
import com.hosteday.sdk.core.http.HostedayHttpClient
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.net.URLDecoder

class HostedayHttpClientTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var httpClient: HostedayHttpClient
    private lateinit var storage: MemoryHostedayAuthStorage

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val baseUrl = mockWebServer.url("").toString()
        val config = HostedayConfig(baseUrl = baseUrl, apiToken = "static-api-key")
        storage = MemoryHostedayAuthStorage()
        val tokenProvider = HostedayCombinedTokenProvider(storage, config.apiToken)
        val connectivity = DefaultConnectivity()

        httpClient = HostedayHttpClient(
            config = config,
            tokenProvider = tokenProvider,
            connectivity = connectivity
        )
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test(expected = HostedayAuthException::class)
    fun testUnauthenticatedErrorBeforeSendingRequest() {
        runBlocking {
            // withAuth = true, but no token in storage -> should throw 401 without sending network request
            httpClient.get("user", withAuth = true)
        }
    }

    @Test
    fun testGetHeadersAndFiltersEncoding() {
        runBlocking {
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"success":true,"data":[{"id":1,"name":"Item 1"}]}""")
            )

            val filters = listOf(
                HostedayFilter("status", listOf("active", "pending")),
                HostedayFilter("category_id", "5")
            )

            val result = httpClient.get(
                endpoint = "products",
                withAuth = false,
                search = "phone",
                filters = filters
            )

            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("GET", recordedRequest.method)
            assertEquals("application/json", recordedRequest.getHeader("Accept"))
            assertEquals("static-api-key", recordedRequest.getHeader("X-Api-Token"))

            val rawPath = recordedRequest.path ?: ""
            val decodedPath = URLDecoder.decode(rawPath, "UTF-8")
            assertTrue(decodedPath.contains("search=phone"))
            assertTrue(decodedPath.contains("filters[status][]=active"))
            assertTrue(decodedPath.contains("filters[status][]=pending"))
            assertTrue(decodedPath.contains("filters[category_id]=5"))
            assertNotNull(result)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun testRelationFieldRequirementBothOrNone() {
        runBlocking {
            httpClient.get("products", relationField = "category_id", relationValue = null)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun testFilterFieldRegexValidation() {
        runBlocking {
            val badFilter = listOf(HostedayFilter("invalid;field", "val"))
            httpClient.get("products", filters = badFilter)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun testMaxFilterLimit() {
        runBlocking {
            val tooManyFilters = (1..21).map { HostedayFilter("field_$it", "val") }
            httpClient.get("products", filters = tooManyFilters)
        }
    }

    @Test
    fun testPatchSendsFlatJsonBodyAndContentTypeHeader() {
        runBlocking {
            storage.setToken("test-user-token")
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"success":true,"data":{"id":1,"current_price":1050.0,"winner_id":"user-42","winner_name":"Mustafa"}}""")
            )

            val payload = mapOf(
                "current_price" to 1050.0,
                "winner_id" to "user-42",
                "winner_name" to "Mustafa"
            )

            httpClient.patch("/api/auctions/1", body = payload, withAuth = true)

            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("PATCH", recordedRequest.method)
            assertEquals("/api/auctions/1", recordedRequest.path)
            assertEquals("Bearer test-user-token", recordedRequest.getHeader("Authorization"))
            val contentType = recordedRequest.getHeader("Content-Type") ?: ""
            assertTrue("Expected application/json Content-Type, got '$contentType'", contentType.startsWith("application/json"))

            val rawBody = recordedRequest.body.readUtf8()
            assertNotEquals("PATCH body must not be empty JSON object", "{}", rawBody.trim())
            val parsedBody = Json.parseToJsonElement(rawBody).jsonObject
            assertEquals(1050.0, parsedBody["current_price"]?.jsonPrimitive?.doubleOrNull ?: 0.0, 0.001)
            assertEquals("user-42", parsedBody["winner_id"]?.jsonPrimitive?.contentOrNull)
            assertEquals("Mustafa", parsedBody["winner_name"]?.jsonPrimitive?.contentOrNull)
        }
    }

    @Test
    fun testPatchJsonObjectOverloadSendsExactPayload() {
        runBlocking {
            storage.setToken("test-user-token")
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"success":true}""")
            )

            val jsonPayload = buildJsonObject {
                put("current_price", 1200.5)
                put("winner_id", "u-99")
                put("winner_name", "Ali")
            }

            httpClient.patch("/api/auctions/3", body = jsonPayload, withAuth = true)

            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("PATCH", recordedRequest.method)
            assertEquals("/api/auctions/3", recordedRequest.path)
            val parsedBody = Json.parseToJsonElement(recordedRequest.body.readUtf8()).jsonObject
            assertEquals(1200.5, parsedBody["current_price"]?.jsonPrimitive?.doubleOrNull ?: 0.0, 0.001)
            assertEquals("u-99", parsedBody["winner_id"]?.jsonPrimitive?.contentOrNull)
            assertEquals("Ali", parsedBody["winner_name"]?.jsonPrimitive?.contentOrNull)
        }
    }
}

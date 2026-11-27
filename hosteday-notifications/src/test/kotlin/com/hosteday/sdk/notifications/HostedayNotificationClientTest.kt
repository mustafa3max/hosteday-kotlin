package com.hosteday.sdk.notifications

import com.hosteday.sdk.core.HostedayClient
import com.hosteday.sdk.core.auth.MemoryHostedayAuthStorage
import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.connectivity.DefaultConnectivity
import com.hosteday.sdk.core.http.HostedayCombinedTokenProvider
import com.hosteday.sdk.core.http.HostedayHttpClient
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class HostedayNotificationClientTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var httpClient: HostedayHttpClient
    private lateinit var notificationClient: HostedayNotificationClient

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val baseUrl = mockWebServer.url("").toString()
        val config = HostedayConfig(baseUrl = baseUrl)
        val storage = MemoryHostedayAuthStorage()
        val tokenProvider = HostedayCombinedTokenProvider(storage, null)
        val connectivity = DefaultConnectivity()
        httpClient = HostedayHttpClient(config, tokenProvider, connectivity)

        notificationClient = HostedayNotificationClient(httpClient)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun testRegisterDeviceTokenSuccess() {
        runBlocking {
            mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true}"""))

            notificationClient.registerDeviceToken("fcm-device-token-123")

            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("POST", recordedRequest.method)
            assertEquals("/api/notifications/devices/register", recordedRequest.path)
            val body = recordedRequest.body.readUtf8()
            assertTrue(body.contains("fcm-device-token-123"))
            assertTrue("Request body must contain non-empty device_id", body.contains("device_id"))
        }
    }

    @Test
    fun testSyncDeviceTokenGeneratesAndSendsNonEmptyDeviceId() {
        runBlocking {
            mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true}"""))

            notificationClient.syncDeviceToken("fcm-device-token-abc")

            val recordedRequest = mockWebServer.takeRequest()
            val body = recordedRequest.body.readUtf8()
            assertTrue("Request body must contain device_id", body.contains("\"device_id\":"))
            assertFalse("device_id must not be empty", body.contains("\"device_id\":\"\""))
        }
    }

    @Test
    fun test404FallbackToDeviceTokens() {
        runBlocking {
            // Enqueue 404 for primary endpoint
            mockWebServer.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
            // Enqueue 200 for fallback endpoint
            mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true}"""))

            notificationClient.registerDeviceToken("fcm-device-token-123")

            // First attempt -> /api/notifications/devices/register
            val req1 = mockWebServer.takeRequest()
            assertEquals("/api/notifications/devices/register", req1.path)

            // Fallback attempt -> /api/device-tokens
            val req2 = mockWebServer.takeRequest()
            assertEquals("/api/device-tokens", req2.path)
        }
    }

    @Test
    fun testSignInAutomaticallySyncsDeviceTokenWithBearerAuthAndDeviceId() {
        runBlocking {
            val baseUrl = mockWebServer.url("").toString()
            val config = HostedayConfig(baseUrl = baseUrl, connectRealtime = false)

            val client = HostedayClient(
                config = config,
                authStorage = MemoryHostedayAuthStorage(),
                connectivity = DefaultConnectivity(),
                notificationClientFactory = { c ->
                    HostedayNotificationClient(c.httpClient).apply {
                        defaultDeviceId = "device-uuid-98765"
                        defaultDeviceName = "Pixel 8 Pro"
                        defaultDeviceType = "android"
                        deviceTokenProvider = { "fcm-live-token-xyz" }
                    }
                }
            )

            // 1. Login response
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"token":"user-jwt-token-999","user":{"id":"u1","email":"tester@hosteday.com","name":"Tester"}}""")
            )
            // 2. Device registration response
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"success":true}""")
            )

            client.auth.signInWithEmailAndPassword("tester@hosteday.com", "secret123")

            val loginReq = mockWebServer.takeRequest()
            assertEquals("POST", loginReq.method)
            assertEquals("/api/auth/login", loginReq.path)

            val registerReq = mockWebServer.takeRequest()
            assertEquals("POST", registerReq.method)
            assertEquals("/api/notifications/devices/register", registerReq.path)
            assertEquals("Bearer user-jwt-token-999", registerReq.getHeader("Authorization"))

            val registerBody = registerReq.body.readUtf8()
            assertTrue("Must send device_id", registerBody.contains("\"device_id\":\"device-uuid-98765\""))
            assertTrue("Must send device_token", registerBody.contains("\"device_token\":\"fcm-live-token-xyz\""))
            assertTrue("Must send token", registerBody.contains("\"token\":\"fcm-live-token-xyz\""))
            assertTrue("Must send device_type", registerBody.contains("\"device_type\":\"android\""))
            assertTrue("Must send device_name", registerBody.contains("\"device_name\":\"Pixel 8 Pro\""))
        }
    }

    @Test
    fun testTopicSubscriptionInvokesPlatformHooks() {
        runBlocking {
            val subscribed = mutableListOf<String>()
            val unsubscribed = mutableListOf<String>()

            notificationClient.onSubscribeToTopic = { topic -> subscribed.add(topic) }
            notificationClient.onUnsubscribeFromTopic = { topic -> unsubscribed.add(topic) }

            mockWebServer.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
            mockWebServer.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))

            notificationClient.subscribeToTopic("all")
            notificationClient.unsubscribeFromTopic("all")

            assertEquals(listOf("all"), subscribed)
            assertEquals(listOf("all"), unsubscribed)
        }
    }
}

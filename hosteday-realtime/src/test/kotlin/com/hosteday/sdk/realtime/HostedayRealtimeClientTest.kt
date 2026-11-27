package com.hosteday.sdk.realtime

import com.hosteday.sdk.core.auth.MemoryHostedayAuthStorage
import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.connectivity.DefaultConnectivity
import com.hosteday.sdk.core.http.HostedayCombinedTokenProvider
import com.hosteday.sdk.core.http.HostedayHttpClient
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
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

class HostedayRealtimeClientTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var httpClient: HostedayHttpClient
    private lateinit var realtimeClient: HostedayRealtimeClient

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val baseUrl = mockWebServer.url("").toString()
        val config = HostedayConfig(baseUrl = baseUrl, pusherKey = "app-key-123", realtimeHost = "localhost")
        val storage = MemoryHostedayAuthStorage().apply { setToken("test-bearer-token") }
        val tokenProvider = HostedayCombinedTokenProvider(storage, "static-token")
        val connectivity = DefaultConnectivity()
        httpClient = HostedayHttpClient(config, tokenProvider, connectivity)

        realtimeClient = HostedayRealtimeClient(config, httpClient)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
        realtimeClient.disconnect()
    }

    @Test
    fun testAuthorizationDelegateFormat() {
        runBlocking {
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"auth":"app-key-123:valid-sig","channel_data":"{\"user_id\":\"123\"}"}""")
            )

            val delegate = HostedayChannelAuthorizationDelegate(httpClient)
            val authData = delegate.authorize("123.456", "private-chat")

            assertEquals("app-key-123:valid-sig", authData.auth)
            assertNotNull(authData.channelData)

            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("POST", recordedRequest.method)
            assertEquals("/api/broadcasting/auth-manual", recordedRequest.path)
            assertEquals("Bearer test-bearer-token", recordedRequest.getHeader("Authorization"))
            assertEquals("static-token", recordedRequest.getHeader("X-Api-Token"))
            assertTrue(recordedRequest.body.readUtf8().contains("socket_id=123.456"))
        }
    }

    @Test
    fun testPresenceChannelMembersList() {
        runBlocking {
            val channel = PresenceChannel("presence-room", realtimeClient)
            var receivedMembers: List<Any>? = null

            channel.listenPresenceMembersList { members ->
                receivedMembers = members
            }

            val succPayload = buildJsonObject {
                put("presence", buildJsonObject {
                    put("hash", buildJsonObject {
                        put("usr_1", buildJsonObject { put("name", "Alice") })
                        put("usr_2", buildJsonObject { put("name", "Bob") })
                    })
                })
            }

            channel.onEvent("pusher:subscription_succeeded", succPayload)

            assertEquals(2, channel.members.value.size)
        }
    }

    @Test
    fun testReverbStringifiedPresenceAndFlutterBidEvent() {
        runBlocking {
            val channel = realtimeClient.subscribePresence("auction.room")
            assertEquals("presence-auction.room", channel.name)

            var receivedBid: JsonObject? = null
            channel.bind("client-new-bid") { eventData ->
                receivedBid = eventData
            }

            // 1. Simulated Laravel Reverb pusher_internal:subscription_succeeded with stringified JSON data
            val presenceRawMessage =
                """{"event":"pusher_internal:subscription_succeeded","channel":"presence-auction.room","data":"{\"presence\":{\"count\":2,\"ids\":[\"user_android\",\"user_flutter\"],\"hash\":{\"user_android\":{\"name\":\"Mustafa Android\"},\"user_flutter\":{\"name\":\"Sarah Flutter\"}}}}"}"""
            realtimeClient.handleIncomingMessage(presenceRawMessage)

            assertEquals(2, channel.members.value.size)
            val memberIds = channel.members.value.mapNotNull { it["id"]?.jsonPrimitive?.contentOrNull }.toSet()
            assertEquals(setOf("user_android", "user_flutter"), memberIds)
            val flutterMember = channel.members.value.first { it["id"]?.jsonPrimitive?.contentOrNull == "user_flutter" }
            assertEquals("Sarah Flutter", flutterMember["info"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull)

            // 2. Simulated client-new-bid from Flutter with stringified JSON data
            val flutterBidRawMessage =
                """{"event":"client-new-bid","channel":"presence-auction.room","data":"{\"bidder_id\":\"user_flutter\",\"bidder_name\":\"Sarah Flutter\",\"amount\":1150,\"increment\":50,\"platform\":\"flutter\",\"timestamp\":\"2026-11-27T08:00:00.000Z\"}"}"""
            realtimeClient.handleIncomingMessage(flutterBidRawMessage)

            assertNotNull("Expected client-new-bid event to be delivered", receivedBid)
            assertEquals("user_flutter", receivedBid?.get("bidder_id")?.jsonPrimitive?.contentOrNull)
            assertEquals("Sarah Flutter", receivedBid?.get("bidder_name")?.jsonPrimitive?.contentOrNull)
            assertEquals(1150.0, receivedBid?.get("amount")?.jsonPrimitive?.doubleOrNull ?: 0.0, 0.001)
            assertEquals(50.0, receivedBid?.get("increment")?.jsonPrimitive?.doubleOrNull ?: 0.0, 0.001)
            assertEquals("flutter", receivedBid?.get("platform")?.jsonPrimitive?.contentOrNull)
            assertEquals("2026-11-27T08:00:00.000Z", receivedBid?.get("timestamp")?.jsonPrimitive?.contentOrNull)
        }
    }

    @Test
    fun testSwitchPresenceChannelUnsubscribesOldAndAuthorizesNewImmediately() {
        runBlocking {
            val sentFrames = mutableListOf<String>()
            realtimeClient.rawMessageSender = { frame -> sentFrames.add(frame) }

            // Simulate connected WebSocket with socket_id
            realtimeClient.handleIncomingMessage(
                """{"event":"pusher:connection_established","data":"{\"socket_id\":\"555.777\"}"}"""
            )
            assertTrue(realtimeClient.isConnected)
            assertEquals("555.777", realtimeClient.socketId)

            // 1. Enqueue auth response for presence-auction.1
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"auth":"app-key-123:sig-auction-1","channel_data":"{\"user_id\":\"u1\"}"}""")
            )

            val ch1 = realtimeClient.subscribePresence("auction.1")
            assertEquals("presence-auction.1", ch1.name)
            assertFalse("New presence channel should start unsubscribed", ch1.isSubscribed)

            val authReq1 = mockWebServer.takeRequest()
            assertEquals("/api/broadcasting/auth-manual", authReq1.path)
            assertTrue(authReq1.body.readUtf8().contains("channel_name=presence-auction.1"))
            assertTrue(sentFrames.any { it.contains("\"pusher:subscribe\"") && it.contains("presence-auction.1") && it.contains("sig-auction-1") })

            // Simulate subscription succeeded for presence-auction.1
            realtimeClient.handleIncomingMessage(
                """{"event":"pusher_internal:subscription_succeeded","channel":"presence-auction.1","data":"{\"presence\":{\"hash\":{\"u1\":{\"name\":\"Alice\"}}}}"}"""
            )
            assertTrue(ch1.isSubscribed)
            assertEquals(1, ch1.members.value.size)

            // 2. Unsubscribe from presence-auction.1 (using unprefixed or prefixed name)
            realtimeClient.unsubscribe("presence-auction.1")
            assertNull(realtimeClient.getChannel("presence-auction.1"))
            assertFalse(ch1.isSubscribed)
            assertTrue(sentFrames.any { it.contains("\"pusher:unsubscribe\"") && it.contains("presence-auction.1") })

            // 3. Immediately subscribe to presence-auction.2
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"auth":"app-key-123:sig-auction-2","channel_data":"{\"user_id\":\"u1\"}"}""")
            )

            val ch2 = realtimeClient.subscribePresence("auction.2")
            assertEquals("presence-auction.2", ch2.name)
            assertFalse("Second presence channel should start unsubscribed", ch2.isSubscribed)

            val authReq2 = mockWebServer.takeRequest()
            assertEquals("/api/broadcasting/auth-manual", authReq2.path)
            assertTrue(authReq2.body.readUtf8().contains("channel_name=presence-auction.2"))
            assertTrue(sentFrames.any { it.contains("\"pusher:subscribe\"") && it.contains("presence-auction.2") && it.contains("sig-auction-2") })

            // Simulate subscription succeeded for presence-auction.2
            realtimeClient.handleIncomingMessage(
                """{"event":"pusher_internal:subscription_succeeded","channel":"presence-auction.2","data":"{\"presence\":{\"hash\":{\"u1\":{\"name\":\"Alice\"},\"u2\":{\"name\":\"Bob Flutter\"}}}}"}"""
            )
            assertTrue(ch2.isSubscribed)
            assertEquals(2, ch2.members.value.size)
        }
    }
}

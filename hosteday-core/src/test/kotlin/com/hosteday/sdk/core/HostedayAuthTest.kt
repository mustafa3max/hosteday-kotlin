package com.hosteday.sdk.core

import com.hosteday.sdk.core.auth.HostedayAuth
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

class HostedayAuthTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var auth: HostedayAuth
    private lateinit var storage: MemoryHostedayAuthStorage

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val baseUrl = mockWebServer.url("").toString()
        val config = HostedayConfig(baseUrl = baseUrl)
        storage = MemoryHostedayAuthStorage()
        val tokenProvider = HostedayCombinedTokenProvider(storage, null)
        val connectivity = DefaultConnectivity()
        val httpClient = HostedayHttpClient(config, tokenProvider, connectivity)

        auth = HostedayAuth(httpClient, storage)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun testSignInSuccessAndStateUpdates() {
        runBlocking {
            val mockResponseJson = """
                {
                    "token": "test-jwt-token",
                    "user": {
                        "id": "usr_123",
                        "email": "user@example.com",
                        "name": "John Doe",
                        "avatar_url": "https://example.com/avatar.png"
                    }
                }
            """.trimIndent()

            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(mockResponseJson)
            )

            val authResp = auth.signInWithEmailAndPassword("user@example.com", "secret")

            assertEquals("test-jwt-token", authResp.token)
            assertEquals("usr_123", authResp.user.id)
            assertEquals("John Doe", authResp.user.name)

            // Storage & state streams verification
            assertEquals("test-jwt-token", storage.getToken())
            assertEquals("John Doe", auth.currentUser?.name)
            assertEquals("test-jwt-token", auth.idTokenChanges.value)
        }
    }

    @Test
    fun testSignOutClearsStateEvenOnNetworkFailure() {
        runBlocking {
            // Prefill storage
            storage.setToken("valid-token")
            storage.setUser(com.hosteday.sdk.core.models.HostedayUser("1", "a@b.com", "Test User"))

            // Enqueue server error on logout
            mockWebServer.enqueue(MockResponse().setResponseCode(500).setBody("Server Error"))

            auth.signOut()

            // Local state MUST be cleared unconditionally
            assertNull(storage.getToken())
            assertNull(auth.currentUser)
            assertNull(auth.authStateChanges.value)
        }
    }
}

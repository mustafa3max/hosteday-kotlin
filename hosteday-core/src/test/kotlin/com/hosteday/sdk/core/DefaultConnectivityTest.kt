package com.hosteday.sdk.core

import com.hosteday.sdk.core.connectivity.DefaultConnectivity
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class DefaultConnectivityTest {

    private lateinit var mockWebServer: MockWebServer

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun testNon200HttpResponseIsTreatedAsOnline() {
        runBlocking {
            // Enqueue responses for init check and explicit checkNow
            mockWebServer.enqueue(MockResponse().setResponseCode(404).setBody("Not Found"))
            mockWebServer.enqueue(MockResponse().setResponseCode(404).setBody("Not Found"))

            val baseUrl = mockWebServer.url("/api").toString()
            val connectivity = DefaultConnectivity(checkUrl = baseUrl)

            val reachable = connectivity.checkNow()
            assertTrue(reachable)
            assertTrue(connectivity.isOnline.value)

            connectivity.dispose()
        }
    }

    @Test
    fun testUnauthorized401HttpResponseIsTreatedAsOnline() {
        runBlocking {
            // Enqueue responses for init check and explicit checkNow
            mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("Unauthorized"))
            mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("Unauthorized"))

            val baseUrl = mockWebServer.url("/api").toString()
            val connectivity = DefaultConnectivity(checkUrl = baseUrl)

            val reachable = connectivity.checkNow()
            assertTrue(reachable)
            assertTrue(connectivity.isOnline.value)

            connectivity.dispose()
        }
    }
}

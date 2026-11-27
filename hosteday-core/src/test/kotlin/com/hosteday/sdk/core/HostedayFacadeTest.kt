package com.hosteday.sdk.core

import com.hosteday.sdk.core.config.HostedayConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class HostedayFacadeTest {

    @After
    fun tearDown() {
        Hosteday.dispose()
    }

    @Test(expected = IllegalStateException::class)
    fun testAccessBeforeInitThrowsException() {
        Hosteday.auth
    }

    @Test
    fun testInitializeAndDisposeLifecycle() {
        runBlocking {
            assertFalse(Hosteday.isInitialized)

            val config = HostedayConfig(projectDomain = "example.hosteday.com", connectRealtime = false)
            Hosteday.initializeApp(config)

            assertTrue(Hosteday.isInitialized)
            assertNotNull(Hosteday.auth)
            assertNotNull(Hosteday.http)
            assertEquals("https://example.hosteday.com/api", Hosteday.config.apiBaseUrl)

            Hosteday.dispose()
            assertFalse(Hosteday.isInitialized)
        }
    }

    @Test(expected = IllegalStateException::class)
    fun testReInitWithoutDisposeThrowsException() {
        runBlocking {
            val config = HostedayConfig(projectDomain = "example.hosteday.com", connectRealtime = false)
            Hosteday.initializeApp(config)
            Hosteday.initializeApp(config) // Should throw
        }
    }

    @Test
    fun testInFlightDeduplication() {
        runBlocking {
            val config = HostedayConfig(projectDomain = "example.hosteday.com", connectRealtime = false)

            val job1 = async(Dispatchers.Default) { Hosteday.initializeApp(config) }
            val job2 = async(Dispatchers.Default) { Hosteday.initializeApp(config) }

            val client1 = job1.await()
            val client2 = job2.await()

            assertSame(client1, client2)
            assertTrue(Hosteday.isInitialized)
        }
    }
}

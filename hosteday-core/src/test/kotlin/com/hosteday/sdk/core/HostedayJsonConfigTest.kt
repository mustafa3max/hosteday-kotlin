package com.hosteday.sdk.core

import com.hosteday.sdk.core.config.HostedayConfig
import org.junit.Assert.*
import org.junit.Test

class HostedayJsonConfigTest {

    @Test
    fun testParseValidHostedayConfigJson() {
        val jsonString = """
            {
              "app_name": "flutter",
              "slug": "flutter",
              "base_url": "https://flutter.hosteday.com",
              "api_token": "test-api-token-123",
              "environment_id": "env-001",
              "push_notifications": true,
              "realtime_websockets": true,
              "firebase_project_id": "flutter-hosteday-xdqb",
              "realtime_host": "ws1.hosteday.com",
              "realtime_port": 8080,
              "realtime_scheme": "wss",
              "pusher_key": "ws-key-123",
              "ws_channel": "environment.env-001"
            }
        """.trimIndent()

        val config = HostedayConfig.fromJsonString(jsonString)

        assertEquals("https://flutter.hosteday.com/api", config.apiBaseUrl)
        assertEquals("test-api-token-123", config.apiToken)
        assertEquals("ws1.hosteday.com", config.effectiveRealtimeHost)
        assertEquals(8080, config.effectiveRealtimePort)
        assertEquals("ws-key-123", config.effectivePusherKey)
        assertTrue(config.features.pushNotifications)
        assertTrue(config.features.realtimeWebsockets)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testMissingBaseUrlAndProjectDomainThrowsException() {
        val jsonString = """{"app_name": "invalid"}"""
        HostedayConfig.fromJsonString(jsonString)
    }
}

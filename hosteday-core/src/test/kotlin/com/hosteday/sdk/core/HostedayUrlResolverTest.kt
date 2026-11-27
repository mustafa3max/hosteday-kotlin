package com.hosteday.sdk.core

import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.core.url.HostedayUrlResolver
import org.junit.Assert.*
import org.junit.Test

class HostedayUrlResolverTest {

    @Test
    fun testAutoPrependHttpsAndApiInBaseUrl() {
        val config = HostedayConfig(projectDomain = "myhost.com")
        val resolver = HostedayUrlResolver(config)
        assertEquals("https://myhost.com/api", resolver.apiBaseUrl)
    }

    @Test
    fun testPreserveHttpAndPortForLocalhost() {
        val config = HostedayConfig(baseUrl = "http://localhost:8787")
        val resolver = HostedayUrlResolver(config)
        assertEquals("http://localhost:8787/api", resolver.apiBaseUrl)
    }

    @Test
    fun testPreventApiDuplication() {
        val config = HostedayConfig(projectDomain = "myhost.com")
        val resolver = HostedayUrlResolver(config)

        assertEquals("https://myhost.com/api/products", resolver.resolveUrl("products"))
        assertEquals("https://myhost.com/api/products", resolver.resolveUrl("/products"))
        assertEquals("https://myhost.com/api/products", resolver.resolveUrl("/api/products"))
        assertEquals("https://myhost.com/api/products", resolver.resolveUrl("api/products"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun testRejectPathTraversalDotDot() {
        val config = HostedayConfig(projectDomain = "myhost.com")
        val resolver = HostedayUrlResolver(config)
        resolver.resolveUrl("../admin/secret")
    }

    @Test(expected = IllegalArgumentException::class)
    fun testRejectPathTraversalEncoded() {
        val config = HostedayConfig(projectDomain = "myhost.com")
        val resolver = HostedayUrlResolver(config)
        resolver.resolveUrl("%2e%2e/admin")
    }

    @Test(expected = IllegalArgumentException::class)
    fun testRejectFragmentInUrl() {
        val config = HostedayConfig(projectDomain = "myhost.com")
        val resolver = HostedayUrlResolver(config)
        resolver.resolveUrl("products#section1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun testRejectOriginMismatch() {
        val config = HostedayConfig(projectDomain = "myhost.com")
        val resolver = HostedayUrlResolver(config)
        resolver.resolveUrl("https://evil.com/api/stolen-token")
    }

    @Test
    fun testNormalizeWs3RealtimeHost() {
        val config = HostedayConfig(projectDomain = "myhost.com", realtimeHost = "ws3.hosteday.com")
        val resolver = HostedayUrlResolver(config)
        assertEquals("ws.hosteday.com", resolver.realtimeHost)
    }
}

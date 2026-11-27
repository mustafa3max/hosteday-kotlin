package com.hosteday.sdk.core.url

import com.hosteday.sdk.core.config.HostedayConfig
import java.net.URI

class HostedayUrlResolver(private val config: HostedayConfig) {

    val apiBaseUrl: String by lazy {
        resolveBaseUrl(config.baseUrl ?: config.projectDomain)
    }

    val apiOrigin: String by lazy {
        getOrigin(apiBaseUrl)
    }

    val realtimeHost: String by lazy {
        val rawHost = config.realtimeHost
            ?: config.wsHost
            ?: extractHost(apiBaseUrl)
        normalizeRealtimeHost(rawHost)
    }

    val realtimeScheme: String by lazy {
        config.realtimeScheme.ifBlank { "wss" }
    }

    val realtimePort: Int by lazy {
        config.realtimePort ?: if (realtimeScheme.lowercase() == "wss") 443 else 80
    }

    /**
     * Resolves an endpoint or full URL against [apiBaseUrl].
     * Performs path traversal checks, fragment checks, userInfo checks, and origin lock enforcement.
     */
    fun resolveUrl(endpointOrUrl: String): String {
        validateSecurityConstraints(endpointOrUrl)

        val trimmed = endpointOrUrl.trim()

        if (isAbsoluteUrl(trimmed)) {
            val origin = getOrigin(trimmed)
            if (origin != apiOrigin) {
                throw IllegalArgumentException("Origin mismatch: absolute URL '$trimmed' origin ('$origin') does not match configured apiBaseUrl origin ('$apiOrigin').")
            }
            return trimmed
        }

        val pathWithoutLeadingSlash = if (trimmed.startsWith("/")) trimmed.substring(1) else trimmed

        val cleanPath = if (pathWithoutLeadingSlash.startsWith("api/")) {
            pathWithoutLeadingSlash.substring(4)
        } else if (pathWithoutLeadingSlash == "api") {
            ""
        } else {
            pathWithoutLeadingSlash
        }

        val baseWithoutTrailingSlash = if (apiBaseUrl.endsWith("/")) apiBaseUrl.dropLast(1) else apiBaseUrl
        return if (cleanPath.isEmpty()) baseWithoutTrailingSlash else "$baseWithoutTrailingSlash/$cleanPath"
    }

    /**
     * Helper method to validate absolute URL origin against configured apiBaseUrl origin.
     */
    fun validateOrigin(url: String) {
        val trimmed = url.trim()
        if (isAbsoluteUrl(trimmed)) {
            val origin = getOrigin(trimmed)
            if (origin != apiOrigin) {
                throw IllegalArgumentException("Origin mismatch: absolute URL '$trimmed' origin ('$origin') does not match configured apiBaseUrl origin ('$apiOrigin').")
            }
        }
    }

    companion object {
        val FIXED_ENDPOINTS = setOf(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/forgot-password",
            "/api/user/password-reset-email",
            "/api/user",
            "/api/user/avatar",
            "/api/logout",
            "/api/email/verification-notification",
            "/api/realtime/events/public",
            "/api/realtime/events/private",
            "/api/realtime/events/presence",
            "/api/broadcasting/auth-manual"
        )

        fun resolveBaseUrl(domainOrUrl: String?): String {
            require(!domainOrUrl.isNullOrBlank()) { "Either projectDomain or baseUrl must be specified." }
            val trimmed = domainOrUrl.trim()

            val withScheme = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                "https://$trimmed"
            } else {
                trimmed
            }

            val uri = URI(withScheme)
            val scheme = uri.scheme
            val host = uri.host ?: ""
            val port = uri.port
            val rawPath = uri.path ?: ""

            var cleanPath = rawPath.trimEnd('/')
            if (cleanPath.endsWith("/api")) {
                cleanPath = cleanPath.dropLast(4)
            }

            val portPart = if (port != -1) ":$port" else ""
            val baseOrigin = "$scheme://$host$portPart$cleanPath"
            return if (baseOrigin.endsWith("/")) "${baseOrigin}api" else "$baseOrigin/api"
        }

        fun getOrigin(urlStr: String): String {
            val uri = URI(urlStr)
            val scheme = uri.scheme ?: "https"
            val host = uri.host ?: ""
            val port = uri.port
            val defaultPort = when (scheme.lowercase()) {
                "http", "ws" -> 80
                "https", "wss" -> 443
                else -> -1
            }
            val effectivePort = if (port != -1 && port != defaultPort) ":$port" else ""
            return "$scheme://$host$effectivePort".lowercase()
        }

        fun normalizeRealtimeHost(host: String): String {
            val cleanHost = host.replace("https://", "").replace("http://", "").split("/").first().split(":").first()
            return if (cleanHost.equals("ws3.hosteday.com", ignoreCase = true)) {
                "ws.hosteday.com"
            } else {
                cleanHost
            }
        }

        private fun extractHost(urlStr: String): String {
            return try {
                val uri = URI(urlStr)
                uri.host ?: urlStr
            } catch (e: Exception) {
                urlStr
            }
        }

        private fun isAbsoluteUrl(str: String): Boolean {
            return str.startsWith("http://", ignoreCase = true) || str.startsWith("https://", ignoreCase = true)
        }

        private fun validateSecurityConstraints(url: String) {
            val lower = url.lowercase()

            if (lower.contains("#")) {
                throw IllegalArgumentException("Fragments (#) are strictly prohibited in URLs: '$url'")
            }

            if (isAbsoluteUrl(url)) {
                val uri = URI(url)
                if (uri.userInfo != null) {
                    throw IllegalArgumentException("UserInfo is prohibited in URLs: '$url'")
                }
            }

            val pathPart = if (isAbsoluteUrl(url)) URI(url).path ?: "" else url

            if (pathPart.contains("..") || pathPart.contains("%2e%2e") || pathPart.contains("\\")) {
                throw IllegalArgumentException("Path traversal is strictly prohibited in URLs: '$url'")
            }

            val pathSegments = pathPart.split("/")
            for (segment in pathSegments) {
                if (segment == ".") {
                    throw IllegalArgumentException("Single dot segment path traversal is prohibited: '$url'")
                }
            }
        }
    }
}

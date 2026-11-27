package com.hosteday.sdk.sample.features.guide.data

data class GuideSnippet(
    val id: String,
    val titleKey: String,
    val code: String
)

object GuideContent {
    val snippets = listOf(
        GuideSnippet(
            id = "init",
            titleKey = "sectionInit",
            code = """
// 1. Initialize HosteDay SDK in Android Application
HostedayAndroid.initialize(
    context = context,
    config = HostedayConfig(
        projectDomain = "company.hosteday.com",
        apiToken = "your-api-token",
        pusherKey = "your-pusher-key",
        connectRealtime = true
    )
)
            """.trimIndent()
        ),
        GuideSnippet(
            id = "auth",
            titleKey = "sectionAuth",
            code = """
// Sign in with Email and Password
val authResp = Hosteday.auth.signInWithEmailAndPassword("user@domain.com", "password")

// StateFlow reactive user stream
val currentUser by Hosteday.auth.authStateChanges.collectAsState()

// Sign Out
Hosteday.auth.signOut()
            """.trimIndent()
        ),
        GuideSnippet(
            id = "http",
            titleKey = "sectionHttp",
            code = """
// Fetch Paginated List with Filters
val page = Hosteday.http.getPage(
    endpoint = "products",
    withAuth = true,
    search = "phone",
    filters = listOf(HostedayFilter("status", "active"))
) { jsonObject ->
    ProductModel.fromJson(jsonObject)
}
            """.trimIndent()
        ),
        GuideSnippet(
            id = "realtime",
            titleKey = "sectionRealtime",
            code = """
// Subscribe to Realtime Presence Channel
val channel = Hosteday.realtime?.subscribePresence("room-1")

channel?.listenPresenceMembersList { members ->
    println("Active count: ${'$'}{members.size}")
}

// Whisper client event
channel?.whisper("user-typing", buildJsonObject { put("typing", true) })
            """.trimIndent()
        ),
        GuideSnippet(
            id = "notifications",
            titleKey = "sectionNotifications",
            code = """
// Register FCM Token (with automatic 404 fallback to /api/device-tokens)
Hosteday.notifications?.registerDeviceToken("fcm-device-token-xyz")

// Unregister Token on logout
Hosteday.notifications?.unregisterDeviceToken(action = "unlink")
            """.trimIndent()
        ),
        GuideSnippet(
            id = "jobs",
            titleKey = "sectionJobs",
            code = """
// Dispatch Background Job
val job = Hosteday.jobs.dispatch("ExportReportJob", mapOf("type" to "pdf"))

// Get Job Status
val status = Hosteday.jobs.getStatus(job.id)
            """.trimIndent()
        )
    )
}

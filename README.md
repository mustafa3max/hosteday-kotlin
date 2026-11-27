# HosteDay Kotlin & Android SDK

[![Maven Central](https://img.shields.io/maven-central/v/com.hosteday/hosteday-core.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/com.hosteday/hosteday-core)
[![](https://jitpack.io/v/mustafa3max/hosteday-kotlin.svg)](https://jitpack.io/#mustafa3max/hosteday-kotlin)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

Official SDK Page & Documentation: **[https://hosteday.com/sdks/hosteday-kotlin](https://hosteday.com/sdks/hosteday-kotlin)**

Official Kotlin and Android SDK for the **HosteDay Cloud Platform** — providing authentication, typed HTTP & filtered queries, Pusher/Reverb-compatible Realtime WebSockets & Presence channels, Firebase Cloud Messaging (FCM) push notifications, background jobs, and Jetpack Compose UI helpers.

> **نظرة عامة بالعربية:** حزمة تطوير Kotlin و Android الرسمية لمنصة **HosteDay** السحابية. تدعم المصادقة الكاملة، استعلامات البيانات والفلاتر، البث الفوري وقنوات التواجد (WebSockets & Presence)، الإشعارات الفورية (FCM)، المهام الخلفية، ومكوّنات Jetpack Compose الجاهزة.

---

## Installation

### Option 1: Maven Central (Recommended)

Ensure `mavenCentral()` is present in your root `settings.gradle.kts`, then add the modules you need in your app module's `build.gradle.kts`:

```kotlin
dependencies {
    // Core HTTP, Auth, Config & Background Jobs (Pure Kotlin/JVM)
    implementation("com.hosteday:hosteday-core:1.0.1")

    // Realtime WebSockets, Private & Presence Channels (Pure Kotlin/JVM)
    implementation("com.hosteday:hosteday-realtime:1.0.1")

    // Push Notifications Device Token & Topic Client (Pure Kotlin/JVM)
    implementation("com.hosteday:hosteday-notifications:1.0.1")

    // Android Platform Integration (Encrypted Auth Storage, Connectivity & FCM Service)
    implementation("com.hosteday:hosteday-android:1.0.1")

    // Jetpack Compose Widgets (Connectivity Banner, Feature Paywall)
    implementation("com.hosteday:hosteday-compose:1.0.1")
}
```

### Option 2: JitPack

In your root `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

In your app module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.mustafa3max.hosteday-kotlin:hosteday-core:v1.0.1")
    implementation("com.github.mustafa3max.hosteday-kotlin:hosteday-realtime:v1.0.1")
    implementation("com.github.mustafa3max.hosteday-kotlin:hosteday-notifications:v1.0.1")
    implementation("com.github.mustafa3max.hosteday-kotlin:hosteday-android:v1.0.1")
    implementation("com.github.mustafa3max.hosteday-kotlin:hosteday-compose:v1.0.1")
}
```

---

## Quick Start

### Android (Recommended — Zero Boilerplate)

1. Download `hosteday_config.json` from your HosteDay dashboard and place it in `app/src/main/assets/hosteday_config.json`.
2. Initialize the SDK once in your `Application` or `MainActivity`:

```kotlin
import com.hosteday.sdk.android.HostedayAndroid

// Reads app/src/main/assets/hosteday_config.json automatically
HostedayAndroid.initialize(context = applicationContext)
```

### Pure Kotlin / JVM

```kotlin
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.core.config.HostedayConfig
import com.hosteday.sdk.realtime.HostedayRealtimeClient
import com.hosteday.sdk.notifications.HostedayNotificationClient

val config = HostedayConfig(
    projectDomain = "your-app.hosteday.com",
    apiToken = "YOUR_API_TOKEN",
    realtimeHost = "ws1.hosteday.com",
    realtimePort = 443,
    realtimeScheme = "wss",
    pusherKey = "YOUR_PUSHER_APP_KEY"
)

Hosteday.initializeApp(
    config = config,
    realtimeClientFactory = { client -> HostedayRealtimeClient(client.config, client.httpClient) },
    notificationClientFactory = { client -> HostedayNotificationClient(client.httpClient) }
)
```

---

## Usage Examples

### 1. Authentication

```kotlin
// Sign in with email & password (automatically syncs FCM token & connects realtime)
val loginResponse = Hosteday.auth.signInWithEmailAndPassword(
    email = "user@example.com",
    password = "secret-password"
)

// Register a new user
val registerResponse = Hosteday.auth.createUserWithEmailAndPassword(
    email = "newuser@example.com",
    password = "secret-password",
    name = "Jane Doe"
)

// Observe auth state changes (StateFlow<HostedayUser?>)
Hosteday.auth.authStateChanges.collect { user ->
    if (user != null) {
        println("Signed in as: ${user.name} (${user.email})")
    } else {
        println("Signed out")
    }
}
```

### 2. Data Operations & Filters (`GET`, `POST`, `PATCH`, `DELETE`)

```kotlin
import com.hosteday.sdk.core.http.HostedayFilter
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// Index with filters & search
val activeAuctions = Hosteday.http.get(
    endpoint = "/api/auctions",
    withAuth = true,
    filters = listOf(HostedayFilter("status", "active"))
)

// Show single record by ID
val auction = Hosteday.http.get(
    endpoint = "/api/auctions",
    id = "1",
    withAuth = true
)

// Create a record
Hosteday.http.post(
    endpoint = "/api/auction_bids",
    body = buildJsonObject {
        put("auction_id", "1")
        put("amount", 1050.0)
        put("increment", 50.0)
    },
    withAuth = true
)

// Update a record
Hosteday.http.patch(
    endpoint = "/api/auctions/1",
    body = buildJsonObject {
        put("current_price", 1050.0)
        put("winner_name", "Jane Doe")
    },
    withAuth = true
)

// Delete a record
Hosteday.http.delete(endpoint = "/api/auction_bids/42", withAuth = true)
```

### 3. Realtime WebSockets & Presence Channels

```kotlin
import com.hosteday.sdk.realtime.HostedayRealtimeClient
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

val realtime = Hosteday.realtime as HostedayRealtimeClient
realtime.connect()

// Subscribe to a private channel (auto-prefixed to "private-orders.1")
val privateChannel = realtime.subscribe("private-orders.1")
privateChannel.bind("OrderUpdated") { data ->
    println("Private update: $data")
}

// Subscribe to a presence channel (auto-prefixed to "presence-auction.1")
val presenceChannel = realtime.subscribePresence("auction.1")
presenceChannel.listenPresenceMembersList { members ->
    println("Online participants: ${members.size}")
}
presenceChannel.bind("AuctionBidPlaced") { data ->
    println("New bid received: $data")
}

// Publish an authenticated presence event via server endpoint
Hosteday.publishPresenceEvent(
    channel = "auction.1",
    event = "AuctionBidPlaced",
    payload = buildJsonObject {
        put("auction_id", "1")
        put("amount", 1100.0)
    }
)
```

### 4. Push Notifications (FCM)

```kotlin
// Sync FCM device token (automatically includes Bearer auth when signed in)
Hosteday.notifications?.syncDeviceToken(deviceToken = fcmToken)

// Subscribe to a broadcast topic (e.g. "all")
Hosteday.notifications?.subscribeToTopic("all")

// Unregister device token on logout
Hosteday.notifications?.unregisterDeviceToken(action = "unlink", logoutOnly = true)
```

### 5. Background Jobs

```kotlin
val job = Hosteday.jobs.dispatch(
    jobName = "send_invoice_email",
    payload = mapOf("invoice_id" to 1042)
)
```

---

## Modules Overview

| Module | Platform | Description |
| :--- | :--- | :--- |
| **`hosteday-core`** | Kotlin / JVM | Configuration, URL resolver, Auth, HTTP client, Filters, Pagination & Jobs |
| **`hosteday-realtime`** | Kotlin / JVM | Pusher v7 / Laravel Reverb WebSocket client, Private & Presence channels |
| **`hosteday-notifications`** | Kotlin / JVM | Device token registration, topic subscription & notification API client |
| **`hosteday-android`** | Android (API 24+) | `HostedayAndroid.initialize()`, `EncryptedSharedPreferences`, Connectivity & `FirebaseMessagingService` |
| **`hosteday-compose`** | Android Compose | `HostedayConnectivityBanner`, `FeaturePaywallScreen` |
| **`sample-app`** | Android App | Reference Jetpack Compose application demonstrating Auth, Live Auctions, Notifications & Developer Guide |

---

## Running the Sample App

1. Copy the example config file and fill in your HosteDay project credentials:
   ```bash
   cp sample-app/src/main/assets/hosteday_config.example.json sample-app/src/main/assets/hosteday_config.json
   ```
2. *(Optional for FCM Push)* Place your Firebase `google-services.json` inside `sample-app/google-services.json`.
3. Build and run unit tests:
   ```bash
   ./gradlew test assembleDebug
   ```
4. Install on a connected Android device:
   ```bash
   ./gradlew :sample-app:installDebug
   ```

---

## Links & Documentation

- **Official SDK Page & Documentation:** [https://hosteday.com/sdks/hosteday-kotlin](https://hosteday.com/sdks/hosteday-kotlin)
- **GitHub Repository:** [https://github.com/mustafa3max/hosteday-kotlin](https://github.com/mustafa3max/hosteday-kotlin)
- **JitPack Package:** [https://jitpack.io/#mustafa3max/hosteday-kotlin](https://jitpack.io/#mustafa3max/hosteday-kotlin)

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

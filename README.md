# HosteDay Kotlin / Android SDK (`hosteday_kotlin`)

Official Kotlin / Android SDK for the HosteDay platform, matching the architecture, security policies, protocols, and behavior of standard `hosteday_flutter v2.4.0`.

---

## English Documentation

### 📦 Modular Architecture
`hosteday_kotlin` is designed as a multi-module Kotlin SDK:
- **`hosteday-core`**: Pure Kotlin JVM module (no Android dependencies). Features configuration parsing, URL resolver with origin locking & path traversal rejection, HTTP engine with strict filter/query rules, authentication flow, background jobs client, and thread-safe facade initialization.
- **`hosteday-realtime`**: Pusher v7 / Laravel Reverb compatible WebSocket client with dynamic channel authorization delegate, heartbeat ping/pong timer (120s inactivity / 30s pong timeout), automatic reconnect with exponential backoff, and presence channels.
- **`hosteday-notifications`**: Device token registration & unregistration with automatic HTTP 404 fallback mechanism to `/api/device-tokens`.
- **`hosteday-android`**: Android-specific implementations (`EncryptedSharedPreferences` for token storage, `ConnectivityManager.NetworkCallback` for live connection tracking, asset configuration loader).
- **`hosteday-compose`**: Jetpack Compose UI components (`HostedayConnectivityBanner`, `FeaturePaywallScreen`).
- **`sample-app`**: Sample Android application demonstrating full SDK integration.

---

### 🚀 Quick Start & Initialization

#### 1. Zero-Config / Standard Initialization (Android)
```kotlin
import com.hosteday.sdk.android.HostedayAndroid
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.core.config.HostedayConfig

// Initialize using assets/config/hosteday.json or custom config
HostedayAndroid.initialize(
    context = applicationContext,
    config = HostedayConfig(
        projectDomain = "myhost.hosteday.com",
        apiToken = "your-api-token",
        pusherKey = "your-pusher-key",
        connectRealtime = true
    )
)
```

#### 2. Static Facade Usage
```kotlin
// Auth Operations
val authResponse = Hosteday.auth.signInWithEmailAndPassword("user@example.com", "secret")
val currentUser = Hosteday.auth.currentUser
Hosteday.auth.signOut()

// HTTP Engine & Pagination
val page = Hosteday.http.getPage(
    endpoint = "products",
    withAuth = true,
    search = "phone"
) { jsonObject ->
    jsonObject["name"]?.jsonPrimitive?.content ?: ""
}

// Realtime Presence Channels
val presenceChannel = Hosteday.realtime?.subscribePresence("room-1")
presenceChannel?.listenPresenceMembersList { members ->
    println("Active members count: ${members.size}")
}

// Background Jobs
val job = Hosteday.jobs.dispatch("GenerateReportJob", mapOf("format" to "pdf"))
val jobStatus = Hosteday.jobs.getStatus(job.id)

// Connectivity & Feature Flags
val isOnline = Hosteday.isOnline
val pushEnabled = Hosteday.features.pushNotifications
```

---

### 🛡️ Security Policies & Rules
1. **Origin Lock:** Any absolute URL passed to HTTP methods is verified against `apiBaseUrl` origin to prevent header/token leakage.
2. **Path Traversal Rejection:** URL paths containing `..`, `.`, `%2e%2e`, `%2f`, `\`, fragments (`#`), or `userInfo` are strictly rejected with an `IllegalArgumentException`.
3. **Filter Encoding:** Supports index GET filters up to 20 rules matching regex `^[a-zA-Z0-9_]+$` and maximum 100 values per filter list encoded in Laravel format (`filters[status]=active` or `filters[status][]=active&filters[status][]=pending`).
4. **401 Authorization Pre-check:** If a request requires `withAuth = true` and no auth token is present, `HostedayAuthException(401)` is thrown before initiating the network call.

---

## التوثيق باللغة العربية (Arabic Documentation)

# حزمة مكتبة `hosteday_kotlin` الرسمية لمنصة HosteDay

مكتبة **Kotlin / Android SDK** رسمية ومتكاملة لمنصة HosteDay، مطابقة تماماً للمرجع القياسي `hosteday_flutter v2.4.0`.

---

## 🏗️ البنية المعيارية (Modular Architecture)
1. **`hosteday-core`**: نواة Kotlin خالصة تحتوي الإعدادات، محرك الشبكات CRUD، إدارة جلسات المستخدم والمصادقة، المهام الخلفية، وسياسات الأمان للروابط.
2. **`hosteday-realtime`**: محرك WebSockets متوافق مع Pusher v7 / Laravel Reverb، يدعم قنوات التواجد (Presence) ومفوض المصادقة الديناميكي للروابط الخاصة (`/api/broadcasting/auth-manual`).
3. **`hosteday-notifications`**: مزامنة توكنات الأجهزة مع آلية التراجع التلقائي 404 Fallback نحو `/api/device-tokens`.
4. **`hosteday-android`**: التخزين المشفر عبر `EncryptedSharedPreferences` ومراقبة الاتصال عبر `ConnectivityManager`.
5. **`hosteday-compose`**: مكونات Jetpack Compose جاهزة للاتصال وأعلام الميزات (`HostedayConnectivityBanner` و `FeaturePaywallScreen`).
6. **`sample-app`**: تطبيق Android نموذجي متكامل.

---

## 💻 مثال الاستخدام (Usage Example)

```kotlin
// التهيئة عبر تطبيق أندرويد
HostedayAndroid.initialize(
    context = context,
    config = HostedayConfig(
        projectDomain = "company.hosteday.com",
        apiToken = "X-Api-Token-Value"
    )
)

// استدعاء المصادقة
val response = Hosteday.auth.signInWithEmailAndPassword("user@domain.com", "password")

// الاشتراك في قناة التواجد اللحظية
val presence = Hosteday.realtime?.subscribePresence("chat-room")
presence?.listenPresenceMembersList { members ->
    // استلام قائمة الأعضاء المتواجدين حالياً
}
```

---

## ⚙️ الاختبارات والبناء (Testing & Building)

```bash
# تشغيل جميع اختبارات النواة والشبكات والـ WebSockets
./gradlew test

# بناء كافة الوحدات وتطبيق العينة
./gradlew assembleDebug
```
# hosteday-kotlin

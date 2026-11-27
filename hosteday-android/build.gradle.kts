import com.vanniktech.maven.publish.SonatypeHost

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.vanniktech.maven.publish")
}

group = "com.hosteday"
version = "1.0.1"

android {
    namespace = "com.hosteday.sdk.android"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    api(project(":hosteday-core"))
    api(project(":hosteday-realtime"))
    api(project(":hosteday-notifications"))

    implementation(platform("com.google.firebase:firebase-bom:32.7.2"))
    implementation("com.google.firebase:firebase-messaging-ktx")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")
}

mavenPublishing {
    publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL, automaticRelease = true)
    signAllPublications()
    coordinates("com.hosteday", project.name, "1.0.1")

    pom {
        name.set("HosteDay Android SDK")
        description.set("Android platform bindings, EncryptedSharedPreferences auth storage, and FCM integration for HosteDay.")
        inceptionYear.set("2026")
        url.set("https://hosteday.com/sdks/hosteday-kotlin")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("mustafa3max")
                name.set("Mustafa Max")
                url.set("https://github.com/mustafa3max")
            }
        }
        scm {
            url.set("https://github.com/mustafa3max/hosteday-kotlin")
            connection.set("scm:git:git://github.com/mustafa3max/hosteday-kotlin.git")
            developerConnection.set("scm:git:ssh://git@github.com/mustafa3max/hosteday-kotlin.git")
        }
    }
}

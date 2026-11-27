import com.vanniktech.maven.publish.SonatypeHost

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("com.vanniktech.maven.publish")
}

group = "com.hosteday"
version = "1.0.1"

android {
    namespace = "com.hosteday.sdk.compose"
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

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}

dependencies {
    api(project(":hosteday-core"))
    api(project(":hosteday-android"))

    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")

    testImplementation("junit:junit:4.13.2")
}

mavenPublishing {
    publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL, automaticRelease = true)
    signAllPublications()
    coordinates("com.hosteday", project.name, "1.0.1")

    pom {
        name.set("HosteDay Compose SDK")
        description.set("Jetpack Compose UI widgets (Connectivity Banner, Feature Paywall) for HosteDay.")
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

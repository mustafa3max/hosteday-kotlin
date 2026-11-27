import com.vanniktech.maven.publish.SonatypeHost

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.vanniktech.maven.publish")
}

group = "com.hosteday"
version = "1.0.1"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":hosteday-core"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")
}

mavenPublishing {
    publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL, automaticRelease = true)
    signAllPublications()
    coordinates("com.hosteday", project.name, "1.0.1")

    pom {
        name.set("HosteDay Notifications SDK")
        description.set("Push notification device token and topic subscription client for HosteDay.")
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

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "hosteday_kotlin"

include(":hosteday-core")
include(":hosteday-realtime")
include(":hosteday-notifications")
include(":hosteday-android")
include(":hosteday-compose")
include(":sample-app")

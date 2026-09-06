pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "AURA"

include(":app")

// core
include(":core:network")
include(":core:database")
include(":core:designsystem")
include(":core:common")

// architecture layers
include(":domain")
include(":data")

// playback & downloads
include(":player")
include(":downloads")

// features
include(":feature:home")
include(":feature:search")
include(":feature:library")
include(":feature:playlist")
include(":feature:playerscreen")
include(":feature:downloadsscreen")
include(":feature:auth")
include(":feature:profile")
include(":feature:admin")

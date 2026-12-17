rootProject.name = "Avalon"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        // Kraft is published to Maven Central (D8) — no GitHub Packages / GPR creds needed.
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":composeApp")
include(":androidApp")

// Phase 1 — data layer foundation (batch 1: infra only).
include(":core:domain")
include(":core:data")

// Design system — tokens -> atoms -> molecules (game-table-polish, board decision #35).
include(":core:designsystem:foundation")
include(":core:designsystem:atoms")
include(":core:designsystem:molecules")

// SPIKE (spike/web-target): wasmJs build of the kmpgen companion runtime, which publishes no
// wasm variant. Substituted for the Maven artifact on wasmJs configurations only (root build).
include(":spike:kmpgen-companion-wasm")

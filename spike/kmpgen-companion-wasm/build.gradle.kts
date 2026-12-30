import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// SPIKE (spike/web-target): wasmJs-only build of the vendored kmpgen companion. See README.md.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
        freeCompilerArgs.add("-opt-in=kotlin.io.encoding.ExperimentalEncodingApi")
        freeCompilerArgs.add("-opt-in=kotlin.contracts.ExperimentalContracts")
    }

    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.coroutines.core)
                api(libs.kotlinx.serialization.json)
                api(libs.ktor.client.core)
                api(libs.ktor.client.content.negotiation)
                api("io.ktor:ktor-client-encoding:${libs.versions.ktor.get()}")
                api(libs.ktor.client.auth)
                api(libs.ktor.serialization.kotlinx.json)
                api(libs.ktor.client.logging)
                api(libs.arrow.core)
                // Same versions the published companion 1.3.0 declares in its .module file.
                api(libs.kotlinx.datetime)
                api("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.4.0")
                api("androidx.compose.runtime:runtime-annotation:1.10.6")
            }
        }
        wasmJsMain {
            dependencies {
                implementation("io.ktor:ktor-client-js:${libs.versions.ktor.get()}")
            }
        }
    }
}

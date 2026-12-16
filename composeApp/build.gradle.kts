import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.convention.cmp.library)
}

// :composeApp is a KMP library — shared UI + wiring consumed by :androidApp,
// :iosApp (framework), and the desktop JVM binary. Phase 0 skeleton: no feature
// modules wired yet.
kotlin {
    // The single iOS framework produced by this project (see CLAUDE.md — library modules
    // build klibs only). Linking runs on macOS; Linux hosts stop at klib compilation.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    // SPIKE (spike/web-target): the browser app. The target itself comes from the
    // kmp.library convention; this only makes :composeApp produce a runnable bundle.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.core.domain)
                implementation(projects.core.data)
                implementation(projects.core.designsystem.molecules)

                implementation(libs.bundles.koin.compose.common)
                implementation(libs.kotlinx.serialization.json)

                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)

                implementation(libs.jetbrains.compose.navigation)
                implementation(libs.jetbrains.compose.viewmodel)
                implementation(libs.jetbrains.lifecycle.viewmodel)
                implementation(libs.jetbrains.lifecycle.compose)
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.turbine)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "hu.blu3berry.avalon.MainKt"
        nativeDistributions {
            // Without targetFormats, packageDistributionForCurrentOS has nothing to build and
            // reports success as a no-op. Msi on Windows, Deb on the Linux CI runner.
            // Dmg is left out: jpackage rejects a 0.x MAJOR version on macOS.
            targetFormats(TargetFormat.Msi, TargetFormat.Deb)
            packageName = libs.versions.desktopPackageName.get()
            packageVersion = libs.versions.projectVersionName.get()
        }
    }
}

// DesignSystemConventionsTest scans production sources across the repo (not only this
// module's classes), so the scanned trees are declared inputs: editing a screen re-runs it
// instead of reusing a cached pass.
tasks.withType<Test>().configureEach {
    val repoRoot = rootDir
    systemProperty("avalon.repoRoot", repoRoot.absolutePath)
    inputs.dir(layout.projectDirectory.dir("src")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(repoRoot.resolve("androidApp/src")).withPathSensitivity(PathSensitivity.RELATIVE)
}


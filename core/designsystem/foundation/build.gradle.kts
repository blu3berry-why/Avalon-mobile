plugins {
    alias(libs.plugins.convention.cmp.library)
}

// :core:designsystem:foundation — design tokens (colour, type, spacing, shape, sizes) and
// AvalonTheme. The bottom layer: depends on nothing in this project. Mirrors Re-Claw's
// core/designsystem/foundation.
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlin.stdlib)
                implementation(compose.runtime)
                implementation(compose.components.resources)
            }
        }
    }
}

compose.resources {
    packageOfResClass = "hu.blu3berry.avalon.designsystem.foundation.resources"
}

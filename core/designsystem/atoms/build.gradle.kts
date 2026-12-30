plugins {
    alias(libs.plugins.convention.cmp.library)
}

// :core:designsystem:atoms — single-purpose controls styled only from foundation tokens.
// May depend on foundation and nothing else in this project (molecules sit above).
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(compose.runtime)
                api(projects.core.designsystem.foundation)
            }
        }
    }
}

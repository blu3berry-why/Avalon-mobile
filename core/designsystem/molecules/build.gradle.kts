plugins {
    alias(libs.plugins.convention.cmp.library)
}

// :core:designsystem:molecules — compositions of atoms (scaffold, rows, dialogs). May depend
// on atoms and foundation; screens in :composeApp sit above.
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(compose.runtime)
                api(projects.core.designsystem.atoms)
            }
        }
    }
}

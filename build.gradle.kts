plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.hot.reload) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.kmpgen) apply false
}
// SPIKE (spike/web-target): kmpgen's companion runtime has no wasmJs variant, so wasmJs
// classpaths resolve a vendored copy instead. Other targets keep the published artifact.
subprojects {
    if (path.startsWith(":spike:")) return@subprojects
    configurations.matching { it.name.startsWith("wasmJs") }.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(module("com.kroegerama.openapi-kmp-gen:companion"))
                .using(project(":spike:kmpgen-companion-wasm"))
                .because("SPIKE: companion publishes no wasmJs variant")
        }
    }
}

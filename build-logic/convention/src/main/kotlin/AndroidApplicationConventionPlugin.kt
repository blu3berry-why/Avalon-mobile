import com.android.build.api.dsl.ApplicationExtension
import hu.blu3berry.avalon.convention.configureKotlinAndroid
import hu.blu3berry.avalon.convention.libs
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import java.util.Properties

class AndroidApplicationConventionPlugin: Plugin<Project> {
    override fun apply(target: Project) {
        with(target){
            with(pluginManager){
                apply("com.android.application")
                // Kotlin Android plugin must be applied for .kt sources in src/main/kotlin
                // to compile. Previously :composeApp was the only consumer of this convention
                // (via cmp.application → kotlin.multiplatform, which provided Kotlin support).
                // After Step B's split, :androidApp uses this convention without KMP, so we
                // need the standalone Kotlin Android plugin here.
                // (AGP 9 will switch to built-in Kotlin via android.builtInKotlin=true; this
                // explicit plugin application becomes redundant there.)
                apply("org.jetbrains.kotlin.android")
            }
            extensions.configure<ApplicationExtension>{
                namespace = "hu.blu3berry.avalon"

                defaultConfig {
                    applicationId = libs.findVersion("projectApplicationId").get().toString()
                    targetSdk = libs.findVersion("projectTargetSdkVersion").get().toString().toInt()
                    versionCode = libs.findVersion("projectVersionCode").get().toString().toInt()
                    versionName = libs.findVersion("projectVersionName").get().toString()
                }
                packaging {
                    resources {
                        excludes += "/META-INF/{AL2.0,LGPL2.1}"
                    }
                }
                // Release signing from keystore.properties (git-ignored, repo root) or
                // AVALON_KEYSTORE_* environment variables (CI). When neither is present the
                // release variant builds unsigned, so a contributor without the keystore can
                // still assemble it. See docs/release.md.
                val releaseSigning = target.releaseSigningProperties()
                if (releaseSigning != null) {
                    signingConfigs {
                        create("release") {
                            storeFile = target.rootProject.file(releaseSigning.getValue("storeFile"))
                            storePassword = releaseSigning.getValue("storePassword")
                            keyAlias = releaseSigning.getValue("keyAlias")
                            keyPassword = releaseSigning.getValue("keyPassword")
                        }
                    }
                }
                buildTypes {
                    getByName("release") {
                        isMinifyEnabled = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                        if (releaseSigning != null) {
                            signingConfig = signingConfigs.getByName("release")
                        }
                    }
                }

                configureKotlinAndroid(this)
            }
        }
    }

    /**
     * The four release-signing values, or null when any is missing (→ unsigned release).
     * `keystore.properties` at the repo root wins; otherwise `AVALON_KEYSTORE_FILE`,
     * `AVALON_KEYSTORE_PASSWORD`, `AVALON_KEY_ALIAS`, `AVALON_KEY_PASSWORD`.
     */
    private fun Project.releaseSigningProperties(): Map<String, String>? {
        val file = rootProject.file("keystore.properties")
        val values = if (file.exists()) {
            val props = Properties().apply { file.inputStream().use(::load) }
            SIGNING_KEYS.associate { (key, _) -> key to props.getProperty(key) }
        } else {
            SIGNING_KEYS.associate { (key, env) -> key to providers.environmentVariable(env).orNull }
        }
        return if (values.values.all { !it.isNullOrBlank() }) values.mapValues { it.value!! } else null
    }

    private companion object {
        val SIGNING_KEYS = listOf(
            "storeFile" to "AVALON_KEYSTORE_FILE",
            "storePassword" to "AVALON_KEYSTORE_PASSWORD",
            "keyAlias" to "AVALON_KEY_ALIAS",
            "keyPassword" to "AVALON_KEY_PASSWORD",
        )
    }
}
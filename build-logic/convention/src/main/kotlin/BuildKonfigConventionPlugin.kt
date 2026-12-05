import com.codingfeline.buildkonfig.compiler.FieldSpec.Type
import com.codingfeline.buildkonfig.gradle.BuildKonfigExtension
import hu.blu3berry.avalon.convention.pathToPackageName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class BuildKonfigConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.codingfeline.buildkonfig")
            }

            // Read the requested flavor from a Gradle property; default to "dev".
            // Run with: ./gradlew :androidApp:assembleRelease -Pflavor=production
            val flavor = (target.findProperty("flavor") as? String) ?: "dev"

            // Resolved here and written into the single default config, rather than through
            // BuildKonfig's named `defaultConfigs("<flavor>")`: those only activate from
            // BuildKonfig's own `buildkonfig.flavor` property, so with `-Pflavor` they were
            // silently ignored and every flavor shipped the dev URLs.
            val (gameBaseUrl, authBaseUrl) = when (flavor) {
                "dev" -> devGameBaseUrl() to devAuthBaseUrl()
                "staging" -> stagingGameBaseUrl() to stagingAuthBaseUrl()
                "production" -> PRODUCTION_BASE_URL to PRODUCTION_BASE_URL
                else -> error("Unknown -Pflavor=$flavor. Known flavors: dev, staging, production.")
            }

            extensions.configure<BuildKonfigExtension> {
                packageName.set(target.pathToPackageName())

                defaultConfigs {
                    buildConfigField(Type.STRING, "GAME_BASE_URL", gameBaseUrl)
                    buildConfigField(Type.STRING, "AUTH_BASE_URL", authBaseUrl)
                }
            }
        }
    }

    // Two base URLs because Avalon runs two services: avalon-spring serves the game/lobby/user
    // endpoints, ForwardAuth serves login/register. Ports match docker-compose.yml in the
    // deploy repo (game 48080:8080, forwardauth 5000:5000).
    //
    // Trailing slash is required: Ktor's DefaultRequest plugin merges the base into the
    // request URL via RFC-3986 relative-resolution, which treats a base without trailing
    // slash as a "file" and drops its last segment when the request URL has its own path.
    // Avalon's endpoints hang off the root (no `/api/v1` prefix).
    private fun devGameBaseUrl(): String = "http://localhost:48080/"

    private fun devAuthBaseUrl(): String = "http://localhost:5000/"

    // Staging URLs are placeholders pending Coolify provisioning; they mirror dev so the
    // staging build still resolves a usable URL.
    private fun stagingGameBaseUrl(): String = "http://localhost:48080/"

    private fun stagingAuthBaseUrl(): String = "http://localhost:5000/"

    private companion object {
        // One host for both services: the k3s Traefik IngressRoute routes /login and /register
        // to the auth service and everything else to the game service through forwardAuth
        // (backend change deploy-auth-gateway-k3s). Must be https — the release network
        // security config denies cleartext, so an http URL here fails at runtime, not build time.
        const val PRODUCTION_BASE_URL = "https://avalon.blu3berry.com/"
    }
}

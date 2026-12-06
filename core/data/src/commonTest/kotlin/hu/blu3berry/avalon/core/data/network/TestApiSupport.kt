package hu.blu3berry.avalon.core.data.network

import hu.blu3berry.avalon.core.data.storage.InMemoryTokenStorage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import hu.blu3berry.avalon.core.data.generated.auth.Api as AuthApi
import hu.blu3berry.avalon.core.data.generated.game.Api as GameApi

/**
 * The generated `Api` objects are process-wide singletons (kmpgen hardcodes `Api.client`),
 * so HTTP-level tests unavoidably mutate global state. Containment rules:
 *
 * - Only data-layer tests may touch the generated `Api` objects, and only through
 *   [useGameApiEngine], which fully re-points base URL + client at the test's own engine —
 *   no state survives from a previous test. The test task is a single sequential JVM, so
 *   there is no concurrent mutation.
 * - Screen-level tests (composeApp) must fake the repository interfaces instead of HTTP;
 *   they never load this module's test sources, let alone the generated singletons.
 */
fun useGameApiEngine(engine: MockEngine) {
    GameApi.baseUrl = Url("http://avalon.test/")
    GameApi.updateClient(
        json = AvalonJson,
        createHttpClient = { decorator ->
            createHttpClient(
                engine = engine,
                tokenStorage = InMemoryTokenStorage(),
                decorator = decorator,
            )
        },
    )
}

/** [useGameApiEngine] for the ForwardAuth `Api` singleton (login / register). */
fun useAuthApiEngine(engine: MockEngine) {
    AuthApi.baseUrl = Url("http://auth.avalon.test/")
    AuthApi.updateClient(
        json = AvalonJson,
        createHttpClient = { decorator ->
            createHttpClient(
                engine = engine,
                tokenStorage = InMemoryTokenStorage(),
                decorator = decorator,
            )
        },
    )
}

fun MockRequestHandleScope.respondJson(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(
    content = body,
    status = status,
    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
)

/** The serialized request body, for asserting on what actually went over the wire. */
suspend fun HttpRequestData.bodyText(): String = body.toByteArray().decodeToString()

/** Replies with [bodies] in order, repeating the last one for every further request. */
fun jsonEngine(vararg bodies: String): MockEngine {
    var call = 0
    return MockEngine {
        val body = bodies[call.coerceAtMost(bodies.lastIndex)]
        call++
        respond(
            content = body,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }
}

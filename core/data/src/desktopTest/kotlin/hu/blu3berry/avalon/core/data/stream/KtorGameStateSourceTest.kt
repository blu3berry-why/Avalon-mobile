package hu.blu3berry.avalon.core.data.stream

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import hu.blu3berry.avalon.core.data.network.createGameStateStreamClient
import hu.blu3berry.avalon.core.data.storage.InMemoryTokenStorage
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.Url
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The real wire path on the desktop engine (OkHttp, as in production): Ktor client SSE against
 * a local JDK HTTP server speaking the format of avalon-spring `docs/game-state-sse.md` — a
 * `state` event per snapshot, `:heartbeat` comments in between. `MockEngine` cannot stand in
 * here: it lacks `SSECapability`, and SSE-capable engines build the session themselves.
 */
class KtorGameStateSourceTest {

    private val server: HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val seenAuthorization = mutableListOf<String?>()
    private val seenPaths = mutableListOf<String>()

    @AfterTest
    fun stopServer() = server.stop(0)

    private fun infoLine(round: Int) =
        """{"started":true,"winner":"NOT_DECIDED","scores":["GOOD"],"currentRound":$round,""" +
            """"isAdventure":false,"currentAdventure":1,"king":"arthur","failCounter":0,""" +
            """"selectedForAdventure":[],"playersName":["arthur"],"assassinHasGuessed":false,""" +
            """"playerSelectNum":2}"""

    private fun serve(status: Int, body: String = "") {
        server.createContext("/") { exchange: HttpExchange ->
            seenPaths += exchange.requestURI.path
            seenAuthorization += exchange.requestHeaders.getFirst("Authorization")
            val bytes = body.encodeToByteArray()
            if (status == 200) exchange.responseHeaders.add("Content-Type", "text/event-stream")
            exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    private fun source(): KtorGameStateSource {
        val tokens = InMemoryTokenStorage().apply { runBlocking { saveToken("jwt-123") } }
        return KtorGameStateSource(
            client = createGameStateStreamClient(OkHttp.create(), tokens),
            baseUrl = Url("http://127.0.0.1:${server.address.port}/"),
        )
    }

    @Test
    fun `decodes state events, skips heartbeats and other events, completes on close`() = runBlocking {
        serve(
            200,
            buildString {
                append("event:state\ndata:${infoLine(1)}\n\n")
                append(":heartbeat\n\n")
                append("event:other\ndata:ignored\n\n")
                append("event:state\ndata:${infoLine(2)}\n\n")
            },
        )

        val states = source().states("ABCD").toList()

        assertEquals(listOf(1, 2), states.map { it.currentRound })
        assertEquals(listOf("/game/ABCD/stream"), seenPaths)
        assertEquals(listOf<String?>("Bearer jwt-123"), seenAuthorization)
    }

    @Test
    fun `an unknown lobby is reported as a rejection carrying 404`() = runBlocking {
        serve(404)

        val rejected = assertFailsWith<GameStateStreamRejected> { source().states("NOPE").toList() }

        assertEquals(404, rejected.status)
    }

    @Test
    fun `an expired session is reported as a rejection carrying 401`() = runBlocking {
        serve(401)

        val rejected = assertFailsWith<GameStateStreamRejected> { source().states("ABCD").toList() }

        assertEquals(401, rejected.status)
    }
}

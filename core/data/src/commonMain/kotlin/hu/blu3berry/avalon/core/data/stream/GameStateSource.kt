package hu.blu3berry.avalon.core.data.stream

import hu.blu3berry.avalon.core.data.generated.game.models.Info
import hu.blu3berry.avalon.core.data.network.AvalonJson
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.sse.SSEClientException
import io.ktor.client.plugins.sse.sse
import io.ktor.client.plugins.timeout
import io.ktor.client.request.url
import io.ktor.http.Url
import io.ktor.http.appendPathSegments
import io.ktor.http.takeFrom
import io.ktor.http.URLBuilder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow

/**
 * The wire half of the game-state stream (board #39, avalon-spring `docs/game-state-sse.md`).
 *
 * [states] emits each `state` event's payload, completes when the server closes the stream,
 * and throws when it fails — [GameStateStreamRejected] when the server answered with an HTTP
 * error. Reconnect, re-fetch and the polling fallback are the repository's job, so tests can
 * drive them with a fake source.
 */
fun interface GameStateSource {
    fun states(lobbyCode: String): Flow<Info>
}

/** The stream request was answered with a non-2xx [status] (401 expired session, 404 …). */
class GameStateStreamRejected(val status: Int) : Exception("Game-state stream rejected: HTTP $status")

/**
 * [GameStateSource] over Ktor client SSE. [client] must have the `SSE` plugin and the bearer
 * interceptor installed (see `createGameStateStreamClient`); the gateway turns the token into
 * the identity header, exactly as for `GET /game/{lobbyCode}`.
 */
class KtorGameStateSource(
    private val client: HttpClient,
    private val baseUrl: Url,
) : GameStateSource {

    override fun states(lobbyCode: String): Flow<Info> = channelFlow {
        val streamUrl = URLBuilder().takeFrom(baseUrl)
            .appendPathSegments("game", lobbyCode, "stream")
            .build()
        try {
            client.sse(
                request = {
                    url(streamUrl)
                    // The stream is endless by design; only a silent socket (no heartbeat for
                    // longer than the socket timeout) should end it.
                    timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
                },
            ) {
                incoming.collect { event ->
                    if (event.event == STATE_EVENT) {
                        event.data?.let { send(AvalonJson.decodeFromString(Info.serializer(), it)) }
                    }
                }
            }
        } catch (e: SSEClientException) {
            val status = e.response?.status?.value
            if (status != null && status !in 200..299) throw GameStateStreamRejected(status)
            throw e
        }
    }

    private companion object {
        const val STATE_EVENT = "state"
    }
}

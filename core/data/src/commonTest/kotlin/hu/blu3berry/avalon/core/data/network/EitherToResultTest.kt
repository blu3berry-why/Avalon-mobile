package hu.blu3berry.avalon.core.data.network

import app.cash.turbine.test
import arrow.core.Either
import arrow.core.left
import com.kroegerama.openapi.kmp.gen.companion.CallException
import com.kroegerama.openapi.kmp.gen.companion.HttpCallResponse
import com.kroegerama.openapi.kmp.gen.companion.IOCallException
import com.kroegerama.openapi.kmp.gen.companion.SerializationException
import com.kroegerama.openapi.kmp.gen.companion.UnexpectedCallException
import hu.blu3berry.avalon.core.data.generated.game.api.LobbyControllerApi
import hu.blu3berry.avalon.core.data.session.SessionManagerImpl
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.session.AuthEvent
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The status-code table is driven through the real generated client so the `HttpCallException`
 * is the one kmpgen's `eitherRequest` actually builds. The exception branches are constructed
 * directly: provoking each from a transport is library behaviour, not ours.
 */
class EitherToResultTest {

    private val statusTable = mapOf(
        400 to DataError.Network.BAD_REQUEST,
        401 to DataError.Network.UNAUTHORIZED,
        403 to DataError.Network.FORBIDDEN,
        404 to DataError.Network.NOT_FOUND,
        408 to DataError.Network.REQUEST_TIMEOUT,
        409 to DataError.Network.CONFLICT,
        413 to DataError.Network.PAYLOAD_TOO_LARGE,
        429 to DataError.Network.TOO_MANY_REQUESTS,
        500 to DataError.Network.SERVER_ERROR,
        503 to DataError.Network.SERVICE_UNAVAILABLE,
        // "other": an unlisted 4xx and an unlisted 5xx.
        418 to DataError.Network.UNKNOWN,
        502 to DataError.Network.UNKNOWN,
    )

    private fun respondingWith(code: Int) =
        useGameApiEngine(MockEngine { respondError(HttpStatusCode.fromValue(code)) })

    private fun <D> failureOf(result: Result<D, DataError.Network>): DataError.Network =
        assertIs<Result.Failure<D, DataError.Network>>(result).error

    @Test
    fun `every status code maps onto its DataError`() = runTest {
        statusTable.forEach { (code, expected) ->
            respondingWith(code)
            val result = LobbyControllerApi.getPlayerNames(lobbyCode = "ABCD").toResult()
            assertEquals(expected, failureOf(result), "HTTP $code")
        }
    }

    @Test
    fun `only a 401 raises a session-expired event`() = runTest {
        val sessionManager = SessionManagerImpl()
        sessionManager.events.test {
            statusTable.keys.filter { it != 401 }.forEach { code ->
                respondingWith(code)
                LobbyControllerApi.getPlayerNames(lobbyCode = "ABCD").toResult(sessionManager)
            }
            expectNoEvents()

            respondingWith(401)
            LobbyControllerApi.getPlayerNames(lobbyCode = "ABCD").toResult(sessionManager)
            assertEquals(AuthEvent.SessionExpired, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `IOCallException maps to NO_INTERNET`() {
        val left: Either<CallException, HttpCallResponse<String>> =
            IOCallException("offline", kotlinx.io.IOException("offline")).left()
        assertEquals(DataError.Network.NO_INTERNET, failureOf(left.toResult()))
    }

    @Test
    fun `SerializationException maps to SERIALIZATION`() {
        val left: Either<CallException, HttpCallResponse<String>> =
            SerializationException("bad body", ContentConvertException("bad body")).left()
        assertEquals(DataError.Network.SERIALIZATION, failureOf(left.toResult()))
    }

    @Test
    fun `UnexpectedCallException maps to UNKNOWN`() {
        val left: Either<CallException, HttpCallResponse<String>> =
            UnexpectedCallException("boom", IllegalStateException("boom")).left()
        assertEquals(DataError.Network.UNKNOWN, failureOf(left.toResult()))
    }
}

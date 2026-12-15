package hu.blu3berry.avalon.core.data.repository

import app.cash.turbine.test
import hu.blu3berry.avalon.core.data.network.jsonEngine
import hu.blu3berry.avalon.core.data.network.useGameApiEngine
import hu.blu3berry.avalon.core.data.session.SessionManagerImpl
import hu.blu3berry.avalon.core.data.stream.GameStateSource
import hu.blu3berry.avalon.core.domain.model.Character
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.session.AuthEvent
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/** For tests that never subscribe to the stream: fails loudly if they do. */
private val NoStream = GameStateSource { error("this test must not open the game-state stream") }

/**
 * Exercises the repository through a mocked transport rather than a mocked data source, so the
 * generated client, the JSON config, and the `Either -> Result` bridge are all in the loop.
 */
class GameRepositoryImplTest {

    private fun infoJson(winner: String) = """
        {
          "started": true,
          "winner": "$winner",
          "scores": ["GOOD"],
          "currentRound": 1,
          "isAdventure": false,
          "currentAdventure": 1,
          "king": "arthur",
          "failCounter": 0,
          "selectedForAdventure": [],
          "playersName": ["arthur"],
          "assassinHasGuessed": false,
          "playerSelectNum": 2
        }
    """.trimIndent()

    @Test
    fun `getGameInfo maps the response onto the domain model`() = runTest {
        val sessionManager = SessionManagerImpl()
        useGameApiEngine(jsonEngine(infoJson("GOOD")))

        val result = GameRepositoryImpl(sessionManager, NoStream).getGameInfo("ABCD")

        val info = assertIs<Result.Success<GameInfo, DataError.Network>>(result).data
        assertEquals(Winner.GOOD, info.winner)
        assertEquals(listOf("arthur"), info.players)
    }

    @Test
    fun `with the stream switched off observeGameInfo polls and only re-emits on change`() = runTest {
        val sessionManager = SessionManagerImpl()
        // First poll NOT_DECIDED, every later poll GOOD: three ticks, two distinct emissions.
        useGameApiEngine(jsonEngine(infoJson("NOT_DECIDED"), infoJson("GOOD")))

        val repository = GameRepositoryImpl(sessionManager, NoStream, useStream = false, pollInterval = 10.milliseconds)

        repository.observeGameInfo("ABCD").test {
            val first = assertIs<Result.Success<GameInfo, DataError.Network>>(awaitItem()).data
            assertEquals(Winner.NOT_DECIDED, first.winner)

            val second = assertIs<Result.Success<GameInfo, DataError.Network>>(awaitItem()).data
            assertEquals(Winner.GOOD, second.winner)

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a failed poll is emitted rather than terminating the flow`() = runTest {
        val sessionManager = SessionManagerImpl()
        var call = 0
        val engine = MockEngine {
            if (call++ == 0) {
                respondError(HttpStatusCode.ServiceUnavailable)
            } else {
                respond(
                    content = infoJson("GOOD"),
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        }
        useGameApiEngine(engine)

        val repository = GameRepositoryImpl(sessionManager, NoStream, useStream = false, pollInterval = 10.milliseconds)

        repository.observeGameInfo("ABCD").test {
            assertEquals(
                DataError.Network.SERVICE_UNAVAILABLE,
                assertIs<Result.Failure<GameInfo, DataError.Network>>(awaitItem()).error,
            )
            assertIs<Result.Success<GameInfo, DataError.Network>>(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a 401 stops the poll loop instead of re-raising the event every tick`() = runTest {
        val sessionManager = SessionManagerImpl()
        var calls = 0
        useGameApiEngine(
            MockEngine {
                calls++
                respondError(HttpStatusCode.Unauthorized)
            },
        )

        val repository = GameRepositoryImpl(sessionManager, NoStream, useStream = false, pollInterval = 10.milliseconds)

        repository.observeGameInfo("ABCD").test {
            assertEquals(
                DataError.Network.UNAUTHORIZED,
                assertIs<Result.Failure<GameInfo, DataError.Network>>(awaitItem()).error,
            )
            // The flow completes rather than polling on with a token the gateway has rejected.
            awaitComplete()
        }
        assertEquals(1, calls)
    }

    /** Records each request's path and body, answering 200 with [response]. */
    private class RecordingEngine(response: String = """{"message":"OK"}""") {
        val requests = mutableListOf<Pair<String, String>>()
        val engine = MockEngine { request ->
            requests += request.url.encodedPath to (request.body as TextContent).text
            respond(
                content = response,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
    }

    private fun bodyOf(json: String) = Json.parseToJsonElement(json).jsonObject

    @Test
    fun `team vote sends uservote and the caller's username to the vote endpoint`() = runTest {
        val recorder = RecordingEngine()
        useGameApiEngine(recorder.engine)

        val result = GameRepositoryImpl(SessionManagerImpl(), NoStream).voteOnTeam("ABCD", "arthur", approve = true)

        assertIs<Result.Success<Unit, DataError.Network>>(result)
        val (path, body) = recorder.requests.single()
        assertEquals("/game/ABCD/vote", path)
        assertEquals(true, bodyOf(body).getValue("uservote").jsonPrimitive.boolean)
        assertEquals("arthur", bodyOf(body).getValue("username").jsonPrimitive.content)
    }

    @Test
    fun `quest vote sends uservote and the caller's username to the adventure endpoint`() = runTest {
        val recorder = RecordingEngine()
        useGameApiEngine(recorder.engine)

        GameRepositoryImpl(SessionManagerImpl(), NoStream).voteOnAdventure("ABCD", "arthur", succeed = false)

        val (path, body) = recorder.requests.single()
        assertEquals("/game/ABCD/adventureVote", path)
        assertEquals(false, bodyOf(body).getValue("uservote").jsonPrimitive.boolean)
        assertEquals("arthur", bodyOf(body).getValue("username").jsonPrimitive.content)
    }

    @Test
    fun `an Arnold character maps to a good role that sees no one`() = runTest {
        useGameApiEngine(jsonEngine("""{"name":"ARNOLD","sees":[]}"""))

        val result = GameRepositoryImpl(SessionManagerImpl(), NoStream).getCharacter("ABCD")

        val character = assertIs<Result.Success<Character, DataError.Network>>(result).data
        assertEquals(Role.ARNOLD, character.role)
        assertFalse(character.role.isEvil)
        assertTrue(character.sees.isEmpty())
    }

    @Test
    fun `a 401 raises a session-expired event`() = runTest {
        val sessionManager = SessionManagerImpl()
        useGameApiEngine(MockEngine { respondError(HttpStatusCode.Unauthorized) })

        sessionManager.events.test {
            GameRepositoryImpl(sessionManager, NoStream).getGameInfo("ABCD")
            // kmpgen's `eitherRequest` never lets a non-2xx reach the HttpClient response
            // validator — it folds the status into `Either.Left` first. The bridge in
            // `EitherToResult.kt` is therefore the only thing that reports an expired session.
            assertEquals(AuthEvent.SessionExpired, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}

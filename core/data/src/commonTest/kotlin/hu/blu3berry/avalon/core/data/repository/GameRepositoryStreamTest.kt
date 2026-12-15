package hu.blu3berry.avalon.core.data.repository

import app.cash.turbine.test
import hu.blu3berry.avalon.core.data.generated.game.models.Info
import hu.blu3berry.avalon.core.data.network.AvalonJson
import hu.blu3berry.avalon.core.data.network.respondJson
import hu.blu3berry.avalon.core.data.network.useGameApiEngine
import hu.blu3berry.avalon.core.data.session.SessionManagerImpl
import hu.blu3berry.avalon.core.data.stream.GameStateSource
import hu.blu3berry.avalon.core.data.stream.GameStateStreamRejected
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.session.AuthEvent
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds

/**
 * `observeGameInfo` over the game-state stream (board #39), with a fake [GameStateSource] for
 * the stream and a `MockEngine` for the `GET /game/{lobbyCode}` re-fetch and polling fallback.
 * Backoff delays run on the test scheduler's virtual time.
 */
class GameRepositoryStreamTest {

    private fun infoJson(winner: String = "NOT_DECIDED", round: Int = 1) = """
        {"started":true,"winner":"$winner","scores":["GOOD"],"currentRound":$round,
         "isAdventure":false,"currentAdventure":1,"king":"arthur","failCounter":0,
         "selectedForAdventure":[],"playersName":["arthur"],"assassinHasGuessed":false,
         "playerSelectNum":2}
    """.trimIndent()

    private fun info(winner: String = "NOT_DECIDED", round: Int = 1): Info =
        AvalonJson.decodeFromString(Info.serializer(), infoJson(winner, round))

    /** Plays [connections] in order, one per `states()` subscription; the last one repeats. */
    private class FakeGameStateSource(
        private vararg val connections: suspend FlowCollector<Info>.() -> Unit,
    ) : GameStateSource {
        var connects = 0
            private set

        override fun states(lobbyCode: String): Flow<Info> = flow {
            val connection = connections[connects.coerceAtMost(connections.lastIndex)]
            connects++
            connection()
        }
    }

    /** Answers every GET with round = 1, 2, 3, … so each response is a distinct state. */
    private class CountingGetEngine {
        var calls = 0
            private set
        val engine = MockEngine {
            calls++
            respondJson(infoJsonFor(round = calls))
        }
        private fun infoJsonFor(round: Int) = """
            {"started":true,"winner":"NOT_DECIDED","scores":["GOOD"],"currentRound":$round,
             "isAdventure":false,"currentAdventure":1,"king":"arthur","failCounter":0,
             "selectedForAdventure":[],"playersName":["arthur"],"assassinHasGuessed":false,
             "playerSelectNum":2}
        """.trimIndent()
    }

    private val failing: suspend FlowCollector<Info>.() -> Unit = { throw IllegalStateException("stream dropped") }

    private fun repository(source: GameStateSource) =
        GameRepositoryImpl(SessionManagerImpl(), source, useStream = true, pollInterval = 10.milliseconds)

    private fun Result<GameInfo, DataError.Network>.data(): GameInfo =
        assertIs<Result.Success<GameInfo, DataError.Network>>(this).data

    @Test
    fun `the first state event is the observed state, with no GET`() = runTest {
        val get = CountingGetEngine()
        useGameApiEngine(get.engine)
        val source = FakeGameStateSource({
            emit(info(winner = "NOT_DECIDED"))
            awaitCancellation()
        })

        repository(source).observeGameInfo("ABCD").test {
            val first = awaitItem().data()
            assertEquals(Winner.NOT_DECIDED, first.winner)
            assertEquals(listOf("arthur"), first.players)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(0, get.calls)
        assertEquals(1, source.connects)
    }

    @Test
    fun `later state events replace the state, identical snapshots are emitted once`() = runTest {
        useGameApiEngine(CountingGetEngine().engine)
        val source = FakeGameStateSource({
            emit(info(round = 1))
            emit(info(round = 1)) // two quick actions can produce the same snapshot twice
            emit(info(round = 2))
            emit(info(winner = "GOOD", round = 2))
            awaitCancellation()
        })

        repository(source).observeGameInfo("ABCD").test {
            assertEquals(1, awaitItem().data().currentRound)
            assertEquals(2, awaitItem().data().currentRound)
            assertEquals(Winner.GOOD, awaitItem().data().winner)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a dropped stream re-fetches the full state with the GET, then reconnects`() = runTest {
        val get = CountingGetEngine()
        useGameApiEngine(get.engine)
        val source = FakeGameStateSource(
            {
                emit(info(round = 10))
                throw IllegalStateException("stream dropped")
            },
            {
                emit(info(round = 20))
                awaitCancellation()
            },
        )

        repository(source).observeGameInfo("ABCD").test {
            assertEquals(10, awaitItem().data().currentRound) // stream, first connect
            assertEquals(1, awaitItem().data().currentRound) // GET re-fetch on reconnect
            assertEquals(20, awaitItem().data().currentRound) // stream, second connect
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, get.calls)
        assertEquals(2, source.connects)
    }

    @Test
    fun `a stream that keeps failing falls back to polling the GET`() = runTest {
        val get = CountingGetEngine()
        useGameApiEngine(get.engine)
        val source = FakeGameStateSource(failing)

        repository(source).observeGameInfo("ABCD").test {
            // One re-fetch per reconnect after failures 1, 2 and 3; then polling takes over.
            repeat(GameRepositoryImpl.MAX_STREAM_FAILURES + 2) { index ->
                assertEquals(index + 1, awaitItem().data().currentRound)
            }
            cancelAndIgnoreRemainingEvents()
        }
        // The stream was tried exactly up to the limit and never again once polling started.
        assertEquals(GameRepositoryImpl.MAX_STREAM_FAILURES, source.connects)
    }

    @Test
    fun `a connection that delivered an event resets the failure count`() = runTest {
        useGameApiEngine(CountingGetEngine().engine)
        val deliverThenDrop: suspend FlowCollector<Info>.() -> Unit = {
            emit(info(round = 100))
            throw IllegalStateException("stream dropped")
        }
        val source = FakeGameStateSource(
            failing, failing, failing,
            deliverThenDrop,
            failing, failing, failing,
            {
                emit(info(round = 200))
                awaitCancellation()
            },
        )

        repository(source).observeGameInfo("ABCD").test {
            // Six failures in total, but never four in a row: the stream must still be in use.
            while (awaitItem().data().currentRound != 200) Unit
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(8, source.connects)
    }

    @Test
    fun `a 401 on the stream expires the session and completes without reconnecting`() = runTest {
        val get = CountingGetEngine()
        useGameApiEngine(get.engine)
        val sessionManager = SessionManagerImpl()
        val source = FakeGameStateSource({ throw GameStateStreamRejected(401) })
        val repository = GameRepositoryImpl(sessionManager, source, useStream = true)

        sessionManager.events.test {
            repository.observeGameInfo("ABCD").test {
                assertEquals(
                    DataError.Network.UNAUTHORIZED,
                    assertIs<Result.Failure<GameInfo, DataError.Network>>(awaitItem()).error,
                )
                awaitComplete()
            }
            assertEquals(AuthEvent.SessionExpired, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(0, get.calls)
        assertEquals(1, source.connects)
    }
}

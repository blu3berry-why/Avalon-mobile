package hu.blu3berry.avalon.core.data.repository

import hu.blu3berry.avalon.core.data.generated.game.api.GameControllerApi
import hu.blu3berry.avalon.core.data.generated.game.models.AssassinGuess
import hu.blu3berry.avalon.core.data.generated.game.models.VoteRequest
import hu.blu3berry.avalon.core.data.generated.game.models.generated.*
import co.touchlab.kermit.Logger
import hu.blu3berry.avalon.core.data.generated.game.models.Info
import hu.blu3berry.avalon.core.data.network.toResult
import hu.blu3berry.avalon.core.data.stream.GameStateSource
import hu.blu3berry.avalon.core.data.stream.GameStateStreamRejected
import hu.blu3berry.avalon.core.domain.model.Character
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.repository.GameRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.result.asEmptyDataResult
import hu.blu3berry.avalon.core.domain.session.AuthEvent
import hu.blu3berry.avalon.core.domain.session.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * @param gameStateSource the game-state stream (board #39). Only used when [useStream] is on.
 * @param useStream the transport switch: see [USE_GAME_STATE_STREAM].
 * @param pollInterval how long to wait between game-state reads when polling. Injectable so
 *   tests don't have to sit through [DEFAULT_POLL_INTERVAL].
 */
class GameRepositoryImpl(
    private val sessionManager: SessionManager,
    private val gameStateSource: GameStateSource,
    private val useStream: Boolean = USE_GAME_STATE_STREAM,
    private val pollInterval: Duration = DEFAULT_POLL_INTERVAL,
) : GameRepository {

    /**
     * Live game state: the server's SSE stream when [useStream] is on, the 2 s poll otherwise
     * or once the stream has failed [MAX_STREAM_FAILURES] times in a row.
     *
     * Errors are emitted, not thrown: a single failed read (tunnel hiccup, backgrounded app)
     * must not tear down the collector, and `distinctUntilChanged` keeps a persistent failure
     * (or the stream's duplicate snapshots) from re-emitting.
     *
     * A 401 is the exception — it means the token is dead, so every further read is guaranteed
     * to fail and would re-raise `AuthEvent.SessionExpired` each time. The flow completes after
     * emitting it; the app is routing to login by then anyway.
     */
    override fun observeGameInfo(lobbyCode: String): Flow<Result<GameInfo, DataError.Network>> =
        (if (useStream) streamGameInfo(lobbyCode) else pollGameInfo(lobbyCode))
            .distinctUntilChanged()

    /**
     * Each `state` event is a full snapshot (the `GET /game/{lobbyCode}` body), mapped exactly
     * as the GET result is. The first connect needs no GET: its first event is the full state.
     * Every reconnect waits out the backoff, then re-reads the full state with the GET before
     * subscribing again, since the server has no event replay.
     *
     * Stream errors are not emitted — the re-fetch result is what observers see, as with a
     * dropped poll. A connection that delivered an event resets the failure count, so the
     * server's 30-minute close just reconnects.
     */
    private fun streamGameInfo(lobbyCode: String): Flow<Result<GameInfo, DataError.Network>> = flow {
        var consecutiveFailures = 0
        var isReconnect = false
        while (consecutiveFailures < MAX_STREAM_FAILURES) {
            if (isReconnect) {
                delay(STREAM_BACKOFF[(consecutiveFailures - 1).coerceIn(0, STREAM_BACKOFF.lastIndex)])
                val refetched = getGameInfo(lobbyCode)
                emit(refetched)
                if (refetched.isUnauthorized()) return@flow
            }
            isReconnect = true

            var delivered = false
            var unauthorized = false
            gameStateSource.states(lobbyCode)
                .map<Info, Result<GameInfo, DataError.Network>> { dto -> Result.Success(dto.toDomain()) }
                // `catch` sees only upstream (stream) failures, never the collector's own.
                .catch { e ->
                    if (e is CancellationException) throw e
                    unauthorized = e is GameStateStreamRejected && e.status == HTTP_UNAUTHORIZED
                    log.w(e) { "Game-state stream for $lobbyCode failed" }
                }
                .collect { result ->
                    delivered = true
                    emit(result)
                }

            if (unauthorized) {
                sessionManager.emit(AuthEvent.SessionExpired)
                emit(Result.Failure(DataError.Network.UNAUTHORIZED))
                return@flow
            }
            consecutiveFailures = if (delivered) 0 else consecutiveFailures + 1
        }
        log.w { "Game-state stream failed $MAX_STREAM_FAILURES times; polling $lobbyCode instead" }
        emitAll(pollGameInfo(lobbyCode))
    }

    /** The pre-stream transport, and the fallback when the stream cannot be used. */
    private fun pollGameInfo(lobbyCode: String): Flow<Result<GameInfo, DataError.Network>> = flow {
        while (true) {
            val result = getGameInfo(lobbyCode)
            emit(result)
            if (result.isUnauthorized()) return@flow
            delay(pollInterval)
        }
    }

    private fun Result<GameInfo, DataError.Network>.isUnauthorized() =
        this is Result.Failure && error == DataError.Network.UNAUTHORIZED

    override suspend fun getGameInfo(lobbyCode: String): Result<GameInfo, DataError.Network> =
        GameControllerApi.getGameInfo(lobbyCode = lobbyCode)
            .toResult(sessionManager) { dto -> dto.toDomain() }

    override suspend fun getCharacter(lobbyCode: String): Result<Character, DataError.Network> =
        GameControllerApi.getCharacter(lobbyCode = lobbyCode)
            .toResult(sessionManager) { dto -> dto.toDomain() }

    // Votes: servers with fix-assassin-endgame take the voter from the identity header and ignore
    // `username`; the deployed server predates it and still requires the field. Drop it once the
    // new backend is live.
    override suspend fun voteOnTeam(
        lobbyCode: String,
        username: String,
        approve: Boolean,
    ): EmptyResult<DataError.Network> =
        GameControllerApi.vote(
            lobbyCode = lobbyCode,
            body = VoteRequest(uservote = approve, username = username),
        )
            .toResult(sessionManager)
            .asEmptyDataResult()

    override suspend fun voteOnAdventure(
        lobbyCode: String,
        username: String,
        succeed: Boolean,
    ): EmptyResult<DataError.Network> =
        GameControllerApi.adventure(
            lobbyCode = lobbyCode,
            body = VoteRequest(uservote = succeed, username = username),
        )
            .toResult(sessionManager)
            .asEmptyDataResult()

    override suspend fun selectForAdventure(
        lobbyCode: String,
        players: List<String>,
    ): EmptyResult<DataError.Network> =
        GameControllerApi.selectForAdventure(lobbyCode = lobbyCode, body = players)
            .toResult(sessionManager)
            .asEmptyDataResult()

    override suspend fun guessMerlin(
        lobbyCode: String,
        username: String,
    ): EmptyResult<DataError.Network> =
        GameControllerApi.assassin(lobbyCode = lobbyCode, body = AssassinGuess(guess = username))
            .toResult(sessionManager)
            .asEmptyDataResult()

    companion object {
        /**
         * The game-state transport switch. `true`: SSE stream with reconnect and an automatic
         * fall back to polling. `false`: poll only, exactly as before the stream existed — the
         * rollback if the stream misbehaves in the field.
         */
        const val USE_GAME_STATE_STREAM: Boolean = true

        /** Matches the frozen 2022 app's cadence; the server has no rate limit either way. */
        val DEFAULT_POLL_INTERVAL: Duration = 2.seconds

        /** Consecutive event-less stream failures before falling back to polling. */
        const val MAX_STREAM_FAILURES: Int = 4

        /** Wait before each reconnect, indexed by consecutive failures, capped at the last. */
        val STREAM_BACKOFF: List<Duration> = listOf(1.seconds, 2.seconds, 5.seconds)

        private const val HTTP_UNAUTHORIZED = 401
        private val log = Logger.withTag("GameRepository")
    }
}

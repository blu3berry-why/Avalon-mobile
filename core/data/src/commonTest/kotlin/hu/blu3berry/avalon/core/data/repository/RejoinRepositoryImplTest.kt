package hu.blu3berry.avalon.core.data.repository

import hu.blu3berry.avalon.core.data.storage.ActiveLobby
import hu.blu3berry.avalon.core.data.storage.InMemoryActiveLobbyStorage
import hu.blu3berry.avalon.core.data.storage.InMemoryTokenStorage
import hu.blu3berry.avalon.core.domain.model.Character
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.model.RejoinTarget
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.core.domain.repository.GameRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult
import hu.blu3berry.avalon.core.domain.result.Result
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Only the one-shot game-info read matters for rejoin; every other call is unexpected. */
private class GameInfoOnlyRepository : GameRepository {
    var gameInfoResult: Result<GameInfo, DataError.Network> = Result.Failure(DataError.Network.UNKNOWN)
    val requestedCodes = mutableListOf<String>()

    override suspend fun getGameInfo(lobbyCode: String): Result<GameInfo, DataError.Network> {
        requestedCodes += lobbyCode
        return gameInfoResult
    }

    override fun observeGameInfo(lobbyCode: String): Flow<Result<GameInfo, DataError.Network>> = emptyFlow()
    override suspend fun getCharacter(lobbyCode: String): Result<Character, DataError.Network> = error("unused")
    override suspend fun voteOnTeam(lobbyCode: String, username: String, approve: Boolean): EmptyResult<DataError.Network> = error("unused")
    override suspend fun voteOnAdventure(lobbyCode: String, username: String, succeed: Boolean): EmptyResult<DataError.Network> = error("unused")
    override suspend fun selectForAdventure(lobbyCode: String, players: List<String>): EmptyResult<DataError.Network> = error("unused")
    override suspend fun guessMerlin(lobbyCode: String, username: String): EmptyResult<DataError.Network> = error("unused")
}

private fun info(
    started: Boolean,
    winner: Winner = Winner.NOT_DECIDED,
    players: List<String> = listOf("arthur", "merlin"),
) = GameInfo(
    started = started,
    winner = winner,
    scores = emptyList(),
    currentRound = 0,
    isAdventure = false,
    currentAdventure = 0,
    king = null,
    failCounter = 0,
    selectedForAdventure = emptyList(),
    players = players,
    assassinHasGuessed = false,
    playerSelectNum = 0,
)

class RejoinRepositoryImplTest {

    private val storage = InMemoryActiveLobbyStorage()
    private val tokenStorage = InMemoryTokenStorage()
    private val games = GameInfoOnlyRepository()
    private val repository = RejoinRepositoryImpl(storage, tokenStorage, games)

    @BeforeTest
    fun loggedInAsArthur() = runTest {
        tokenStorage.saveToken("jwt-123")
        tokenStorage.saveUsername("arthur")
    }

    private suspend fun stored(code: String = "ABCD", username: String = "arthur") =
        storage.save(ActiveLobby(lobbyCode = code, username = username))

    @Test
    fun `remember binds the code to the logged-in username`() = runTest {
        repository.remember("ABCD")

        assertEquals(ActiveLobby("ABCD", "arthur"), storage.get())
    }

    @Test
    fun `remember while logged out stores nothing`() = runTest {
        tokenStorage.clear()

        repository.remember("ABCD")

        assertNull(storage.get())
    }

    @Test
    fun `forget clears the stored code`() = runTest {
        stored()

        repository.forget()

        assertNull(storage.get())
    }

    @Test
    fun `nothing stored is a normal start without asking the server`() = runTest {
        assertNull(repository.findRejoinTarget())
        assertEquals(emptyList(), games.requestedCodes)
    }

    @Test
    fun `stored and game running rejoins the game`() = runTest {
        stored()
        games.gameInfoResult = Result.Success(info(started = true))

        assertEquals(RejoinTarget.Game("ABCD"), repository.findRejoinTarget())
        assertEquals(listOf("ABCD"), games.requestedCodes)
        assertEquals(ActiveLobby("ABCD", "arthur"), storage.get())
    }

    @Test
    fun `stored and lobby not started rejoins the lobby`() = runTest {
        stored()
        games.gameInfoResult = Result.Success(info(started = false))

        assertEquals(RejoinTarget.Lobby("ABCD"), repository.findRejoinTarget())
        assertEquals(ActiveLobby("ABCD", "arthur"), storage.get())
    }

    @Test
    fun `stored and game finished is cleared`() = runTest {
        stored()
        games.gameInfoResult = Result.Success(info(started = true, winner = Winner.EVIL))

        assertNull(repository.findRejoinTarget())
        assertNull(storage.get())
    }

    @Test
    fun `stored and lobby gone is cleared`() = runTest {
        stored()
        games.gameInfoResult = Result.Failure(DataError.Network.NOT_FOUND)

        assertNull(repository.findRejoinTarget())
        assertNull(storage.get())
    }

    @Test
    fun `stored but player no longer listed is cleared`() = runTest {
        stored()
        games.gameInfoResult = Result.Success(info(started = true, players = listOf("merlin", "morgana")))

        assertNull(repository.findRejoinTarget())
        assertNull(storage.get())
    }

    @Test
    fun `code stored by another account is cleared without asking the server`() = runTest {
        stored(username = "merlin")

        assertNull(repository.findRejoinTarget())
        assertNull(storage.get())
        assertEquals(emptyList(), games.requestedCodes)
    }

    @Test
    fun `no internet keeps the code for the next start`() = runTest {
        stored()
        games.gameInfoResult = Result.Failure(DataError.Network.NO_INTERNET)

        assertNull(repository.findRejoinTarget())
        assertEquals(ActiveLobby("ABCD", "arthur"), storage.get())
    }

    @Test
    fun `server error keeps the code for the next start`() = runTest {
        stored()
        games.gameInfoResult = Result.Failure(DataError.Network.SERVER_ERROR)

        assertNull(repository.findRejoinTarget())
        assertEquals(ActiveLobby("ABCD", "arthur"), storage.get())
    }
}

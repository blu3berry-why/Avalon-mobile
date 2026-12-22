package hu.blu3berry.avalon.game

import hu.blu3berry.avalon.core.domain.model.Character
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.core.domain.model.Score
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.lobby.FakeGameRepository
import hu.blu3berry.avalon.lobby.FakeLobbyRepository
import hu.blu3berry.avalon.lobby.gameInfo
import app.cash.turbine.test
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private class FakeAuthRepository(private val username: String?) : AuthRepository {
    override suspend fun guestLogin(nickname: String): EmptyResult<DataError.Network> = Result.Success(Unit)
    override suspend fun isGuest(): Boolean = false
    override suspend fun login(username: String, password: String): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun register(username: String, password: String, email: String?): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun logout() = Unit
    override suspend fun isLoggedIn(): Boolean = username != null
    override suspend fun currentUsername(): String? = username
}

class GameViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val gameRepository = FakeGameRepository()
    private val lobbyRepository = FakeLobbyRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(username: String? = "arthur") =
        GameViewModel(gameRepository, lobbyRepository, FakeAuthRepository(username), "ABCD")

    /** Emits and drains the scheduler so the collector has fully processed the value. */
    private suspend fun emit(info: hu.blu3berry.avalon.core.domain.model.GameInfo) {
        gameRepository.infoFlow.emit(Result.Success(info))
        dispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `derives phases from game info`() = runTest(dispatcher) {
        val vm = vm()
        assertEquals(GamePhase.LOADING, vm.state.value.phase)
        dispatcher.scheduler.advanceUntilIdle()

        emit(gameInfo(king = "arthur", players = listOf("arthur", "morgana"), playerSelectNum = 2))
        assertEquals(GamePhase.TEAM_SELECTION, vm.state.value.phase)
        assertTrue(vm.state.value.isKing)

        emit(gameInfo(selectedForAdventure = listOf("arthur", "morgana")))
        assertEquals(GamePhase.TEAM_VOTE, vm.state.value.phase)

        emit(gameInfo(isAdventure = true, selectedForAdventure = listOf("arthur")))
        assertEquals(GamePhase.ADVENTURE_VOTE, vm.state.value.phase)
        assertTrue(vm.state.value.isOnAdventure)

        emit(gameInfo(scores = listOf(Score.GOOD, Score.GOOD, Score.GOOD)))
        assertEquals(GamePhase.ASSASSIN_GUESS, vm.state.value.phase)

        emit(gameInfo(winner = Winner.GOOD))
        assertEquals(GamePhase.OUTCOME, vm.state.value.phase)
    }

    @Test
    fun `fetches character until it lands, then stops`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo())
        assertEquals(null, vm.state.value.character)

        val merlin = Character(role = Role.MERLIN, sees = listOf("morgana"))
        gameRepository.characterResult = Result.Success(merlin)
        emit(gameInfo(currentRound = 1))
        assertEquals(merlin, vm.state.value.character)

        gameRepository.characterResult = Result.Failure(DataError.Network.SERVER_ERROR)
        emit(gameInfo(currentRound = 2))
        assertEquals(merlin, vm.state.value.character)
    }

    @Test
    fun `submit team requires the exact count and sends the selection`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(king = "arthur", players = listOf("arthur", "morgana", "percival"), playerSelectNum = 2))

        vm.onAction(GameAction.ToggleTeamMember("arthur"))
        vm.onAction(GameAction.SubmitTeam)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, gameRepository.selectForAdventureArgs)

        vm.onAction(GameAction.ToggleTeamMember("morgana"))
        vm.onAction(GameAction.SubmitTeam)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf("arthur", "morgana"), gameRepository.selectForAdventureArgs?.toSet())
    }

    @Test
    fun `team vote is cast once and resets on a new proposal`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(currentRound = 1, selectedForAdventure = listOf("arthur", "morgana")))

        vm.onAction(GameAction.VoteOnTeam(approve = true))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("arthur" to true, gameRepository.voteOnTeamArgs)
        assertTrue(vm.state.value.teamVoteCast)

        // Same proposal re-polled: the vote stays cast.
        emit(gameInfo(currentRound = 1, selectedForAdventure = listOf("arthur", "morgana")))
        assertTrue(vm.state.value.teamVoteCast)

        // Rejected team, new proposal: fresh vote.
        emit(gameInfo(currentRound = 1, selectedForAdventure = listOf("arthur", "percival")))
        assertFalse(vm.state.value.teamVoteCast)
    }

    @Test
    fun `adventure vote resets on the next adventure`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(isAdventure = true, currentAdventure = 1, selectedForAdventure = listOf("arthur")))

        vm.onAction(GameAction.VoteOnAdventure(succeed = true))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("arthur" to true, gameRepository.voteOnAdventureArgs)
        assertTrue(vm.state.value.adventureVoteCast)

        emit(gameInfo(isAdventure = true, currentAdventure = 2, selectedForAdventure = listOf("arthur")))
        assertFalse(vm.state.value.adventureVoteCast)
    }

    // --- Assassin phase -------------------------------------------------------------------

    private val goodThree = listOf(Score.GOOD, Score.GOOD, Score.GOOD)
    private val table = listOf("arthur", "merlin", "morgana", "percival")

    /** A VM for arthur, dealt [role] seeing [sees], sitting in the assassin phase. */
    private suspend fun assassinPhaseVm(role: Role = Role.ASSASSIN, sees: List<String> = listOf("morgana")): GameViewModel {
        gameRepository.characterResult = Result.Success(Character(role = role, sees = sees))
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = goodThree, players = table))
        return vm
    }

    @Test
    fun `assassin phase is entered on three good scores, but a decided winner wins`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = goodThree))
        assertEquals(GamePhase.ASSASSIN_GUESS, vm.state.value.phase)

        // No assassin in play: the server declares good straight away.
        emit(gameInfo(scores = goodThree, winner = Winner.GOOD))
        assertEquals(GamePhase.OUTCOME, vm.state.value.phase)
    }

    @Test
    fun `guess candidates exclude the assassin and the evil they see`() = runTest(dispatcher) {
        val vm = assassinPhaseVm()
        assertTrue(vm.state.value.isAssassin)
        assertEquals(listOf("merlin", "percival"), vm.state.value.guessCandidates)
    }

    @Test
    fun `picking a candidate sends nothing until confirmed`() = runTest(dispatcher) {
        val vm = assassinPhaseVm()

        vm.onAction(GameAction.SelectGuessTarget("percival"))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("percival", vm.state.value.guessTarget)
        assertEquals(0, gameRepository.guessCalls)

        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("percival", gameRepository.merlinGuess)
        assertTrue(vm.state.value.merlinGuessCast)
    }

    @Test
    fun `a change of mind before confirming sends the last pick`() = runTest(dispatcher) {
        val vm = assassinPhaseVm()
        vm.onAction(GameAction.SelectGuessTarget("percival"))
        vm.onAction(GameAction.SelectGuessTarget("merlin"))
        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("merlin", gameRepository.merlinGuess)
        assertEquals(1, gameRepository.guessCalls)
    }

    @Test
    fun `non-candidates cannot be picked and confirming without a pick sends nothing`() = runTest(dispatcher) {
        val vm = assassinPhaseVm()
        vm.onAction(GameAction.SelectGuessTarget("morgana")) // a visible evil teammate
        vm.onAction(GameAction.SelectGuessTarget("arthur")) // themself
        assertEquals(null, vm.state.value.guessTarget)

        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, gameRepository.guessCalls)
    }

    @Test
    fun `the guess is sent once`() = runTest(dispatcher) {
        val vm = assassinPhaseVm()
        vm.onAction(GameAction.SelectGuessTarget("percival"))
        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()

        vm.onAction(GameAction.SelectGuessTarget("merlin"))
        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, gameRepository.guessCalls)
        assertEquals("percival", gameRepository.merlinGuess)
    }

    @Test
    fun `a non-assassin cannot send a guess`() = runTest(dispatcher) {
        val vm = assassinPhaseVm(role = Role.MERLIN, sees = listOf("morgana"))
        assertFalse(vm.state.value.isAssassin)
        vm.onAction(GameAction.SelectGuessTarget("percival"))
        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, gameRepository.guessCalls)
    }

    @Test
    fun `a failed guess shows the error and keeps the pick for a retry`() = runTest(dispatcher) {
        val vm = assassinPhaseVm()
        gameRepository.guessResult = Result.Failure(DataError.Network.CONFLICT)
        vm.onAction(GameAction.SelectGuessTarget("percival"))
        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(DataError.Network.CONFLICT, vm.state.value.error)
        assertFalse(vm.state.value.merlinGuessCast)
        assertEquals("percival", vm.state.value.guessTarget)

        gameRepository.guessResult = Result.Success(Unit)
        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, gameRepository.guessCalls)
        assertTrue(vm.state.value.merlinGuessCast)
    }

    // --- End of game -------------------------------------------------------------------

    @Test
    fun `end reason says the assassin found Merlin`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = goodThree, winner = Winner.EVIL, assassinHasGuessed = true))
        assertEquals(GamePhase.OUTCOME, vm.state.value.phase)
        assertEquals(EndReason.ASSASSIN_FOUND_MERLIN, vm.state.value.endReason)
    }

    @Test
    fun `end reason says the assassin missed`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = goodThree, winner = Winner.GOOD, assassinHasGuessed = true))
        assertEquals(EndReason.ASSASSIN_MISSED, vm.state.value.endReason)
    }

    @Test
    fun `end reason says decided on quests when nobody guessed`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = listOf(Score.EVIL, Score.EVIL, Score.EVIL), winner = Winner.EVIL))
        assertEquals(EndReason.QUESTS, vm.state.value.endReason)

        emit(gameInfo(scores = goodThree))
        assertEquals(null, vm.state.value.endReason)
    }

    // --- Play again ----------------------------------------------------------------------

    private suspend fun finishedGameVm(): GameViewModel {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = goodThree, winner = Winner.GOOD, assassinHasGuessed = true))
        return vm
    }

    @Test
    fun `play again starts the same lobby once`() = runTest(dispatcher) {
        val vm = finishedGameVm()
        vm.onAction(GameAction.PlayAgain)
        assertTrue(vm.state.value.isSubmitting)
        vm.onAction(GameAction.PlayAgain) // in flight: ignored
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("ABCD"), lobbyRepository.startedCodes)
        assertFalse(vm.state.value.isSubmitting)
        assertEquals(null, vm.state.value.error)
    }

    @Test
    fun `play again does nothing while the game is still running`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = goodThree))
        vm.onAction(GameAction.PlayAgain)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(lobbyRepository.startedCodes.isEmpty())
    }

    @Test
    fun `losing the play again race is not an error`() = runTest(dispatcher) {
        val vm = finishedGameVm()
        lobbyRepository.startResult = Result.Failure(DataError.Network.CONFLICT)
        vm.onAction(GameAction.PlayAgain)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, vm.state.value.error)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `other play again failures are shown`() = runTest(dispatcher) {
        val vm = finishedGameVm()
        lobbyRepository.startResult = Result.Failure(DataError.Network.SERVICE_UNAVAILABLE)
        vm.onAction(GameAction.PlayAgain)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(DataError.Network.SERVICE_UNAVAILABLE, vm.state.value.error)
    }

    @Test
    fun `a new game after the end resets the table and fetches the new role`() = runTest(dispatcher) {
        val vm = assassinPhaseVm()
        vm.onAction(GameAction.ToggleRoleVisible)
        vm.onAction(GameAction.SelectGuessTarget("percival"))
        vm.onAction(GameAction.ConfirmGuess)
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(scores = goodThree, players = table, winner = Winner.GOOD, assassinHasGuessed = true))
        assertEquals(GamePhase.OUTCOME, vm.state.value.phase)

        val arnold = Character(role = Role.ARNOLD, sees = emptyList())
        gameRepository.characterResult = Result.Success(arnold)
        emit(gameInfo(currentRound = 1, king = "arthur", players = table, playerSelectNum = 2))

        val state = vm.state.value
        assertEquals(GamePhase.TEAM_SELECTION, state.phase)
        assertEquals(arnold, state.character)
        assertFalse(state.roleVisible)
        assertFalse(state.merlinGuessCast)
        assertEquals(null, state.guessTarget)
        assertFalse(state.teamVoteCast)
        assertFalse(state.adventureVoteCast)
    }

    @Test
    fun `retries the character on its own while the game is quiet`() = runTest(dispatcher) {
        // The stream only emits on change: a failed first fetch must not wait for the next move.
        gameRepository.characterResult = Result.Failure(DataError.Network.SERVER_ERROR)
        val vm = vm()
        dispatcher.scheduler.runCurrent()
        gameRepository.infoFlow.emit(Result.Success(gameInfo()))
        dispatcher.scheduler.runCurrent()
        assertEquals(null, vm.state.value.character)
        assertEquals(1, gameRepository.characterCalls)

        val merlin = Character(role = Role.MERLIN, sees = listOf("morgana"))
        gameRepository.characterResult = Result.Success(merlin)
        dispatcher.scheduler.advanceTimeBy(1_500)
        assertEquals(merlin, vm.state.value.character)
        assertEquals(2, gameRepository.characterCalls)

        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, gameRepository.characterCalls, "no more fetches once the role is known")
    }

    @Test
    fun `gives up retrying after a while and resumes on the next update`() = runTest(dispatcher) {
        gameRepository.characterResult = Result.Failure(DataError.Network.SERVER_ERROR)
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo())
        val callsAfterBackoff = gameRepository.characterCalls
        assertTrue(callsAfterBackoff in 2..13, "bounded retries, got $callsAfterBackoff")

        val merlin = Character(role = Role.MERLIN, sees = listOf("morgana"))
        gameRepository.characterResult = Result.Success(merlin)
        emit(gameInfo(currentRound = 1))
        assertEquals(merlin, vm.state.value.character)
    }

    @Test
    fun `a device that missed the end still notices the new game`() = runTest(dispatcher) {
        val merlin = Character(role = Role.MERLIN, sees = listOf("morgana"))
        gameRepository.characterResult = Result.Success(merlin)
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(currentRound = 3, scores = listOf(Score.GOOD, Score.EVIL)))
        assertEquals(merlin, vm.state.value.character)

        val servant = Character(role = Role.SERVANT_OF_ARTHUR, sees = emptyList())
        gameRepository.characterResult = Result.Success(servant)
        emit(gameInfo(currentRound = 1, scores = List(5) { Score.UNDECIDED }))
        assertEquals(servant, vm.state.value.character)
    }

    @Test
    fun `an ordinary next poll is not a new game`() = runTest(dispatcher) {
        val merlin = Character(role = Role.MERLIN, sees = listOf("morgana"))
        gameRepository.characterResult = Result.Success(merlin)
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        emit(gameInfo(currentRound = 2, scores = listOf(Score.GOOD)))
        vm.onAction(GameAction.ToggleRoleVisible)

        gameRepository.characterResult = Result.Failure(DataError.Network.SERVER_ERROR)
        emit(gameInfo(currentRound = 3, scores = listOf(Score.GOOD, Score.EVIL)))
        assertEquals(merlin, vm.state.value.character)
        assertTrue(vm.state.value.roleVisible)
    }

    @Test
    fun `poll failure surfaces, next success clears it`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        gameRepository.infoFlow.emit(Result.Failure(DataError.Network.SERVICE_UNAVAILABLE))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(DataError.Network.SERVICE_UNAVAILABLE, vm.state.value.error)

        emit(gameInfo())
        assertEquals(null, vm.state.value.error)
    }

    @Test
    fun `game error can be dismissed`() = runTest(dispatcher) {
        val vm = vm()
        dispatcher.scheduler.advanceUntilIdle()
        gameRepository.infoFlow.emit(Result.Failure(DataError.Network.SERVICE_UNAVAILABLE))
        dispatcher.scheduler.advanceUntilIdle()
        vm.onAction(GameAction.DismissError)
        assertEquals(null, vm.state.value.error)
    }

    @Test
    fun `leaving needs a confirmation and is client only`() = runTest(dispatcher) {
        val vm = vm()
        vm.events.test {
            vm.onAction(GameAction.RequestLeave)
            assertTrue(vm.state.value.confirmingLeave)
            expectNoEvents()

            vm.onAction(GameAction.CancelLeave)
            assertFalse(vm.state.value.confirmingLeave)
            expectNoEvents()

            vm.onAction(GameAction.RequestLeave)
            vm.onAction(GameAction.ConfirmLeave)
            assertEquals(GameEvent.Left, awaitItem())
            assertFalse(vm.state.value.confirmingLeave)
        }
        // The server's leave endpoint would drop the player from a running game; not called.
        assertEquals(0, lobbyRepository.leaveCalls)
    }

    @Test
    fun `confirming without asking first does nothing`() = runTest(dispatcher) {
        val vm = vm()
        vm.events.test {
            vm.onAction(GameAction.ConfirmLeave)
            expectNoEvents()
        }
    }
}

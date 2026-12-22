package hu.blu3berry.avalon.game

import androidx.lifecycle.viewModelScope
import hu.blu3berry.avalon.core.domain.model.Character
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.core.domain.model.Score
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.repository.GameRepository
import hu.blu3berry.avalon.core.domain.repository.LobbyRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.result.onFailure
import hu.blu3berry.avalon.core.domain.result.onSuccess
import hu.blu3berry.avalon.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the screen shows right now, derived from the polled [GameInfo]. */
enum class GamePhase {
    /** No game info received yet. */
    LOADING,
    /** The king is picking the adventure team. */
    TEAM_SELECTION,
    /** A proposed team is up for approval. */
    TEAM_VOTE,
    /** The selected players play success/fail cards. */
    ADVENTURE_VOTE,
    /** Good won three adventures — the assassin names their Merlin guess. */
    ASSASSIN_GUESS,
    /** The game is over. */
    OUTCOME,
}

/** How a finished game was decided; derived from the winner and whether the assassin guessed. */
enum class EndReason {
    /** Evil won because the assassin named Merlin. */
    ASSASSIN_FOUND_MERLIN,
    /** Good won because the assassin named someone else. */
    ASSASSIN_MISSED,
    /** No guess was made: three failed quests, five rejected teams, or good with no assassin. */
    QUESTS,
}

data class GameState(
    val lobbyCode: String,
    val username: String? = null,
    val info: GameInfo? = null,
    val character: Character? = null,
    val roleVisible: Boolean = false,
    /** Cleared whenever the proposed team changes, so each proposal gets one vote. */
    val teamVoteCast: Boolean = false,
    /** Cleared whenever the adventure number changes. */
    val adventureVoteCast: Boolean = false,
    val merlinGuessCast: Boolean = false,
    /** The assassin's current pick; nothing is sent until [GameAction.ConfirmGuess]. */
    val guessTarget: String? = null,
    val selectedTeam: Set<String> = emptySet(),
    val isSubmitting: Boolean = false,
    /** The leave confirmation dialog is showing. */
    val confirmingLeave: Boolean = false,
    val error: DataError.Network? = null,
) {
    val isKing: Boolean get() = username != null && info?.king == username
    val isOnAdventure: Boolean get() = username != null && info?.selectedForAdventure?.contains(username) == true
    val isAssassin: Boolean get() = character?.role == Role.ASSASSIN

    /**
     * Who the assassin may name: everyone but themself and the evil players they can see.
     * Oberon is hidden from evil, so he stays in the list — as at the real table.
     */
    val guessCandidates: List<String>
        get() {
            val players = info?.players ?: return emptyList()
            val seen = character?.sees.orEmpty().toSet()
            return players.filter { it != username && it !in seen }
        }

    val endReason: EndReason?
        get() {
            val info = info ?: return null
            return when {
                info.winner == Winner.NOT_DECIDED -> null
                !info.assassinHasGuessed -> EndReason.QUESTS
                info.winner == Winner.EVIL -> EndReason.ASSASSIN_FOUND_MERLIN
                else -> EndReason.ASSASSIN_MISSED
            }
        }

    val phase: GamePhase
        get() {
            val info = info ?: return GamePhase.LOADING
            return when {
                info.winner != Winner.NOT_DECIDED -> GamePhase.OUTCOME
                info.scores.count { it == Score.GOOD } >= 3 && !info.assassinHasGuessed ->
                    GamePhase.ASSASSIN_GUESS
                info.isAdventure -> GamePhase.ADVENTURE_VOTE
                info.selectedForAdventure.isEmpty() -> GamePhase.TEAM_SELECTION
                else -> GamePhase.TEAM_VOTE
            }
        }
}

sealed interface GameAction {
    data object ToggleRoleVisible : GameAction
    data class ToggleTeamMember(val player: String) : GameAction
    data object SubmitTeam : GameAction
    data class VoteOnTeam(val approve: Boolean) : GameAction
    data class VoteOnAdventure(val succeed: Boolean) : GameAction
    /** Assassin picks (or re-picks) the player they believe is Merlin. Sends nothing. */
    data class SelectGuessTarget(val player: String) : GameAction
    /** Assassin sends the picked guess. */
    data object ConfirmGuess : GameAction
    /** Any player, once the game has a winner: start the next game in the same lobby. */
    data object PlayAgain : GameAction
    /** Ask to leave the game; shows the confirmation dialog. */
    data object RequestLeave : GameAction
    data object CancelLeave : GameAction
    /** Leave after confirming. Client only: see [GameViewModel]. */
    data object ConfirmLeave : GameAction
    data object DismissError : GameAction
}

sealed interface GameEvent {
    /** The player confirmed leaving; the screen navigates away. */
    data object Left : GameEvent
}

/**
 * True when [next] is a new game in the same lobby rather than the next poll of this one: the
 * winner was cleared, or quests were un-decided (the server never does that within a game, so
 * this catches a device that missed the end-of-game poll).
 */
internal fun GameInfo.isReplacedBy(next: GameInfo): Boolean {
    if (next.winner != Winner.NOT_DECIDED) return false
    val decided = { info: GameInfo -> info.scores.count { it != Score.UNDECIDED } }
    return winner != Winner.NOT_DECIDED || decided(next) < decided(this)
}

/**
 * Leaving is client-only on purpose: the server's `/lobby/{code}/leave` removes the player from
 * the lobby's player list, which would corrupt a running game. The player just stops polling.
 */
class GameViewModel(
    private val gameRepository: GameRepository,
    private val lobbyRepository: LobbyRepository,
    authRepository: AuthRepository,
    lobbyCode: String,
) : MviViewModel<GameState, GameAction, GameEvent>(GameState(lobbyCode)) {

    private val lobbyCode: String get() = state.value.lobbyCode

    init {
        viewModelScope.launch {
            val name = authRepository.currentUsername()
            updateState { copy(username = name) }
        }
        viewModelScope.launch {
            gameRepository.observeGameInfo(lobbyCode).collect { result ->
                when (result) {
                    is Result.Success -> onInfo(result.data)
                    is Result.Failure ->
                        // UNAUTHORIZED terminates the flow and the app is already routing to
                        // login; anything else is a dropped poll — show it, keep collecting.
                        if (result.error != DataError.Network.UNAUTHORIZED) {
                            updateState { copy(error = result.error) }
                        }
                }
            }
        }
    }

    private fun onInfo(info: GameInfo) {
        val previous = state.value.info
        val newGame = previous != null && previous.isReplacedBy(info)
        updateState {
            // Play again: forget everything about the last game, including the role, so the
            // "fetch while null" rule below picks up the newly dealt one.
            val base = if (newGame) {
                copy(
                    character = null,
                    roleVisible = false,
                    teamVoteCast = false,
                    adventureVoteCast = false,
                    merlinGuessCast = false,
                    guessTarget = null,
                    selectedTeam = emptySet(),
                )
            } else {
                this
            }
            base.copy(
                info = info,
                error = null,
                // A new proposal or round gets a fresh team vote…
                teamVoteCast = base.teamVoteCast && previous != null &&
                    previous.selectedForAdventure == info.selectedForAdventure &&
                    previous.currentRound == info.currentRound,
                // …and a new adventure gets fresh success/fail cards.
                adventureVoteCast = base.adventureVoteCast &&
                    previous?.currentAdventure == info.currentAdventure,
                selectedTeam = if (previous?.currentRound == info.currentRound) base.selectedTeam else emptySet(),
            )
        }
        ensureCharacter()
    }

    private var characterJob: Job? = null

    /**
     * The character is fixed at start; fetch it until it lands (early requests can race the
     * server's role assignment), then never again. Retries run on their own backoff, not only on
     * game updates: the stream emits only when something changes, so a quiet table would
     * otherwise leave the player without a role. After [CHARACTER_RETRY_DELAYS_MS] runs out the
     * next game update starts a new round of attempts.
     */
    private fun ensureCharacter() {
        if (state.value.character != null || characterJob?.isActive == true) return
        characterJob = viewModelScope.launch {
            for (wait in listOf(0L) + CHARACTER_RETRY_DELAYS_MS) {
                delay(wait)
                if (state.value.character != null) return@launch
                val fetched = gameRepository.getCharacter(lobbyCode)
                if (fetched is Result.Success) {
                    updateState { copy(character = fetched.data) }
                    return@launch
                }
            }
        }
    }

    override fun onAction(action: GameAction) {
        when (action) {
            GameAction.ToggleRoleVisible -> updateState { copy(roleVisible = !roleVisible) }
            is GameAction.ToggleTeamMember -> updateState {
                copy(
                    selectedTeam = if (action.player in selectedTeam) {
                        selectedTeam - action.player
                    } else {
                        selectedTeam + action.player
                    },
                )
            }
            GameAction.SubmitTeam -> submitTeam()
            is GameAction.VoteOnTeam -> voteOnTeam(action.approve)
            is GameAction.VoteOnAdventure -> voteOnAdventure(action.succeed)
            is GameAction.SelectGuessTarget -> updateState {
                if (action.player in guessCandidates) copy(guessTarget = action.player) else this
            }
            GameAction.ConfirmGuess -> confirmGuess()
            GameAction.PlayAgain -> playAgain()
            GameAction.RequestLeave -> updateState { copy(confirmingLeave = true) }
            GameAction.CancelLeave -> updateState { copy(confirmingLeave = false) }
            GameAction.ConfirmLeave -> if (state.value.confirmingLeave) {
                updateState { copy(confirmingLeave = false) }
                sendEvent(GameEvent.Left)
            }
            GameAction.DismissError -> updateState { copy(error = null) }
        }
    }

    private fun submitTeam() {
        val current = state.value
        val required = current.info?.playerSelectNum ?: return
        if (current.selectedTeam.size != required || current.isSubmitting) return
        submit {
            gameRepository.selectForAdventure(lobbyCode, current.selectedTeam.toList())
        }
    }

    private fun voteOnTeam(approve: Boolean) {
        val username = state.value.username ?: return
        if (state.value.teamVoteCast || state.value.isSubmitting) return
        submit(onSuccess = { copy(teamVoteCast = true) }) {
            gameRepository.voteOnTeam(lobbyCode, username, approve)
        }
    }

    private fun voteOnAdventure(succeed: Boolean) {
        val username = state.value.username ?: return
        if (state.value.adventureVoteCast || state.value.isSubmitting) return
        submit(onSuccess = { copy(adventureVoteCast = true) }) {
            gameRepository.voteOnAdventure(lobbyCode, username, succeed)
        }
    }

    private fun confirmGuess() {
        val current = state.value
        val player = current.guessTarget ?: return
        if (!current.isAssassin || current.merlinGuessCast || current.isSubmitting) return
        submit(onSuccess = { copy(merlinGuessCast = true) }) {
            gameRepository.guessMerlin(lobbyCode, player)
        }
    }

    private fun playAgain() {
        val current = state.value
        if (current.phase != GamePhase.OUTCOME || current.isSubmitting) return
        updateState { copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            lobbyRepository.start(lobbyCode)
                .onSuccess { updateState { copy(isSubmitting = false) } }
                .onFailure { error ->
                    // 409: another player already started the next game — the next poll brings
                    // it in, so losing that race is not an error.
                    val shown = error.takeUnless { it == DataError.Network.CONFLICT }
                    updateState { copy(isSubmitting = false, error = shown) }
                }
        }
    }

    private fun submit(
        onSuccess: GameState.() -> GameState = { this },
        call: suspend () -> Result<Unit, DataError.Network>,
    ) {
        updateState { copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            call()
                .onSuccess { updateState { copy(isSubmitting = false).onSuccess() } }
                .onFailure { error -> updateState { copy(isSubmitting = false, error = error) } }
        }
    }
}

/** Waits between character fetch attempts: about 1.5 minutes in all, then the next update retries. */
private val CHARACTER_RETRY_DELAYS_MS = listOf(1_000L, 2_000L, 4_000L, 8_000L) + List(8) { 10_000L }

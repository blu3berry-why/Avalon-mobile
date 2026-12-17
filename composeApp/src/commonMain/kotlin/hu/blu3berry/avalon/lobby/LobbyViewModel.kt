package hu.blu3berry.avalon.lobby

import androidx.lifecycle.viewModelScope
import hu.blu3berry.avalon.core.domain.model.LobbySettings
import hu.blu3berry.avalon.core.domain.repository.GameRepository
import hu.blu3berry.avalon.core.domain.repository.LobbyRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.result.onFailure
import hu.blu3berry.avalon.core.domain.result.onSuccess
import hu.blu3berry.avalon.mvi.MviViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class LobbyState(
    val lobbyCode: String,
    val players: List<String> = emptyList(),
    /** null until the first successful settings fetch. */
    val settings: LobbySettings? = null,
    /** False until the first player list arrives; the screen shows a loading state until then. */
    val playersLoaded: Boolean = false,
    /** The first settings fetch failed; Retry re-runs it. */
    val settingsLoadFailed: Boolean = false,
    val isSavingSettings: Boolean = false,
    val isStarting: Boolean = false,
    val error: DataError.Network? = null,
) {
    val canRetry: Boolean = settingsLoadFailed

    /** Why Start is disabled, or null when it is enabled (or the player list is still loading). */
    val startBlockedReason: String?
        get() = when {
            !playersLoaded -> null
            players.size < MIN_PLAYERS -> "Need at least $MIN_PLAYERS players"
            players.size > MAX_PLAYERS -> "At most $MAX_PLAYERS players can play"
            else -> null
        }

    val canStart: Boolean get() = playersLoaded && startBlockedReason == null

    companion object {
        // Mirrors the server's start check (StartLobby.kt in avalon-spring): 5..10 players.
        const val MIN_PLAYERS = 5
        const val MAX_PLAYERS = 10
    }
}

sealed interface LobbyAction {
    data class SettingsChanged(val settings: LobbySettings) : LobbyAction
    data object SaveSettings : LobbyAction
    data object Start : LobbyAction
    data object Leave : LobbyAction
    data object DismissError : LobbyAction
    data object Retry : LobbyAction
}

sealed interface LobbyEvent {
    data object Left : LobbyEvent
    data object GameStarted : LobbyEvent
}

/**
 * @param pollInterval lobby refresh cadence — injectable so tests use virtual time.
 */
class LobbyViewModel(
    private val lobbyRepository: LobbyRepository,
    private val gameRepository: GameRepository,
    lobbyCode: String,
    private val pollInterval: Duration = 2.seconds,
) : MviViewModel<LobbyState, LobbyAction, LobbyEvent>(LobbyState(lobbyCode)) {

    private val lobbyCode: String get() = state.value.lobbyCode

    init {
        loadSettings()
        viewModelScope.launch { pollLoop() }
    }

    private fun loadSettings() {
        updateState { copy(settingsLoadFailed = false) }
        viewModelScope.launch {
            lobbyRepository.getSettings(lobbyCode)
                .onSuccess { settings -> updateState { copy(settings = settings) } }
                .onFailure { error ->
                    // A 401 is routed back to login by the session manager; nothing to retry.
                    if (error != DataError.Network.UNAUTHORIZED) {
                        updateState { copy(error = error, settingsLoadFailed = true) }
                    }
                }
        }
    }

    /**
     * One loop drives the whole screen: refresh the player list, and probe the game state so
     * everyone (not only the player who pressed Start) moves on when the game begins. The
     * probe's failures are ignored — the server may not have game info before start.
     * A 401 kills the loop; the app is routing back to login by then anyway.
     */
    private suspend fun pollLoop() {
        while (true) {
            val names = lobbyRepository.getPlayerNames(lobbyCode)
            when (names) {
                is Result.Success -> updateState { copy(players = names.data, playersLoaded = true) }
                is Result.Failure -> {
                    if (names.error == DataError.Network.UNAUTHORIZED) return
                    updateState { copy(error = names.error) }
                }
            }

            val info = gameRepository.getGameInfo(lobbyCode)
            if (info is Result.Success && info.data.started) {
                sendEvent(LobbyEvent.GameStarted)
                return
            }

            delay(pollInterval)
        }
    }

    override fun onAction(action: LobbyAction) {
        when (action) {
            is LobbyAction.SettingsChanged -> updateState { copy(settings = action.settings) }
            LobbyAction.SaveSettings -> saveSettings()
            LobbyAction.Start -> start()
            LobbyAction.Leave -> leave()
            LobbyAction.DismissError -> updateState { copy(error = null) }
            LobbyAction.Retry -> if (state.value.canRetry) loadSettings()
        }
    }

    private fun saveSettings() {
        val settings = state.value.settings ?: return
        updateState { copy(isSavingSettings = true, error = null) }
        viewModelScope.launch {
            lobbyRepository.updateSettings(lobbyCode, settings)
                .onSuccess { updateState { copy(isSavingSettings = false) } }
                .onFailure { error ->
                    updateState { copy(isSavingSettings = false, error = error) }
                }
        }
    }

    private fun start() {
        if (state.value.isStarting || !state.value.canStart) return
        updateState { copy(isStarting = true, error = null) }
        viewModelScope.launch {
            lobbyRepository.start(lobbyCode)
                .onSuccess {
                    updateState { copy(isStarting = false) }
                    sendEvent(LobbyEvent.GameStarted)
                }
                .onFailure { error -> updateState { copy(isStarting = false, error = error) } }
        }
    }

    private fun leave() {
        viewModelScope.launch {
            // Navigate away regardless: a failed leave (dead lobby, lost connection) must not
            // trap the player on the screen.
            lobbyRepository.leave(lobbyCode)
            sendEvent(LobbyEvent.Left)
        }
    }
}

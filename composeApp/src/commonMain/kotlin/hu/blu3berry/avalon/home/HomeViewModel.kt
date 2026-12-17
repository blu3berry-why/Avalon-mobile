package hu.blu3berry.avalon.home

import androidx.lifecycle.viewModelScope
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.repository.LobbyRepository
import hu.blu3berry.avalon.core.domain.repository.RejoinRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.onFailure
import hu.blu3berry.avalon.core.domain.result.onSuccess
import hu.blu3berry.avalon.mvi.MviViewModel
import kotlinx.coroutines.launch

data class HomeState(
    val joinCode: String = "",
    val isLoading: Boolean = false,
    val error: DataError.Network? = null,
    /** The request that last failed; Retry re-runs it. Cleared by the next attempt. */
    val failedRequest: HomeRequest? = null,
    /**
     * Profile fetches `/user/{username}`, which a guest does not have. Hidden until the session
     * is known to be an account, so it never flashes up for a guest.
     */
    val showProfile: Boolean = false,
) {
    val canJoin: Boolean = joinCode.isNotBlank() && !isLoading
    val canCreate: Boolean = !isLoading
    val canRetry: Boolean = failedRequest != null && !isLoading
}

sealed interface HomeRequest {
    data object Create : HomeRequest
    data class Join(val code: String) : HomeRequest
}

sealed interface HomeAction {
    data class JoinCodeChanged(val value: String) : HomeAction
    data object CreateLobby : HomeAction
    data object JoinLobby : HomeAction
    data object DismissError : HomeAction
    data object Retry : HomeAction
}

sealed interface HomeEvent {
    data class EnterLobby(val lobbyCode: String) : HomeEvent
}

/**
 * Home is the only way into a lobby, so it is where the lobby code is remembered for rejoin after
 * the app is reopened (board decision #34).
 */
class HomeViewModel(
    private val lobbyRepository: LobbyRepository,
    private val rejoinRepository: RejoinRepository,
    private val authRepository: AuthRepository,
) : MviViewModel<HomeState, HomeAction, HomeEvent>(HomeState()) {

    init {
        viewModelScope.launch {
            val guest = authRepository.isGuest()
            updateState { copy(showProfile = !guest) }
        }
    }

    override fun onAction(action: HomeAction) {
        when (action) {
            is HomeAction.JoinCodeChanged ->
                updateState { copy(joinCode = action.value, error = null, failedRequest = null) }
            HomeAction.CreateLobby -> create()
            HomeAction.JoinLobby -> join(state.value.joinCode.trim())
            HomeAction.DismissError -> updateState { copy(error = null) }
            HomeAction.Retry -> retry()
        }
    }

    private fun retry() {
        if (!state.value.canRetry) return
        when (val request = state.value.failedRequest) {
            HomeRequest.Create -> create()
            is HomeRequest.Join -> join(request.code)
            null -> Unit
        }
    }

    private fun create() {
        if (!state.value.canCreate) return
        updateState { copy(isLoading = true, error = null, failedRequest = null) }
        viewModelScope.launch {
            lobbyRepository.create()
                .onSuccess { code ->
                    // The server's create does not add the creator as a player, so join explicitly.
                    // A failure here keeps the created code: Retry re-joins it instead of creating again.
                    joinAndEnter(code)
                }
                .onFailure { error ->
                    updateState { copy(isLoading = false, error = error, failedRequest = HomeRequest.Create) }
                }
        }
    }

    private fun join(code: String) {
        if (code.isBlank() || state.value.isLoading) return
        updateState { copy(isLoading = true, error = null, failedRequest = null) }
        viewModelScope.launch { joinAndEnter(code) }
    }

    private suspend fun joinAndEnter(code: String) {
        lobbyRepository.join(code)
            .onSuccess {
                rejoinRepository.remember(code)
                updateState { copy(isLoading = false) }
                sendEvent(HomeEvent.EnterLobby(code))
            }
            .onFailure { error ->
                updateState { copy(isLoading = false, error = error, failedRequest = HomeRequest.Join(code)) }
            }
    }
}

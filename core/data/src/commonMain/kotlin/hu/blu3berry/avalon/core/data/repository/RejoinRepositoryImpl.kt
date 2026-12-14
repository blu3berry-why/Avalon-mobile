package hu.blu3berry.avalon.core.data.repository

import hu.blu3berry.avalon.core.data.storage.ActiveLobby
import hu.blu3berry.avalon.core.data.storage.ActiveLobbyStorage
import hu.blu3berry.avalon.core.data.storage.TokenStorage
import hu.blu3berry.avalon.core.domain.model.RejoinTarget
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.core.domain.repository.GameRepository
import hu.blu3berry.avalon.core.domain.repository.RejoinRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result

/**
 * One `GET /game/{code}` decides rejoin: the server returns the lobby's `Info` both before and
 * after start, and its player list is the lobby roster.
 *
 * Uses only the one-shot [GameRepository.getGameInfo], never the live game-state flow.
 */
class RejoinRepositoryImpl(
    private val storage: ActiveLobbyStorage,
    private val tokenStorage: TokenStorage,
    private val gameRepository: GameRepository,
) : RejoinRepository {

    override suspend fun remember(lobbyCode: String) {
        val username = tokenStorage.getUsername() ?: return
        storage.save(ActiveLobby(lobbyCode = lobbyCode, username = username))
    }

    override suspend fun forget() = storage.clear()

    override suspend fun findRejoinTarget(): RejoinTarget? {
        val stored = storage.get() ?: return null
        val username = tokenStorage.getUsername()
        if (username == null || stored.username != username) {
            storage.clear()
            return null
        }

        val code = stored.lobbyCode
        return when (val result = gameRepository.getGameInfo(code)) {
            is Result.Success -> {
                val info = result.data
                when {
                    username !in info.players -> forgetAndReturnNull()
                    !info.started -> RejoinTarget.Lobby(code)
                    info.winner == Winner.NOT_DECIDED -> RejoinTarget.Game(code)
                    else -> forgetAndReturnNull()
                }
            }
            // The server answered "no": the lobby is gone or not ours any more.
            is Result.Failure -> if (result.error in GONE) forgetAndReturnNull() else null
        }
    }

    private suspend fun forgetAndReturnNull(): RejoinTarget? {
        storage.clear()
        return null
    }

    private companion object {
        /** Failures that mean the lobby is not running for us. Anything else is "don't know": keep the code. */
        val GONE = setOf(
            DataError.Network.NOT_FOUND,
            DataError.Network.CONFLICT,
            DataError.Network.BAD_REQUEST,
            DataError.Network.FORBIDDEN,
        )
    }
}

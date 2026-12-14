package hu.blu3berry.avalon.core.domain.repository

import hu.blu3berry.avalon.core.domain.model.RejoinTarget

/**
 * Remembers the lobby the logged-in player is in, so a reopened app can put them back into it
 * (board decision #34). The remembered code is bound to the username it was stored for.
 */
interface RejoinRepository {

    /** Remember [lobbyCode] for the currently logged-in player, replacing any earlier one. */
    suspend fun remember(lobbyCode: String)

    suspend fun forget()

    /**
     * Asks the server whether the remembered lobby is still running for the logged-in player.
     *
     * @return where to put the player back; null when nothing is remembered, when the lobby is no
     *   longer running for them (the code is then forgotten), or when the server could not be asked
     *   (the code is then kept for the next start).
     */
    suspend fun findRejoinTarget(): RejoinTarget?
}

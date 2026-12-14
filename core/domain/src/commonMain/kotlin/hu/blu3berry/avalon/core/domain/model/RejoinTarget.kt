package hu.blu3berry.avalon.core.domain.model

/** Where a reopened app should put the player back: the lobby still waiting, or the game in progress. */
sealed interface RejoinTarget {
    val lobbyCode: String

    data class Lobby(override val lobbyCode: String) : RejoinTarget

    data class Game(override val lobbyCode: String) : RejoinTarget
}

package hu.blu3berry.avalon.core.data.storage

/** A remembered lobby code and the username it was stored for. */
data class ActiveLobby(val lobbyCode: String, val username: String)

/** Device-local memory of the lobby the player is in, for rejoin after the app was closed. */
interface ActiveLobbyStorage {
    suspend fun get(): ActiveLobby?
    suspend fun save(lobby: ActiveLobby)
    suspend fun clear()
}

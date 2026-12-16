package hu.blu3berry.avalon.core.data.storage

/** Test double for [ActiveLobbyStorage]. */
class InMemoryActiveLobbyStorage : ActiveLobbyStorage {
    private var lobby: ActiveLobby? = null
    override suspend fun get(): ActiveLobby? = lobby
    override suspend fun save(lobby: ActiveLobby) { this.lobby = lobby }
    override suspend fun clear() { lobby = null }
}

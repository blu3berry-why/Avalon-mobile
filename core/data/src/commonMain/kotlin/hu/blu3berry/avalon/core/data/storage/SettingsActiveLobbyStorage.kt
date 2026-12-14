package hu.blu3berry.avalon.core.data.storage

import com.russhwolf.settings.Settings

/**
 * [ActiveLobbyStorage] on the same encrypted [Settings] the token lives in, under its own keys —
 * [TokenStorage.clear] and [clear] each remove only their own entries.
 */
class SettingsActiveLobbyStorage(private val settings: Settings) : ActiveLobbyStorage {

    override suspend fun get(): ActiveLobby? {
        val code = settings.getStringOrNull(KEY_CODE) ?: return null
        val username = settings.getStringOrNull(KEY_USERNAME) ?: return null
        return ActiveLobby(lobbyCode = code, username = username)
    }

    override suspend fun save(lobby: ActiveLobby) {
        settings.putString(KEY_CODE, lobby.lobbyCode)
        settings.putString(KEY_USERNAME, lobby.username)
    }

    override suspend fun clear() {
        settings.remove(KEY_CODE)
        settings.remove(KEY_USERNAME)
    }

    private companion object {
        const val KEY_CODE = "active_lobby_code"
        const val KEY_USERNAME = "active_lobby_username"
    }
}

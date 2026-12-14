package hu.blu3berry.avalon.core.data.storage

import com.russhwolf.settings.PreferencesSettings
import kotlinx.coroutines.test.runTest
import java.util.prefs.Preferences
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Same throwaway-`Preferences`-node setup as [SecureSettingsTokenStorageTest]. */
class SettingsActiveLobbyStorageTest {

    private val node = Preferences.userRoot().node("hu/blu3berry/avalon/test/lobby-${System.nanoTime()}")
    private val settings = PreferencesSettings(node)
    private val storage = SettingsActiveLobbyStorage(settings)

    @AfterTest
    fun removeNode() {
        node.removeNode()
    }

    @Test
    fun `starts empty`() = runTest {
        assertNull(storage.get())
    }

    @Test
    fun `saved lobby reads back and survives a new instance`() = runTest {
        storage.save(ActiveLobby(lobbyCode = "ABCD", username = "arthur"))

        assertEquals(ActiveLobby("ABCD", "arthur"), storage.get())
        assertEquals(ActiveLobby("ABCD", "arthur"), SettingsActiveLobbyStorage(PreferencesSettings(node)).get())
    }

    @Test
    fun `saving again replaces the lobby`() = runTest {
        storage.save(ActiveLobby("ABCD", "arthur"))
        storage.save(ActiveLobby("WXYZ", "arthur"))

        assertEquals("WXYZ", storage.get()?.lobbyCode)
    }

    @Test
    fun `clear removes the lobby but not the token stored alongside it`() = runTest {
        val tokens = SecureSettingsTokenStorage(settings)
        tokens.saveToken("jwt-123")
        storage.save(ActiveLobby("ABCD", "arthur"))

        storage.clear()

        assertNull(storage.get())
        assertTrue(tokens.hasToken())
    }

    @Test
    fun `token clear leaves the lobby alone`() = runTest {
        val tokens = SecureSettingsTokenStorage(settings)
        tokens.saveToken("jwt-123")
        storage.save(ActiveLobby("ABCD", "arthur"))

        tokens.clear()

        assertEquals(ActiveLobby("ABCD", "arthur"), storage.get())
    }
}

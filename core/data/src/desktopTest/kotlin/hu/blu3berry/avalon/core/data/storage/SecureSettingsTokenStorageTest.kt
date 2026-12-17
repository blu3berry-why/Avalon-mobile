package hu.blu3berry.avalon.core.data.storage

import com.russhwolf.settings.PreferencesSettings
import kotlinx.coroutines.test.runTest
import java.util.prefs.Preferences
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Runs against the same JVM `Preferences` backend [SecureSettingsFactory] uses on desktop, but
 * on a throwaway node so a test run never touches a developer's real stored session.
 */
class SecureSettingsTokenStorageTest {

    private val node = Preferences.userRoot().node("hu/blu3berry/avalon/test/tokens-${System.nanoTime()}")
    private val storage = SecureSettingsTokenStorage(PreferencesSettings(node))

    @AfterTest
    fun removeNode() {
        node.removeNode()
    }

    @Test
    fun `starts empty`() = runTest {
        assertFalse(storage.hasToken())
        assertNull(storage.getToken())
        assertNull(storage.getUsername())
        assertFalse(storage.isGuest())
    }

    @Test
    fun `clear resets the guest flag`() = runTest {
        storage.saveGuest(true)
        assertTrue(storage.isGuest())

        storage.clear()

        assertFalse(storage.isGuest())
    }

    @Test
    fun `saved token and username read back`() = runTest {
        storage.saveToken("jwt-123")
        storage.saveUsername("arthur")

        assertTrue(storage.hasToken())
        assertEquals("jwt-123", storage.getToken())
        assertEquals("arthur", storage.getUsername())
    }

    @Test
    fun `saving again replaces the token`() = runTest {
        storage.saveToken("old")
        storage.saveToken("new")

        assertEquals("new", storage.getToken())
    }

    @Test
    fun `persists across instances on the same node`() = runTest {
        storage.saveToken("jwt-123")

        assertEquals("jwt-123", SecureSettingsTokenStorage(PreferencesSettings(node)).getToken())
    }

    @Test
    fun `clear removes both token and username`() = runTest {
        storage.saveToken("jwt-123")
        storage.saveUsername("arthur")

        storage.clear()

        assertFalse(storage.hasToken())
        assertNull(storage.getToken())
        assertNull(storage.getUsername())
    }
}

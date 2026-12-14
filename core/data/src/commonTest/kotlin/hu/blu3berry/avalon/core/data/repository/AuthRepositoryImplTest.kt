package hu.blu3berry.avalon.core.data.repository

import app.cash.turbine.test
import hu.blu3berry.avalon.core.data.network.respondJson
import hu.blu3berry.avalon.core.data.network.useAuthApiEngine
import hu.blu3berry.avalon.core.data.session.SessionManagerImpl
import hu.blu3berry.avalon.core.data.storage.ActiveLobby
import hu.blu3berry.avalon.core.data.storage.InMemoryActiveLobbyStorage
import hu.blu3berry.avalon.core.data.storage.InMemoryTokenStorage
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.session.AuthEvent
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.respondOk
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthRepositoryImplTest {

    private val tokenStorage = InMemoryTokenStorage()
    private val sessionManager = SessionManagerImpl()
    private val activeLobbyStorage = InMemoryActiveLobbyStorage()
    private val repository = AuthRepositoryImpl(tokenStorage, activeLobbyStorage, sessionManager)

    @Test
    fun `login persists both the token and the username`() = runTest {
        useAuthApiEngine(MockEngine { respondJson("""{"username":"arthur","token":"jwt-123"}""") })

        assertIs<Result.Success<Unit, DataError.Network>>(repository.login("arthur", "excalibur"))

        assertEquals("jwt-123", tokenStorage.getToken())
        assertEquals("arthur", tokenStorage.getUsername())
        assertTrue(repository.isLoggedIn())
        assertEquals("arthur", repository.currentUsername())
    }

    @Test
    fun `register does not persist anything`() = runTest {
        useAuthApiEngine(MockEngine { respondOk() })

        assertIs<Result.Success<Unit, DataError.Network>>(
            repository.register("arthur", "excalibur", email = null),
        )

        assertNull(tokenStorage.getToken())
        assertNull(tokenStorage.getUsername())
        assertFalse(repository.isLoggedIn())
    }

    @Test
    fun `a 401 from login is UNAUTHORIZED without a session-expired event`() = runTest {
        useAuthApiEngine(MockEngine { respondError(HttpStatusCode.Unauthorized) })

        sessionManager.events.test {
            val result = repository.login("arthur", "wrong")

            assertEquals(
                DataError.Network.UNAUTHORIZED,
                assertIs<Result.Failure<Unit, DataError.Network>>(result).error,
            )
            // Wrong password, not an expired session: the auth service carve-out in
            // EitherToResult.kt must not raise SessionExpired.
            expectNoEvents()
        }
        assertNull(tokenStorage.getToken())
    }

    @Test
    fun `logout clears storage and emits LogoutRequired`() = runTest {
        tokenStorage.saveToken("jwt-123")
        tokenStorage.saveUsername("arthur")
        activeLobbyStorage.save(ActiveLobby(lobbyCode = "ABCD", username = "arthur"))

        sessionManager.events.test {
            repository.logout()
            assertEquals(AuthEvent.LogoutRequired, awaitItem())
            expectNoEvents()
        }

        assertNull(tokenStorage.getToken())
        assertNull(tokenStorage.getUsername())
        // A logged-out device must not rejoin the old lobby on next start.
        assertNull(activeLobbyStorage.get())
    }
}

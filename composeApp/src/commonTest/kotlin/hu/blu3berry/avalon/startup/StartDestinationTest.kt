package hu.blu3berry.avalon.startup

import hu.blu3berry.avalon.core.domain.model.RejoinTarget
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult
import hu.blu3berry.avalon.core.domain.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

private class SessionCheckAuthRepository(private val check: () -> Boolean) : AuthRepository {
    override suspend fun guestLogin(nickname: String): EmptyResult<DataError.Network> = Result.Success(Unit)
    override suspend fun isGuest(): Boolean = false
    override suspend fun login(username: String, password: String): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun register(username: String, password: String, email: String?): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun logout() = Unit
    override suspend fun isLoggedIn(): Boolean = check()
    override suspend fun currentUsername(): String? = null
}

class StartDestinationTest {

    private val loggedIn = SessionCheckAuthRepository { true }

    @Test
    fun `stored session with nothing to rejoin starts on Home`() = runTest {
        val rejoin = FakeRejoinRepository { null }

        assertEquals(StartDestination.Home, resolveStartDestination(loggedIn, rejoin))
        assertEquals(1, rejoin.findCalls)
    }

    @Test
    fun `stored running game navigates into the game`() = runTest {
        val rejoin = FakeRejoinRepository { RejoinTarget.Game("ABCD") }

        assertEquals(
            StartDestination.Rejoin(RejoinTarget.Game("ABCD")),
            resolveStartDestination(loggedIn, rejoin),
        )
    }

    @Test
    fun `stored waiting lobby navigates into the lobby`() = runTest {
        val rejoin = FakeRejoinRepository { RejoinTarget.Lobby("ABCD") }

        assertEquals(
            StartDestination.Rejoin(RejoinTarget.Lobby("ABCD")),
            resolveStartDestination(loggedIn, rejoin),
        )
    }

    @Test
    fun `rejoin check that never answers starts on Home after the time limit`() = runTest {
        val rejoin = FakeRejoinRepository { awaitCancellation() }

        assertEquals(StartDestination.Home, resolveStartDestination(loggedIn, rejoin))
        assertEquals(REJOIN_CHECK_TIMEOUT.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `failing rejoin check starts on Home`() = runTest {
        val rejoin = FakeRejoinRepository { throw IllegalStateException("storage unreadable") }

        assertEquals(StartDestination.Home, resolveStartDestination(loggedIn, rejoin))
    }

    @Test
    fun `no stored session starts on Login without a rejoin check`() = runTest {
        val rejoin = FakeRejoinRepository { RejoinTarget.Game("ABCD") }

        assertEquals(StartDestination.Login, resolveStartDestination(SessionCheckAuthRepository { false }, rejoin))
        assertEquals(0, rejoin.findCalls)
    }

    @Test
    fun `failing session check starts on Login`() = runTest {
        val repository = SessionCheckAuthRepository { throw IllegalStateException("keystore unavailable") }

        assertEquals(StartDestination.Login, resolveStartDestination(repository, FakeRejoinRepository()))
    }
}

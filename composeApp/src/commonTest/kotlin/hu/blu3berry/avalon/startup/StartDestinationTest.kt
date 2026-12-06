package hu.blu3berry.avalon.startup

import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult
import hu.blu3berry.avalon.core.domain.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

private class SessionCheckAuthRepository(private val check: () -> Boolean) : AuthRepository {
    override suspend fun login(username: String, password: String): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun register(username: String, password: String, email: String?): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun logout() = Unit
    override suspend fun isLoggedIn(): Boolean = check()
    override suspend fun currentUsername(): String? = null
}

class StartDestinationTest {

    @Test
    fun `stored session starts on Home`() = runTest {
        assertEquals(StartDestination.HOME, resolveStartDestination(SessionCheckAuthRepository { true }))
    }

    @Test
    fun `no stored session starts on Login`() = runTest {
        assertEquals(StartDestination.LOGIN, resolveStartDestination(SessionCheckAuthRepository { false }))
    }

    @Test
    fun `failing session check starts on Login`() = runTest {
        val repository = SessionCheckAuthRepository { throw IllegalStateException("keystore unavailable") }
        assertEquals(StartDestination.LOGIN, resolveStartDestination(repository))
    }
}

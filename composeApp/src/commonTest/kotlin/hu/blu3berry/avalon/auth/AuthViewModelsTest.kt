package hu.blu3berry.avalon.auth

import app.cash.turbine.test
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult
import hu.blu3berry.avalon.core.domain.result.Result
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

private class FakeAuthRepository : AuthRepository {
    var loginResult: EmptyResult<DataError.Network> = Result.Success(Unit)
    var registerResult: EmptyResult<DataError.Network> = Result.Success(Unit)
    var loginCalls = 0
    var guestResult: EmptyResult<DataError.Network> = Result.Success(Unit)
    val guestNicknames = mutableListOf<String>()

    override suspend fun guestLogin(nickname: String): EmptyResult<DataError.Network> {
        guestNicknames += nickname
        return guestResult
    }

    override suspend fun isGuest(): Boolean = false

    override suspend fun login(username: String, password: String): EmptyResult<DataError.Network> {
        loginCalls++
        return loginResult
    }

    override suspend fun register(
        username: String,
        password: String,
        email: String?,
    ): EmptyResult<DataError.Network> = registerResult

    override suspend fun logout() = Unit
    override suspend fun isLoggedIn(): Boolean = false
    override suspend fun currentUsername(): String? = null
}

class AuthViewModelsTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeAuthRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun loginVm(sessionExpired: Boolean = false) =
        LoginViewModel(repository, sessionExpired).apply {
            onAction(LoginAction.UsernameChanged("merlin"))
            onAction(LoginAction.PasswordChanged("excalibur"))
        }

    @Test
    fun `login success emits LoggedIn`() = runTest(dispatcher) {
        val vm = loginVm()
        vm.events.test {
            vm.onAction(LoginAction.Submit)
            assertEquals(LoginEvent.LoggedIn, awaitItem())
        }
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `login failure surfaces error and clears sessionExpired banner`() = runTest(dispatcher) {
        repository.loginResult = Result.Failure(DataError.Network.UNAUTHORIZED)
        val vm = loginVm(sessionExpired = true)
        vm.onAction(LoginAction.Submit)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(DataError.Network.UNAUTHORIZED, vm.state.value.error)
        assertFalse(vm.state.value.sessionExpired)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `blank credentials never submit`() = runTest(dispatcher) {
        val vm = LoginViewModel(repository)
        vm.onAction(LoginAction.Submit)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, repository.loginCalls)
    }

    private fun registerVm() = RegisterViewModel(repository).apply {
        onAction(RegisterAction.UsernameChanged("percival"))
        onAction(RegisterAction.PasswordChanged("grail"))
    }

    @Test
    fun `register success auto-logs-in`() = runTest(dispatcher) {
        val vm = registerVm()
        vm.events.test {
            vm.onAction(RegisterAction.Submit)
            assertEquals(RegisterEvent.RegisteredAndLoggedIn, awaitItem())
        }
        assertEquals(1, repository.loginCalls)
    }

    @Test
    fun `register success with failed login falls back to Registered`() = runTest(dispatcher) {
        repository.loginResult = Result.Failure(DataError.Network.SERVER_ERROR)
        val vm = registerVm()
        vm.events.test {
            vm.onAction(RegisterAction.Submit)
            assertEquals(RegisterEvent.Registered, awaitItem())
        }
    }

    @Test
    fun `register failure surfaces error without login attempt`() = runTest(dispatcher) {
        repository.registerResult = Result.Failure(DataError.Network.CONFLICT)
        val vm = registerVm()
        vm.onAction(RegisterAction.Submit)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(DataError.Network.CONFLICT, vm.state.value.error)
        assertEquals(0, repository.loginCalls)
    }

    @Test
    fun `login error can be dismissed`() = runTest(dispatcher) {
        repository.loginResult = Result.Failure(DataError.Network.UNAUTHORIZED)
        val vm = loginVm()
        vm.onAction(LoginAction.Submit)
        dispatcher.scheduler.advanceUntilIdle()
        vm.onAction(LoginAction.DismissError)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `register error can be dismissed`() = runTest(dispatcher) {
        repository.registerResult = Result.Failure(DataError.Network.CONFLICT)
        val vm = registerVm()
        vm.onAction(RegisterAction.Submit)
        dispatcher.scheduler.advanceUntilIdle()
        vm.onAction(RegisterAction.DismissError)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `valid nickname plays as guest with the trimmed nickname`() = runTest(dispatcher) {
        val vm = LoginViewModel(repository)
        vm.onAction(LoginAction.NicknameChanged("  Árvíztűrő_2 "))
        assertTrue(vm.state.value.canPlayAsGuest)
        vm.events.test {
            vm.onAction(LoginAction.PlayAsGuest)
            assertEquals(LoginEvent.LoggedIn, awaitItem())
        }
        assertEquals(listOf("Árvíztűrő_2"), repository.guestNicknames)
        assertEquals(0, repository.loginCalls)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun `invalid nickname is blocked before any request`() = runTest(dispatcher) {
        val vm = LoginViewModel(repository)
        for (nickname in listOf("", "   ", "Merlin#1", "a".repeat(21), "wizard!")) {
            vm.onAction(LoginAction.NicknameChanged(nickname))
            assertFalse(vm.state.value.canPlayAsGuest, nickname)
            vm.onAction(LoginAction.PlayAsGuest)
        }
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(repository.guestNicknames.isEmpty())
        assertTrue(vm.state.value.showNicknameHint)
    }

    @Test
    fun `server 400 on the guest path shows the server's nickname message`() = runTest(dispatcher) {
        repository.guestResult = Result.Failure(DataError.Network.BAD_REQUEST)
        val vm = LoginViewModel(repository)
        vm.onAction(LoginAction.NicknameChanged("Merlin"))
        vm.events.test {
            vm.onAction(LoginAction.PlayAsGuest)
            dispatcher.scheduler.advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(DataError.Network.BAD_REQUEST, vm.state.value.guestError)
        assertNull(vm.state.value.error)
        assertEquals(
            "nickname must be 1-20 letters, digits, spaces, _ or -",
            vm.state.value.guestError?.toGuestMessage(),
        )
        assertFalse(vm.state.value.isLoading)
    }
}

package hu.blu3berry.avalon.home

import app.cash.turbine.test
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.lobby.FakeLobbyRepository
import hu.blu3berry.avalon.startup.FakeRejoinRepository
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

private class SessionKindAuthRepository(var guest: Boolean = false) : AuthRepository {
    override suspend fun login(username: String, password: String): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun guestLogin(nickname: String): EmptyResult<DataError.Network> = Result.Success(Unit)
    override suspend fun register(username: String, password: String, email: String?): EmptyResult<DataError.Network> =
        Result.Success(Unit)
    override suspend fun logout() = Unit
    override suspend fun isLoggedIn(): Boolean = true
    override suspend fun currentUsername(): String? = "arthur"
    override suspend fun isGuest(): Boolean = guest
}

class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeLobbyRepository()
    private val rejoin = FakeRejoinRepository()
    private val auth = SessionKindAuthRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `create success enters the new lobby`() = runTest(dispatcher) {
        repository.createResult = Result.Success("WXYZ")
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.events.test {
            vm.onAction(HomeAction.CreateLobby)
            assertEquals(HomeEvent.EnterLobby("WXYZ"), awaitItem())
        }
        assertEquals(listOf("WXYZ"), rejoin.remembered)
    }

    @Test
    fun `create success joins the new lobby before entering it`() = runTest(dispatcher) {
        repository.createResult = Result.Success("WXYZ")
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.events.test {
            vm.onAction(HomeAction.CreateLobby)
            assertEquals(HomeEvent.EnterLobby("WXYZ"), awaitItem())
        }
        assertEquals(listOf("WXYZ"), repository.joinedCodes)
    }

    @Test
    fun `create then join failure shows the error and retry re-joins without creating again`() = runTest(dispatcher) {
        repository.createResult = Result.Success("WXYZ")
        repository.joinResult = Result.Failure(DataError.Network.NO_INTERNET)
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.events.test {
            vm.onAction(HomeAction.CreateLobby)
            dispatcher.scheduler.advanceUntilIdle()
            expectNoEvents()
            assertEquals(DataError.Network.NO_INTERNET, vm.state.value.error)
            assertTrue(rejoin.remembered.isEmpty())

            repository.joinResult = Result.Success(Unit)
            vm.onAction(HomeAction.Retry)
            assertEquals(HomeEvent.EnterLobby("WXYZ"), awaitItem())
        }
        assertEquals(1, repository.createCalls)
        assertEquals(listOf("WXYZ", "WXYZ"), repository.joinedCodes)
        assertEquals(listOf("WXYZ"), rejoin.remembered)
    }

    @Test
    fun `join success enters the lobby with the trimmed code`() = runTest(dispatcher) {
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.onAction(HomeAction.JoinCodeChanged(" ABCD "))
        vm.events.test {
            vm.onAction(HomeAction.JoinLobby)
            assertEquals(HomeEvent.EnterLobby("ABCD"), awaitItem())
        }
        assertEquals(listOf("ABCD"), rejoin.remembered)
    }

    @Test
    fun `join failure surfaces the error`() = runTest(dispatcher) {
        repository.joinResult = Result.Failure(DataError.Network.NOT_FOUND)
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.onAction(HomeAction.JoinCodeChanged("NOPE"))
        vm.onAction(HomeAction.JoinLobby)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(DataError.Network.NOT_FOUND, vm.state.value.error)
        assertTrue(rejoin.remembered.isEmpty())
    }

    @Test
    fun `dismissing an error clears it but keeps the retry`() = runTest(dispatcher) {
        repository.joinResult = Result.Failure(DataError.Network.NO_INTERNET)
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.onAction(HomeAction.JoinCodeChanged("ABCD"))
        vm.onAction(HomeAction.JoinLobby)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.value.canRetry)

        vm.onAction(HomeAction.DismissError)
        assertNull(vm.state.value.error)
        assertTrue(vm.state.value.canRetry)
    }

    @Test
    fun `retry re-sends a failed join with the same code`() = runTest(dispatcher) {
        repository.joinResult = Result.Failure(DataError.Network.NO_INTERNET)
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.onAction(HomeAction.JoinCodeChanged(" ABCD "))
        vm.onAction(HomeAction.JoinLobby)
        dispatcher.scheduler.advanceUntilIdle()

        repository.joinResult = Result.Success(Unit)
        vm.events.test {
            vm.onAction(HomeAction.DismissError)
            vm.onAction(HomeAction.Retry)
            assertEquals(HomeEvent.EnterLobby("ABCD"), awaitItem())
        }
        assertEquals(listOf("ABCD", "ABCD"), repository.joinedCodes)
        assertFalse(vm.state.value.canRetry)
    }

    @Test
    fun `retry re-sends a failed create`() = runTest(dispatcher) {
        repository.createResult = Result.Failure(DataError.Network.SERVER_ERROR)
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.onAction(HomeAction.CreateLobby)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(DataError.Network.SERVER_ERROR, vm.state.value.error)

        repository.createResult = Result.Success("WXYZ")
        vm.events.test {
            vm.onAction(HomeAction.Retry)
            assertEquals(HomeEvent.EnterLobby("WXYZ"), awaitItem())
        }
        assertEquals(2, repository.createCalls)
    }

    @Test
    fun `retry does nothing when nothing failed`() = runTest(dispatcher) {
        val vm = HomeViewModel(repository, rejoin, auth)
        vm.onAction(HomeAction.Retry)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, repository.createCalls)
        assertTrue(repository.joinedCodes.isEmpty())
    }

    @Test
    fun `an account session shows the Profile entry`() = runTest(dispatcher) {
        val vm = HomeViewModel(repository, rejoin, auth)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.value.showProfile)
    }

    @Test
    fun `a guest session hides the Profile entry`() = runTest(dispatcher) {
        auth.guest = true
        val vm = HomeViewModel(repository, rejoin, auth)
        dispatcher.scheduler.advanceUntilIdle()
        assertFalse(vm.state.value.showProfile)
    }
}

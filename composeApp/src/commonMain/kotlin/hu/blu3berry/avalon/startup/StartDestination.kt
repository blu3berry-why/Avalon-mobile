package hu.blu3berry.avalon.startup

import hu.blu3berry.avalon.core.domain.model.RejoinTarget
import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import hu.blu3berry.avalon.core.domain.repository.RejoinRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull

sealed interface StartDestination {
    data object Login : StartDestination
    data object Home : StartDestination

    /** Logged in and the remembered lobby is still running: open it (with Home underneath). */
    data class Rejoin(val target: RejoinTarget) : StartDestination
}

/** Long enough for one game-state read on a slow network, short enough not to strand the splash. */
val REJOIN_CHECK_TIMEOUT: Duration = 5.seconds

/**
 * Picks the first screen from the stored session, then — when logged in — whether to put the
 * player straight back into their remembered lobby (board decision #34).
 *
 * A session check that throws (corrupt or unreadable token storage) counts as logged out: Login
 * is always a safe place to start, a crash or a stuck loading screen is not. Likewise a rejoin
 * check that throws or does not answer within [rejoinTimeout] starts on Home.
 */
suspend fun resolveStartDestination(
    authRepository: AuthRepository,
    rejoinRepository: RejoinRepository,
    rejoinTimeout: Duration = REJOIN_CHECK_TIMEOUT,
): StartDestination {
    val loggedIn = guard(fallback = false) { authRepository.isLoggedIn() }
    if (!loggedIn) return StartDestination.Login

    val target = guard(fallback = null) {
        withTimeoutOrNull(rejoinTimeout) { rejoinRepository.findRejoinTarget() }
    }
    return target?.let(StartDestination::Rejoin) ?: StartDestination.Home
}

private inline fun <T> guard(fallback: T, block: () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        // withTimeoutOrNull's own timeout never reaches here; this is a real cancellation.
        throw e
    } catch (e: Exception) {
        fallback
    }

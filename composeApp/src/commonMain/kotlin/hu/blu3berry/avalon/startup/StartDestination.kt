package hu.blu3berry.avalon.startup

import hu.blu3berry.avalon.core.domain.repository.AuthRepository
import kotlin.coroutines.cancellation.CancellationException

enum class StartDestination { HOME, LOGIN }

/**
 * Picks the first screen from the stored session. A session check that throws (corrupt or
 * unreadable token storage) counts as logged out: Login is always a safe place to start, a
 * crash or a stuck loading screen is not.
 */
suspend fun resolveStartDestination(authRepository: AuthRepository): StartDestination =
    try {
        if (authRepository.isLoggedIn()) StartDestination.HOME else StartDestination.LOGIN
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        StartDestination.LOGIN
    }

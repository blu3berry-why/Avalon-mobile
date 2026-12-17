package hu.blu3berry.avalon.core.domain.repository

import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.EmptyResult

/**
 * Login/registration against the ForwardAuth service. A successful [login] persists the JWT
 * in the token store, which is what every other repository's requests authenticate with —
 * callers get no token back and never handle one.
 */
interface AuthRepository {

    suspend fun login(username: String, password: String): EmptyResult<DataError.Network>

    /**
     * Starts a guest session (no account) with [nickname]; the server answers with a
     * `<nickname>#<4 digits>` username. Persists the session like [login] and marks it as a
     * guest. A 400 means the server rejected the nickname.
     */
    suspend fun guestLogin(nickname: String): EmptyResult<DataError.Network>

    suspend fun register(
        username: String,
        password: String,
        email: String? = null,
    ): EmptyResult<DataError.Network>

    /** Drops the stored token. Purely local — the JWT stays valid server-side until it expires. */
    suspend fun logout()

    suspend fun isLoggedIn(): Boolean

    /** Username the current session was authenticated as; null when logged out. */
    suspend fun currentUsername(): String?

    /** True for a guest session: there is no user record on the server to fetch. */
    suspend fun isGuest(): Boolean
}

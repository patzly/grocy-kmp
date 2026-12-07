package com.patrickzedler.grocy.core.data.auth

import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.network.ProxyLoginRequests
import com.patrickzedler.grocy.core.network.RequestHeaders
import kotlinx.coroutines.flow.Flow

/**
 * A new login in the browser for the proxy in front of the current login's server, when its
 * last one expired ([requested], see [ProxyLoginRequests]).
 */
class ProxyLoginRenewal(
    private val authRepository: AuthRepository,
    private val requests: ProxyLoginRequests,
) {

    /** The connection whose proxy asks for a new login, null while none does. */
    val requested: Flow<ServerConnection.ApiKey?> = requests.requested

    /**
     * Takes the [cookies] of the browser if they get the requests of [connection] past its proxy
     * and renews its login with them; false while they do not, e.g. on the proxy's login page.
     */
    suspend fun tryCookies(connection: ServerConnection.ApiKey, cookies: String): Boolean {
        if (!RequestHeaders.areValid(connection.headers, cookies)) return false
        if (!authRepository.passesProxy(connection.copy(proxyCookies = cookies))) return false
        authRepository.renewProxyLogin(cookies)
        requests.answered()
        return true
    }

    /** The user does not want to log in again now; not asked again for this connection. */
    fun decline() = requests.decline()
}

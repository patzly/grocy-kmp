package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.ServerConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * When the proxy in front of a server asks for a new login in the browser: a request of a
 * connection with the cookies of one ([ServerConnection.ApiKey.proxyCookies]) was sent to the
 * proxy's login page or rejected, typically because that login expired. Asked once per
 * connection until it is answered or the user declines.
 */
class ProxyLoginRequests {

    private class State(
        val requested: ServerConnection.ApiKey? = null,
        val declined: Set<ServerConnection.ApiKey> = emptySet(),
    )

    // One value changed atomically, requests fail on several threads at once
    private val state = MutableStateFlow(State())

    /** The connection whose proxy asks for a new login, null while none does. */
    val requested: Flow<ServerConnection.ApiKey?> =
        state.map { it.requested }.distinctUntilChanged()

    /** Notes a failed request of [connection], which asks for a new login if [error] says so. */
    fun report(connection: ServerConnection, error: GrocyApiException) {
        if (connection !is ServerConnection.ApiKey || !asksForProxyLogin(connection, error)) return
        state.update { current ->
            if (connection in current.declined) current else State(connection, current.declined)
        }
    }

    /** The login was renewed, or the user logged out, so nothing is asked anymore. */
    fun answered() {
        state.update { State(declined = it.declined) }
    }

    /** The user does not want to log in again; not asked again for this connection. */
    fun decline() {
        state.update { current ->
            State(declined = current.declined + listOfNotNull(current.requested))
        }
    }
}

/**
 * Whether [error] of a request with the cookies of a browser login means the proxy wants a new
 * one: its login page is on another origin (redirect), it shows that page at the server's own
 * address instead of Grocy's answer (e.g. oauth2-proxy, Authentik's outpost) or it rejects the
 * request itself. Not a 403, which is also Grocy's own answer to missing permissions.
 */
internal fun asksForProxyLogin(
    connection: ServerConnection.ApiKey,
    error: GrocyApiException,
): Boolean = connection.proxyCookies != null && (
    error is GrocyApiException.Redirected ||
        error is GrocyApiException.Unauthorized ||
        error is GrocyApiException.NotGrocyServer
    )

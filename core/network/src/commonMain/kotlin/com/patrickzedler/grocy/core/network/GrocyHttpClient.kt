package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.network.NetworkProxy
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal val GrocyJson = Json {
    // Grocy adds fields over time, unknown ones must not break older clients
    ignoreUnknownKeys = true
}

/**
 * One client per process, shared by all requests. Every request waits for [proxy] and goes
 * where it says, on Android; browsers use their own proxy settings. Requests into the local
 * network wait at [localNetwork] while the user is asked to allow them (Android only).
 */
fun createGrocyHttpClient(
    localNetwork: LocalNetworkGate? = null,
    tls: TlsOptions? = null,
    proxy: suspend () -> NetworkProxy = { NetworkProxy.System },
    loadingTimeoutMillis: () -> Long = { DEFAULT_REQUEST_TIMEOUT_MILLIS },
): HttpClient = platformHttpClient(proxy, localNetwork, tls) {
    configureGrocyClient(proxy, loadingTimeoutMillis)
}

/**
 * Same configuration as [createGrocyHttpClient] on a given engine, e.g. a mock in tests;
 * [isLocal] stands in for the platform's check of a request's destination.
 */
fun createGrocyHttpClient(
    engine: HttpClientEngine,
    localNetwork: LocalNetworkGate? = null,
    isLocal: suspend (Url) -> Boolean = { false },
    proxy: suspend () -> NetworkProxy = { NetworkProxy.System },
    loadingTimeoutMillis: () -> Long = { DEFAULT_REQUEST_TIMEOUT_MILLIS },
): HttpClient = HttpClient(engine) {
    configureGrocyClient(proxy, loadingTimeoutMillis)
    localNetwork?.let { install(localNetworkPlugin(it, isLocal)) }
}

internal fun HttpClientConfig<*>.configureGrocyClient(
    proxy: suspend () -> NetworkProxy,
    loadingTimeoutMillis: () -> Long,
) {
    install(ContentNegotiation) {
        json(GrocyJson)
    }
    install(HttpTimeout) {
        connectTimeoutMillis = DEFAULT_CONNECT_TIMEOUT_MILLIS
        requestTimeoutMillis = DEFAULT_REQUEST_TIMEOUT_MILLIS
    }
    install(requestTimeouts(proxy, loadingTimeoutMillis))
    install(RedirectGuard)
    // Home Assistant ingress sessions are created through its WebSocket API
    install(WebSockets)
}

/**
 * The user's loading timeout for every request, read per request so a change applies at once; a
 * shorter one shortens the connect timeout too. Tor builds a circuit to a server before the first
 * byte, which takes longer than a direct way, so it gets at least its own longer timeouts.
 */
private fun requestTimeouts(
    proxy: suspend () -> NetworkProxy,
    loadingTimeoutMillis: () -> Long,
) = createClientPlugin("RequestTimeouts") {
    onRequest { request, _ ->
        val loading = loadingTimeoutMillis()
        val isTor = proxy() == NetworkProxy.Tor
        request.timeout {
            connectTimeoutMillis = if (isTor) {
                TOR_CONNECT_TIMEOUT_MILLIS
            } else {
                minOf(DEFAULT_CONNECT_TIMEOUT_MILLIS, loading)
            }
            requestTimeoutMillis =
                if (isTor) maxOf(TOR_REQUEST_TIMEOUT_MILLIS, loading) else loading
        }
    }
}

internal const val DEFAULT_CONNECT_TIMEOUT_MILLIS = 15_000L

/** The default loading timeout, `NetworkSettings.DEFAULT_LOADING_TIMEOUT_SECONDS`. */
const val DEFAULT_REQUEST_TIMEOUT_MILLIS = 30_000L

internal const val TOR_CONNECT_TIMEOUT_MILLIS = 60_000L
internal const val TOR_REQUEST_TIMEOUT_MILLIS = 120_000L

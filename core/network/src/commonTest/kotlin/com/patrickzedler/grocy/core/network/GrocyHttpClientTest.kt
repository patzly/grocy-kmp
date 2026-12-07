package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.network.NetworkProxy
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.request.get
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GrocyHttpClientTest {

    @Test
    fun torGetsLongerTimeoutsForBuildingItsCircuit() = runTest {
        val timeouts = connectAndRequestTimeouts(NetworkProxy.Tor)

        assertEquals(TOR_CONNECT_TIMEOUT_MILLIS to TOR_REQUEST_TIMEOUT_MILLIS, timeouts)
    }

    @Test
    fun otherWaysKeepTheUsualTimeouts() = runTest {
        val timeouts = connectAndRequestTimeouts(NetworkProxy.Http("proxy.lan", 8080))

        assertEquals(15_000L to 30_000L, timeouts)
    }

    @Test
    fun longerLoadingTimeoutLetsSlowServersAnswer() = runTest {
        val timeouts = connectAndRequestTimeouts(NetworkProxy.System, loadingTimeoutMillis = 90_000)

        assertEquals(15_000L to 90_000L, timeouts)
    }

    @Test
    fun shortLoadingTimeoutShortensTheConnectTimeoutToo() = runTest {
        val timeouts = connectAndRequestTimeouts(NetworkProxy.System, loadingTimeoutMillis = 5_000)

        assertEquals(5_000L to 5_000L, timeouts)
    }

    @Test
    fun torKeepsItsLongerTimeoutsBelowALongerLoadingTimeout() = runTest {
        val timeouts = connectAndRequestTimeouts(NetworkProxy.Tor, loadingTimeoutMillis = 300_000)

        assertEquals(TOR_CONNECT_TIMEOUT_MILLIS to 300_000L, timeouts)
    }

    private suspend fun connectAndRequestTimeouts(
        proxy: NetworkProxy,
        loadingTimeoutMillis: Long = DEFAULT_REQUEST_TIMEOUT_MILLIS,
    ): Pair<Long?, Long?> {
        var timeouts: Pair<Long?, Long?>? = null
        val engine = MockEngine { request ->
            val capability = request.getCapabilityOrNull(HttpTimeoutCapability)
            timeouts = capability?.connectTimeoutMillis to capability?.requestTimeoutMillis
            respondOk()
        }

        createGrocyHttpClient(
            engine = engine,
            proxy = { proxy },
            loadingTimeoutMillis = { loadingTimeoutMillis },
        ).get("https://grocy.invalid/")

        return checkNotNull(timeouts)
    }
}

package com.patrickzedler.grocy.core.data.auth

import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.network.ProxyLoginRequests
import com.patrickzedler.grocy.core.testing.FakeCredentialStore
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ProxyLoginRenewalTest {

    private val credentialStore = FakeCredentialStore()
    private val server = FakeGrocyServer()
    private val requests = ProxyLoginRequests()
    private val renewal = ProxyLoginRenewal(AuthRepository(credentialStore, server.api), requests)

    private val expired = ServerConnection.ApiKey(
        serverUrl = "https://grocy.example.com",
        apiKey = "secret",
        proxyCookies = "authelia_session=expired",
    )

    @Test
    fun cookiesThatGetPastTheProxyRenewTheLoginAndEndTheQuestion() = runTest {
        credentialStore.save(expired)
        requests.report(expired, GrocyApiException.Unauthorized())

        val renewed = renewal.tryCookies(expired, "authelia_session=new")

        assertTrue(renewed)
        assertEquals(
            expired.copy(proxyCookies = "authelia_session=new"),
            credentialStore.connection.value,
        )
        assertNull(renewal.requested.first())
    }

    @Test
    fun cookiesTheProxyStillRejectsChangeNothing() = runTest {
        credentialStore.save(expired)
        server.respond(FakeGrocyServer.SYSTEM_INFO_PATH, status = HttpStatusCode.Unauthorized)

        val renewed = renewal.tryCookies(expired, "authelia_session=login-page")

        assertFalse(renewed)
        assertEquals(expired, credentialStore.connection.value)
    }

    @Test
    fun cookiesThatCannotBeSentAreNotTried() = runTest {
        credentialStore.save(expired)

        val renewed = renewal.tryCookies(expired, "a=1\nb=2")

        assertFalse(renewed)
        assertEquals(emptyList(), server.requestedPaths)
    }
}

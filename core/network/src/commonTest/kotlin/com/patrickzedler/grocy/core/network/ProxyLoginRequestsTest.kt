package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.ServerConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class ProxyLoginRequestsTest {

    private val connection = ServerConnection.ApiKey(
        serverUrl = "https://grocy.example.com",
        apiKey = "key",
        proxyCookies = "authelia_session=abc",
    )

    @Test
    fun aRedirectToTheLoginPageOrARejectionAskForANewLogin() {
        assertTrue(asksForProxyLogin(connection, GrocyApiException.Redirected("https://auth.x")))
        assertTrue(asksForProxyLogin(connection, GrocyApiException.Unauthorized()))
    }

    @Test
    fun theProxysLoginPageInsteadOfGrocysAnswerAsksForANewLogin() {
        assertTrue(asksForProxyLogin(connection, GrocyApiException.NotGrocyServer()))
    }

    @Test
    fun otherFailuresAskForNoNewLogin() {
        val failures = listOf(
            GrocyApiException.Unreachable(Exception()),
            GrocyApiException.HttpError(statusCode = 500, serverMessage = null),
            // Grocy's own answer to missing permissions
            GrocyApiException.HttpError(statusCode = 403, serverMessage = null),
        )

        assertTrue(failures.none { asksForProxyLogin(connection, it) })
    }

    @Test
    fun aConnectionWithoutBrowserLoginIsNeverAskedFor() {
        val withoutLogin = connection.copy(proxyCookies = null)

        assertFalse(asksForProxyLogin(withoutLogin, GrocyApiException.Redirected(null)))
    }

    @Test
    fun anAnsweredRequestIsAskedForAgainWhenTheLoginExpiresOnceMore() = runTest {
        val requests = ProxyLoginRequests()
        requests.report(connection, GrocyApiException.Unauthorized())
        assertEquals(connection, requests.requested.first())

        requests.answered()
        assertNull(requests.requested.first())
        requests.report(connection, GrocyApiException.Unauthorized())

        assertEquals(connection, requests.requested.first())
    }

    @Test
    fun aDeclinedConnectionIsNotAskedForAgain() = runTest {
        val requests = ProxyLoginRequests()
        requests.report(connection, GrocyApiException.Unauthorized())

        requests.decline()
        requests.report(connection, GrocyApiException.Unauthorized())

        assertNull(requests.requested.first())
    }
}

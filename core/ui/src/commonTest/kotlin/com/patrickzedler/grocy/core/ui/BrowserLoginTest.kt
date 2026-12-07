package com.patrickzedler.grocy.core.ui

import com.patrickzedler.grocy.core.model.network.NetworkProxy
import com.patrickzedler.grocy.core.model.network.ServerCertificate
import com.patrickzedler.grocy.core.model.network.TrustedCertificate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BrowserLoginTest {

    @Test
    fun aPageOfTheServerIsOnItsOrigin() {
        val server = "https://grocy.example.com/grocy"

        assertTrue(isSameOrigin("https://grocy.example.com/stockoverview?x=1", server))
        assertTrue(isSameOrigin("https://GROCY.example.com:443/", server))
    }

    @Test
    fun theLoginPageOfAnotherHostPortOrSchemeIsNot() {
        val server = "https://grocy.example.com"

        assertFalse(isSameOrigin("https://auth.example.com/?rd=https://grocy.example.com", server))
        assertFalse(isSameOrigin("https://grocy.example.com:8443/", server))
        assertFalse(isSameOrigin("http://grocy.example.com/", server))
        assertFalse(isSameOrigin("https://evil.example@auth.example.com/", server))
        assertFalse(isSameOrigin("about:blank", server))
    }

    @Test
    fun theProxyOfTheAppsRequestsIsTheBrowsersToo() {
        assertNull(proxyRuleOf(null))
        assertNull(proxyRuleOf(NetworkProxy.System))
        assertTrue(opensBrowser(NetworkProxy.System))
        assertEquals("socks5://127.0.0.1:9050", proxyRuleOf(NetworkProxy.Tor))
        assertEquals("http://proxy.lan:8080", proxyRuleOf(NetworkProxy.Http("proxy.lan", 8080)))
        assertEquals("socks5://[fd00::1]:1080", proxyRuleOf(NetworkProxy.Socks("fd00::1", 1080)))
    }

    @Test
    fun aProxyThatBlocksEveryRequestKeepsTheBrowserClosed() {
        assertFalse(opensBrowser(NetworkProxy.Blocked))
        assertNull(proxyRuleOf(NetworkProxy.Blocked))
    }

    @Test
    fun onlyACertificateTheUserTrustsForTheHostIsAccepted() {
        val trusted = listOf(
            TrustedCertificate(
                host = "grocy.lan",
                certificate = ServerCertificate(
                    sha256 = "ab12",
                    subject = "CN=grocy.lan",
                    issuer = "CN=grocy.lan",
                    notAfterEpochDay = 0,
                ),
            ),
        )

        assertTrue(isTrustedCertificate("GROCY.lan", "AB12", trusted))
        assertFalse(isTrustedCertificate("other.lan", "ab12", trusted))
        assertFalse(isTrustedCertificate("grocy.lan", "cd34", trusted))
    }
}

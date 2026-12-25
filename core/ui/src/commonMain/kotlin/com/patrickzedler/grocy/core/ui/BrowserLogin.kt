package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.patrickzedler.grocy.core.model.network.NetworkProxy
import com.patrickzedler.grocy.core.model.network.TrustedCertificate

/**
 * How the browser of a login on a proxy reaches the server like the app's requests do: through
 * the same [proxy] (Tor, HTTP, SOCKS5; null or system for the system's), trusting the same
 * certificates ([trusted]) and identifying with the same client certificate ([clientAlias]).
 */
data class BrowserLoginNetwork(
    val proxy: NetworkProxy? = null,
    val trusted: List<TrustedCertificate> = emptyList(),
    val clientAlias: String? = null,
)

/**
 * Provided by the app, read when a browser opens, so it follows the current settings; the
 * default reaches the server directly.
 */
val LocalBrowserLoginNetwork = staticCompositionLocalOf<() -> BrowserLoginNetwork> {
    { BrowserLoginNetwork() }
}

/** Whether the platform has a browser for the login on a proxy: Android, not browsers. */
expect val isBrowserLoginSupported: Boolean

/**
 * The login page of the proxy in front of [serverUrl] (Authelia, Authentik, Cloudflare Access,
 * ...) in a browser inside the app, full screen. Each time it shows a page of the server,
 * [onServerPage] gets the cookies it has for the server, to check whether they get requests past
 * the proxy; until then the user logs in. The browser keeps nothing after it closes.
 */
@Composable
expect fun BrowserLoginDialog(
    serverUrl: String,
    onServerPage: (cookies: String) -> Unit,
    onDismissRequest: () -> Unit,
)

/** Whether [url] is on the same origin (scheme, host, port) as [serverUrl]. */
internal fun isSameOrigin(url: String, serverUrl: String): Boolean {
    val first = originOf(url) ?: return false
    return first == originOf(serverUrl)
}

private fun originOf(url: String): String? {
    val scheme = url.substringBefore("://", "").lowercase().takeIf { it.isNotEmpty() }
        ?: return null
    val authority = url.substringAfter("://").takeWhile { it != '/' && it != '?' && it != '#' }
        .substringAfterLast('@')
        .lowercase()
    if (authority.isEmpty()) return null
    val hasPort = if (authority.startsWith("[")) "]:" in authority else ':' in authority
    val defaultPort = when (scheme) {
        "https" -> "443"
        "http" -> "80"
        else -> return null
    }
    return if (hasPort) "$scheme://$authority" else "$scheme://$authority:$defaultPort"
}

/**
 * The rule of the WebView's proxy for [proxy], null for the system's and for a blocked one,
 * which [opensBrowser] keeps closed. SOCKS5, so the proxy resolves the host names like the
 * app's requests through it.
 */
internal fun proxyRuleOf(proxy: NetworkProxy?): String? = when (proxy) {
    null, NetworkProxy.System, NetworkProxy.Blocked -> null
    NetworkProxy.Tor -> "socks5://${NetworkProxy.Tor.HOST}:${NetworkProxy.Tor.PORT}"
    is NetworkProxy.Http -> "http://${hostOf(proxy.host)}:${proxy.port}"
    is NetworkProxy.Socks -> "socks5://${hostOf(proxy.host)}:${proxy.port}"
}

/** Whether the browser may load at all: not while the app's proxy blocks every request. */
internal fun opensBrowser(proxy: NetworkProxy?): Boolean = proxy != NetworkProxy.Blocked

// An IPv6 address needs brackets before the port
private fun hostOf(host: String) = if (':' in host && !host.startsWith("[")) "[$host]" else host

/** Whether the certificate with [sha256] is one the user trusts for [host]. */
internal fun isTrustedCertificate(
    host: String,
    sha256: String,
    trusted: List<TrustedCertificate>,
): Boolean = trusted.any {
    it.host.equals(host, ignoreCase = true) &&
        it.certificate.sha256.equals(sha256, ignoreCase = true)
}

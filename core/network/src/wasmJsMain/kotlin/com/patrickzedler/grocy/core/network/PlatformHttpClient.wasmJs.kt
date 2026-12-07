package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.network.NetworkProxy
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.js.Js
import io.ktor.client.fetch.RequestInit
import kotlin.js.Promise
import org.w3c.fetch.Response

// fetch() always goes through the browser's proxy settings, a page cannot choose another; the
// browser asks for the local network itself and handles every certificate
@OptIn(ExperimentalWasmJsInterop::class)
internal actual fun platformHttpClient(
    proxy: suspend () -> NetworkProxy,
    localNetwork: LocalNetworkGate?,
    tls: TlsOptions?,
    config: HttpClientConfig<*>.() -> Unit,
): HttpClient = HttpClient(Js) {
    engine {
        // The browser follows redirects itself, past Ktor's guard; one with the API key in its
        // query stops at the redirect, which GrocyApi reports
        fetch = { url, init ->
            if (init != null && carriesApiKey(url)) init.redirect = "manual".toJsString()
            globalFetch(url, init)
        }
    }
    config()
}

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(url, init) => fetch(url, init)")
private external fun globalFetch(url: String, init: RequestInit?): Promise<Response>

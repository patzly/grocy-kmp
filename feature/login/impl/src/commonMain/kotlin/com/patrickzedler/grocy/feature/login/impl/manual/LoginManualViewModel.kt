package com.patrickzedler.grocy.feature.login.impl.manual

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.data.util.MINIMUM_LOADING_DURATION
import com.patrickzedler.grocy.core.data.util.withMinimumDuration
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.network.RequestHeaderError
import com.patrickzedler.grocy.core.network.RequestHeaders
import com.patrickzedler.grocy.core.network.ServerUrl
import com.patrickzedler.grocy.core.network.areRequestHeadersSupported
import com.patrickzedler.grocy.core.network.isHomeAssistantIngressSupported
import com.patrickzedler.grocy.core.ui.isBrowserLoginSupported as platformHasBrowserLogin
import com.patrickzedler.grocy.feature.login.impl.LoginError
import com.patrickzedler.grocy.feature.login.impl.toLoginError
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/** A header for a proxy in front of Grocy, as the user types it. */
internal class HeaderInput {
    val name = TextFieldState()
    val value = TextFieldState()
}

/** The cookies of a login on the proxy's page in the browser, for the Grocy address [address]. */
internal data class BrowserLogin(val address: String, val cookies: String)

/**
 * [isHomeAssistantSupported] is false in browsers, which cannot use ingress; the screen then
 * explains the alternative instead of offering a login that cannot work. Neither can they send
 * headers for a proxy ([areHeadersSupported]) or log in to it in a browser of the app
 * ([isBrowserLoginSupported]).
 */
internal class LoginManualViewModel(
    private val authRepository: AuthRepository,
    val isHomeAssistantSupported: Boolean = isHomeAssistantIngressSupported,
    val areHeadersSupported: Boolean = areRequestHeadersSupported,
    val isBrowserLoginSupported: Boolean = platformHasBrowserLogin,
) : ViewModel() {

    val grocyUrl = TextFieldState()
    val homeAssistantUrl = TextFieldState()
    val homeAssistantToken = TextFieldState()
    val addonSlug = TextFieldState(ServerConnection.HomeAssistant.DEFAULT_ADDON_SLUG)

    // Needed in both modes, so switching keeps it
    val apiKey = TextFieldState()

    /** Headers for a proxy in front of Grocy, sent with every request to it. */
    val headers = mutableStateListOf<HeaderInput>()

    /** The Grocy address whose proxy's login page is open in the browser, null while closed. */
    var browserLoginAddress by mutableStateOf<String?>(null)
        private set

    // Kept with the address it was made for, another one has another proxy
    private var browserLogin by mutableStateOf<BrowserLogin?>(null)

    /** Whether the proxy of the current address got a login in the browser. */
    val hasBrowserLogin: Boolean by derivedStateOf { proxyCookies != null }

    private val proxyCookies: String? by derivedStateOf {
        browserLogin?.takeIf { it.address == grocyAddress }?.cookies
    }

    var serverType by mutableStateOf(ServerType.GROCY)
        private set

    var scheme by mutableStateOf(ServerUrl.Scheme.Https)
        private set

    var isLoggingIn by mutableStateOf(false)
        private set

    var error by mutableStateOf<LoginError?>(null)
        private set

    /** Base URL of the Grocy server, null while the input is no usable address. */
    val normalizedGrocyUrl: String? by derivedStateOf {
        ServerUrl.normalize(grocyUrl.text.toString(), scheme)
    }

    /**
     * The Grocy address without a login written into it, which is sent as Basic auth header
     * instead, and that header; only where headers can be sent.
     */
    private val grocyAddressAndLogin: Pair<String, String?>? by derivedStateOf {
        normalizedGrocyUrl?.let { url ->
            if (areHeadersSupported) RequestHeaders.splitLogin(url) else url to null
        }
    }

    /** The Grocy address to open pages of, without a login written into it. */
    val grocyAddress: String? get() = grocyAddressAndLogin?.first

    /**
     * Why each of [headers] cannot be sent, null where it can or is still empty. A login in the
     * address counts as an `Authorization` header before them.
     */
    val headerErrors: List<RequestHeaderError?> by derivedStateOf {
        val names = mutableListOf<String>()
        if (grocyAddressAndLogin?.second != null) names += RequestHeaders.AUTHORIZATION
        if (proxyCookies != null) names += RequestHeaders.COOKIE
        headers.map { header ->
            val name = header.name.text.trim().toString()
            val value = header.value.text.trim().toString()
            if (name.isEmpty() && value.isEmpty()) {
                null
            } else {
                RequestHeaders.errorOf(name, value, names).also { names += name }
            }
        }
    }

    /** Base URL of Home Assistant, null while the input is no usable address. */
    val normalizedHomeAssistantUrl: String? by derivedStateOf {
        ServerUrl.normalize(homeAssistantUrl.text.toString(), scheme)
    }

    val canConnect: Boolean by derivedStateOf {
        !isLoggingIn && connection() != null
    }

    fun selectServerType(type: ServerType) {
        serverType = type
        error = null
    }

    fun selectScheme(newScheme: ServerUrl.Scheme) {
        scheme = newScheme
        error = null
    }

    fun addHeader() {
        headers += HeaderInput()
    }

    fun removeHeader(header: HeaderInput) {
        headers -= header
    }

    /** Opens the login page of the proxy in front of the Grocy address in the browser. */
    fun openBrowserLogin() {
        browserLoginAddress = grocyAddress ?: return
        error = null
    }

    fun closeBrowserLogin() {
        browserLoginAddress = null
    }

    /**
     * The browser shows a page of the server with [cookies]: once they get requests past the
     * proxy, the login is done and the browser closes. Before, e.g. on the proxy's own login
     * page, it stays open.
     */
    fun onBrowserPage(cookies: String) {
        val address = browserLoginAddress ?: return
        val candidate = ServerConnection.ApiKey(
            serverUrl = address,
            apiKey = apiKey.text.toString().trim(),
            headers = typedHeaders(grocyAddressAndLogin?.second),
            proxyCookies = cookies,
        )
        if (!RequestHeaders.areValid(candidate.headers, cookies)) return
        viewModelScope.launch {
            if (authRepository.passesProxy(candidate) && browserLoginAddress == address) {
                browserLogin = BrowserLogin(address, cookies)
                browserLoginAddress = null
            }
        }
    }

    fun removeBrowserLogin() {
        browserLogin = null
    }

    fun connect() {
        if (isLoggingIn) return
        val connection = connection() ?: return

        isLoggingIn = true
        error = null
        viewModelScope.launch {
            try {
                val user = withMinimumDuration(MINIMUM_LOADING_DURATION) {
                    authRepository.verify(connection)
                }
                // Saving switches the app to the start screen, see GrocyApp
                authRepository.saveLogin(connection, user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                isLoggingIn = false
                error = e.toLoginError()
            }
        }
    }

    /** The headers as typed, after the `Authorization` of a [login] in the address. */
    private fun typedHeaders(login: String?): Map<String, String> = buildMap {
        login?.let { put(RequestHeaders.AUTHORIZATION, it) }
        headers
            .map { it.name.text.trim().toString() to it.value.text.trim().toString() }
            .filter { (name, value) -> name.isNotEmpty() || value.isNotEmpty() }
            .forEach { (name, value) -> put(name, value) }
    }

    /** The connection the input describes, null while it is incomplete. */
    private fun connection(): ServerConnection? {
        val key = apiKey.text.toString().trim().takeIf { it.isNotEmpty() } ?: return null
        return when (serverType) {
            ServerType.GROCY -> {
                val (address, login) = grocyAddressAndLogin ?: return null
                if (headerErrors.any { it != null }) return null
                ServerConnection.ApiKey(
                    serverUrl = address,
                    apiKey = key,
                    headers = typedHeaders(login),
                    proxyCookies = proxyCookies,
                )
            }

            ServerType.HOME_ASSISTANT -> {
                if (!isHomeAssistantSupported) return null
                ServerConnection.HomeAssistant(
                    serverUrl = normalizedHomeAssistantUrl ?: return null,
                    accessToken = homeAssistantToken.text.toString().trim()
                        .takeIf { it.isNotEmpty() } ?: return null,
                    apiKey = key,
                    addonSlug = addonSlug.text.toString().trim()
                        .takeIf { it.isNotEmpty() } ?: return null,
                )
            }
        }
    }
}

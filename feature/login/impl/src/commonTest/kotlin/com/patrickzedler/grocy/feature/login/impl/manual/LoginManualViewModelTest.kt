package com.patrickzedler.grocy.feature.login.impl.manual

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.network.RequestHeaderError
import com.patrickzedler.grocy.core.network.ServerUrl
import com.patrickzedler.grocy.core.testing.FakeCredentialStore
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.feature.login.impl.LoginError
import io.ktor.http.HttpStatusCode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class LoginManualViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val server = FakeGrocyServer(requestDispatcher = dispatcher)
    private val credentialStore = FakeCredentialStore()
    private lateinit var viewModel: LoginManualViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = viewModel()
    }

    private fun viewModel(
        isHomeAssistantSupported: Boolean = true,
        areHeadersSupported: Boolean = true,
    ) = LoginManualViewModel(
        authRepository = AuthRepository(credentialStore, server.api),
        isHomeAssistantSupported = isHomeAssistantSupported,
        areHeadersSupported = areHeadersSupported,
    )

    private fun addHeader(name: String, value: String) {
        viewModel.addHeader()
        viewModel.headers.last().name.setTextAndPlaceCursorAtEnd(name)
        viewModel.headers.last().value.setTextAndPlaceCursorAtEnd(value)
    }

    private fun enterHomeAssistantLogin(viewModel: LoginManualViewModel = this.viewModel) {
        viewModel.selectServerType(ServerType.HOME_ASSISTANT)
        viewModel.homeAssistantUrl.setTextAndPlaceCursorAtEnd("ha.example.com")
        viewModel.homeAssistantToken.setTextAndPlaceCursorAtEnd("ha-token")
        viewModel.apiKey.setTextAndPlaceCursorAtEnd("secret")
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun enterGrocyLogin(url: String = "grocy.example.com", apiKey: String = "secret") {
        viewModel.grocyUrl.setTextAndPlaceCursorAtEnd(url)
        viewModel.apiKey.setTextAndPlaceCursorAtEnd(apiKey)
    }

    @Test
    fun cannotConnectWithoutInput() {
        assertFalse(viewModel.canConnect)
    }

    @Test
    fun canConnectWithAddressAndApiKey() {
        enterGrocyLogin()

        assertTrue(viewModel.canConnect)
    }

    @Test
    fun cannotConnectWithInvalidAddressOrBlankKey() {
        enterGrocyLogin(url = "https://")
        assertFalse(viewModel.canConnect)

        enterGrocyLogin(apiKey = "   ")
        assertFalse(viewModel.canConnect)
    }

    @Test
    fun homeAssistantNeedsAddressTokenKeyAndSlug() {
        enterHomeAssistantLogin()
        assertTrue(viewModel.canConnect)

        viewModel.addonSlug.setTextAndPlaceCursorAtEnd(" ")
        assertFalse(viewModel.canConnect)

        viewModel.addonSlug.setTextAndPlaceCursorAtEnd("a0d7b954_grocy")
        viewModel.homeAssistantToken.setTextAndPlaceCursorAtEnd("")
        assertFalse(viewModel.canConnect)
    }

    @Test
    fun homeAssistantUsesGrocyAddonSlugByDefault() {
        assertEquals("a0d7b954_grocy", viewModel.addonSlug.text.toString())
    }

    @Test
    fun homeAssistantLoginStoresConnection() = runTest {
        enterHomeAssistantLogin()

        viewModel.connect()
        advanceUntilIdle()

        assertEquals(
            ServerConnection.HomeAssistant(
                serverUrl = "https://ha.example.com",
                accessToken = "ha-token",
                apiKey = "secret",
            ),
            credentialStore.connection.value,
        )
        assertTrue(
            server.requests.all {
                it.url.encodedPath.startsWith(FakeGrocyServer.INGRESS_PATH)
            },
        )
    }

    @Test
    fun rejectedHomeAssistantTokenShowsError() = runTest {
        server.ingressFailure = GrocyApiException.HomeAssistantTokenRejected()
        enterHomeAssistantLogin()

        viewModel.connect()
        advanceUntilIdle()

        assertEquals(LoginError.HomeAssistantTokenRejected, viewModel.error)
        assertNull(credentialStore.connection.value)
    }

    @Test
    fun homeAssistantCannotConnectWhereIngressIsUnsupported() = runTest {
        val browserViewModel = viewModel(isHomeAssistantSupported = false)
        enterHomeAssistantLogin(browserViewModel)

        browserViewModel.connect()
        advanceUntilIdle()

        assertFalse(browserViewModel.canConnect)
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun switchingTypeKeepsApiKey() {
        enterGrocyLogin()

        viewModel.selectServerType(ServerType.HOME_ASSISTANT)
        viewModel.selectServerType(ServerType.GROCY)

        assertEquals("secret", viewModel.apiKey.text.toString())
        assertTrue(viewModel.canConnect)
    }

    @Test
    fun selectedSchemeAppliesToAddressWithoutScheme() {
        enterGrocyLogin(url = "192.168.1.10:9283")

        viewModel.selectScheme(ServerUrl.Scheme.Http)

        assertEquals("http://192.168.1.10:9283", viewModel.normalizedGrocyUrl)
    }

    @Test
    fun connectStoresNormalizedAddressAndTrimmedKey() = runTest {
        enterGrocyLogin(url = " grocy.example.com/api/ ", apiKey = " secret ")

        viewModel.connect()
        assertTrue(viewModel.isLoggingIn)
        assertFalse(viewModel.canConnect)
        advanceUntilIdle()

        assertEquals(
            ServerConnection.ApiKey("https://grocy.example.com", "secret"),
            credentialStore.connection.value,
        )
        assertEquals("secret", server.requests.last().headers["GROCY-API-KEY"])
    }

    @Test
    fun headersForAProxyAreStoredAndSentWithTheLogin() = runTest {
        enterGrocyLogin()
        addHeader(" CF-Access-Client-Id ", " id.access ")
        addHeader("CF-Access-Client-Secret", "very-secret")

        viewModel.connect()
        advanceUntilIdle()

        val headers = mapOf(
            "CF-Access-Client-Id" to "id.access",
            "CF-Access-Client-Secret" to "very-secret",
        )
        assertEquals(
            ServerConnection.ApiKey("https://grocy.example.com", "secret", headers),
            credentialStore.connection.value,
        )
        assertEquals("very-secret", server.requests.last().headers["CF-Access-Client-Secret"])
    }

    @Test
    fun loginInTheAddressBecomesABasicAuthHeaderAndLeavesTheAddress() = runTest {
        enterGrocyLogin(url = "anna:p%40ss@grocy.example.com")

        viewModel.connect()
        advanceUntilIdle()

        assertEquals(
            ServerConnection.ApiKey(
                serverUrl = "https://grocy.example.com",
                apiKey = "secret",
                headers = mapOf("Authorization" to "Basic YW5uYTpwQHNz"),
            ),
            credentialStore.connection.value,
        )
        assertEquals("https://grocy.example.com", viewModel.grocyAddress)
    }

    @Test
    fun loginInTheAddressStaysWhereHeadersCannotBeSent() {
        viewModel = viewModel(areHeadersSupported = false)

        enterGrocyLogin(url = "anna:pass@grocy.example.com")

        assertEquals("https://anna:pass@grocy.example.com", viewModel.grocyAddress)
    }

    @Test
    fun invalidHeaderNamesItsReasonAndBlocksTheLogin() {
        enterGrocyLogin()

        addHeader("Client Id", "x")

        assertEquals(listOf(RequestHeaderError.InvalidName), viewModel.headerErrors)
        assertFalse(viewModel.canConnect)
    }

    @Test
    fun authorizationHeaderNextToALoginInTheAddressIsADuplicate() {
        enterGrocyLogin(url = "anna:pass@grocy.example.com")

        addHeader("authorization", "Bearer x")

        assertEquals(listOf(RequestHeaderError.Duplicate), viewModel.headerErrors)
    }

    @Test
    fun cookiesThatGetPastTheProxyFinishTheBrowserLoginAndGoWithTheLogin() = runTest {
        enterGrocyLogin()
        viewModel.openBrowserLogin()
        assertEquals("https://grocy.example.com", viewModel.browserLoginAddress)

        viewModel.onBrowserPage("authelia_session=abc")
        advanceUntilIdle()
        viewModel.connect()
        advanceUntilIdle()

        assertNull(viewModel.browserLoginAddress)
        assertTrue(viewModel.hasBrowserLogin)
        assertEquals(
            ServerConnection.ApiKey(
                serverUrl = "https://grocy.example.com",
                apiKey = "secret",
                proxyCookies = "authelia_session=abc",
            ),
            credentialStore.connection.value,
        )
        assertEquals("authelia_session=abc", server.requests.last().headers["Cookie"])
    }

    @Test
    fun cookiesTheProxyStillRejectsKeepTheBrowserOpen() = runTest {
        server.respond(FakeGrocyServer.SYSTEM_INFO_PATH, status = HttpStatusCode.Unauthorized)
        enterGrocyLogin()
        viewModel.openBrowserLogin()

        viewModel.onBrowserPage("authelia_session=not-yet")
        advanceUntilIdle()

        assertEquals("https://grocy.example.com", viewModel.browserLoginAddress)
        assertFalse(viewModel.hasBrowserLogin)
    }

    @Test
    fun theBrowserLoginOfAnotherAddressIsNotSent() = runTest {
        enterGrocyLogin()
        viewModel.openBrowserLogin()
        viewModel.onBrowserPage("authelia_session=abc")
        advanceUntilIdle()

        viewModel.grocyUrl.setTextAndPlaceCursorAtEnd("other.example.com")
        viewModel.connect()
        advanceUntilIdle()

        assertFalse(viewModel.hasBrowserLogin)
        assertEquals(
            ServerConnection.ApiKey("https://other.example.com", "secret"),
            credentialStore.connection.value,
        )
    }

    @Test
    fun aCookieHeaderNextToABrowserLoginIsADuplicate() = runTest {
        enterGrocyLogin()
        viewModel.openBrowserLogin()
        viewModel.onBrowserPage("authelia_session=abc")
        advanceUntilIdle()

        addHeader("Cookie", "other=1")

        assertEquals(listOf(RequestHeaderError.Duplicate), viewModel.headerErrors)
    }

    @Test
    fun emptyHeaderIsIgnoredAndRemovingOneAllowsTheLoginAgain() = runTest {
        enterGrocyLogin()
        viewModel.addHeader()
        addHeader("Host", "other.example")
        assertFalse(viewModel.canConnect)

        viewModel.removeHeader(viewModel.headers.last())
        viewModel.connect()
        advanceUntilIdle()

        assertEquals(listOf<RequestHeaderError?>(null), viewModel.headerErrors)
        assertEquals(
            ServerConnection.ApiKey("https://grocy.example.com", "secret"),
            credentialStore.connection.value,
        )
    }

    @Test
    fun rejectedKeyShowsErrorAndAllowsRetry() = runTest {
        server.respond(FakeGrocyServer.USER_PATH, HttpStatusCode.Unauthorized)
        enterGrocyLogin()

        viewModel.connect()
        advanceUntilIdle()

        assertEquals(LoginError.Unauthorized, viewModel.error)
        assertFalse(viewModel.isLoggingIn)
        assertTrue(viewModel.canConnect)
        assertNull(credentialStore.connection.value)
    }

    @Test
    fun connectWithoutValidInputDoesNothing() = runTest {
        viewModel.connect()
        advanceUntilIdle()

        assertFalse(viewModel.isLoggingIn)
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun changingServerTypeOrSchemeClearsError() = runTest {
        server.unreachable = true
        enterGrocyLogin()
        viewModel.connect()
        advanceUntilIdle()
        assertEquals(LoginError.Unreachable, viewModel.error)

        viewModel.selectScheme(ServerUrl.Scheme.Http)
        assertNull(viewModel.error)

        viewModel.connect()
        advanceUntilIdle()
        viewModel.selectServerType(ServerType.HOME_ASSISTANT)
        assertNull(viewModel.error)
    }
}

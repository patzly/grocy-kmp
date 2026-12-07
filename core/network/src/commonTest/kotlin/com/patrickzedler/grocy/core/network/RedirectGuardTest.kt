package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.masterdata.Product
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class RedirectGuardTest {

    private val requests = mutableListOf<HttpRequestData>()

    private val client = createGrocyHttpClient(
        MockEngine { request ->
            requests += request
            when (request.url.host) {
                "grocy.example.com" if request.url.encodedPath.startsWith("/old") ->
                    redirect("/new/api/system/info")
                "grocy.example.com" if request.url.protocol.name == "http" ->
                    redirect("https://grocy.example.com/api/system/info")
                "grocy.example.com" if request.url.encodedPath == "/moved/api/system/info" ->
                    redirect("https://elsewhere.example.org/grocy/api/system/info?x=1")
                "grocy.example.com" if request.url.encodedPath.startsWith("/write") -> redirect(
                    location = "https://elsewhere.example.org/api/objects/products",
                    status = HttpStatusCode.TemporaryRedirect,
                )
                "grocy.example.com" if request.url.encodedPath == "/hidden/api/system/info" ->
                    respond("", HttpStatusCode(0, ""))
                "facts.example.com" -> redirect("https://world.facts.example.org/product")
                else -> respond(
                    content = """{"grocy_version":""" +
                        """{"Version":"4.7.1","ReleaseDate":"2026-09-04"}}""",
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        },
    )

    private val api = GrocyApi(
        httpClient = client,
        ingressSessionSource = { error("No ingress") },
        apiKeyAsQueryParameter = false,
    )

    private fun MockRequestHandleScope.redirect(
        location: String,
        status: HttpStatusCode = HttpStatusCode.Found,
    ): HttpResponseData = respond("", status, headersOf(HttpHeaders.Location, location))

    private fun connection(url: String) = ServerConnection.ApiKey(url, "secret-key")

    @Test
    fun redirectToAnotherHostStopsBeforeTheApiKeyLeaves() = runTest {
        val error = assertFailsWith<GrocyApiException.Redirected> {
            api.systemInfo(connection("https://grocy.example.com/moved"))
        }

        assertEquals("https://elsewhere.example.org/grocy", error.serverUrl)
        assertTrue(requests.none { it.url.host == "elsewhere.example.org" })
    }

    @Test
    fun redirectFromHttpToHttpsNamesTheSecureAddress() = runTest {
        val error = assertFailsWith<GrocyApiException.Redirected> {
            api.systemInfo(connection("http://grocy.example.com"))
        }

        assertEquals("https://grocy.example.com", error.serverUrl)
        assertEquals(1, requests.size)
    }

    @Test
    fun redirectWithinTheServerIsFollowedWithTheApiKey() = runTest {
        api.systemInfo(connection("https://grocy.example.com/old"))

        assertEquals("/new/api/system/info", requests.last().url.encodedPath)
        assertEquals("secret-key", requests.last().headers[GrocyApi.API_KEY_HEADER])
    }

    @Test
    fun redirectOfAWriteThatKtorDoesNotFollowNamesItsTarget() = runTest {
        val error = assertFailsWith<GrocyApiException.Redirected> {
            api.addProduct(connection("https://grocy.example.com/write"), Product(0, "Milk"))
        }

        assertEquals("https://elsewhere.example.org", error.serverUrl)
    }

    @Test
    fun redirectTheBrowserStoppedHasNoTarget() = runTest {
        val error = assertFailsWith<GrocyApiException.Redirected> {
            api.systemInfo(connection("https://grocy.example.com/hidden"))
        }

        assertNull(error.serverUrl)
    }

    @Test
    fun requestsWithoutSecretsFollowRedirectsToOtherHosts() = runTest {
        client.get("https://facts.example.com/product").bodyAsText()

        assertEquals("world.facts.example.org", requests.last().url.host)
    }

    @Test
    fun serverUrlIsWhatComesBeforeTheApiPath() {
        assertEquals(
            "https://example.org/grocy",
            serverUrlOf("https://example.org/grocy/api/system/info?GROCY-API-KEY=k#top"),
        )
        assertEquals("https://example.org", serverUrlOf("https://example.org/"))
    }

    @Test
    fun apiKeyInTheQueryIsRecognized() {
        assertTrue(carriesApiKey("https://example.org/api/stock?GROCY-API-KEY=k"))
        assertFalse(carriesApiKey("https://example.org/api/stock?query%5B%5D=a"))
    }
}

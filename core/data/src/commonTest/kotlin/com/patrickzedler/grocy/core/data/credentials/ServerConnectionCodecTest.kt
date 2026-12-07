package com.patrickzedler.grocy.core.data.credentials

import com.patrickzedler.grocy.core.model.ServerConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServerConnectionCodecTest {

    @Test
    fun apiKeyConnectionSurvivesRoundTrip() {
        val connection = ServerConnection.ApiKey("https://grocy.example.com", "secret")

        val encoded = ServerConnectionCodec.encode(connection)

        assertEquals(connection, ServerConnectionCodec.decode(encoded))
    }

    @Test
    fun headersOfAnApiKeyConnectionAreStored() {
        // Stored on devices, so this format must stay readable
        val literal = """{"type":"api_key","serverUrl":"https://grocy.example.com",""" +
            """"apiKey":"secret","headers":{"CF-Access-Client-Id":"id","X-B":"b"}}"""

        val decoded = ServerConnectionCodec.decode(literal)

        assertEquals(
            ServerConnection.ApiKey(
                serverUrl = "https://grocy.example.com",
                apiKey = "secret",
                headers = mapOf("CF-Access-Client-Id" to "id", "X-B" to "b"),
            ),
            decoded,
        )
        assertEquals(decoded, ServerConnectionCodec.decode(ServerConnectionCodec.encode(decoded!!)))
    }

    @Test
    fun cookiesOfABrowserLoginAreStored() {
        // Stored on devices, so this format must stay readable
        val literal = """{"type":"api_key","serverUrl":"https://grocy.example.com",""" +
            """"apiKey":"secret","proxyCookies":"authelia_session=abc"}"""

        val decoded = ServerConnectionCodec.decode(literal)

        assertEquals(
            ServerConnection.ApiKey(
                serverUrl = "https://grocy.example.com",
                apiKey = "secret",
                proxyCookies = "authelia_session=abc",
            ),
            decoded,
        )
        assertEquals(decoded, ServerConnectionCodec.decode(ServerConnectionCodec.encode(decoded!!)))
    }

    @Test
    fun headerValuesStayOutOfTheTextOfAConnection() {
        val connection = ServerConnection.ApiKey(
            serverUrl = "https://grocy.example.com",
            apiKey = "secret",
            headers = mapOf("CF-Access-Client-Secret" to "very-secret"),
        )

        val text = connection.toString()

        assertFalse("very-secret" in text)
        assertTrue("CF-Access-Client-Secret" in text)
    }

    @Test
    fun demoConnectionSurvivesRoundTrip() {
        val connection = ServerConnection.Demo()

        val encoded = ServerConnectionCodec.encode(connection)

        assertEquals(connection, ServerConnectionCodec.decode(encoded))
    }

    @Test
    fun readsDataWrittenByEarlierVersions() {
        // Stored on devices, so this format must stay readable
        assertEquals(
            ServerConnection.ApiKey("https://grocy.example.com", "secret"),
            ServerConnectionCodec.decode(
                """{"type":"api_key","serverUrl":"https://grocy.example.com","apiKey":"secret"}""",
            ),
        )
        assertEquals(ServerConnection.Demo(), ServerConnectionCodec.decode("""{"type":"demo"}"""))
        assertEquals(
            ServerConnection.HomeAssistant(
                serverUrl = "https://ha.example.com",
                accessToken = "token",
                apiKey = "secret",
            ),
            ServerConnectionCodec.decode(
                """{"type":"home_assistant","serverUrl":"https://ha.example.com",""" +
                    """"accessToken":"token","apiKey":"secret"}""",
            ),
        )
    }

    @Test
    fun homeAssistantConnectionSurvivesRoundTrip() {
        val connection = ServerConnection.HomeAssistant(
            serverUrl = "https://ha.example.com",
            accessToken = "token",
            apiKey = "secret",
            addonSlug = "local_grocy",
        )

        val encoded = ServerConnectionCodec.encode(connection)

        assertEquals(connection, ServerConnectionCodec.decode(encoded))
    }

    @Test
    fun ignoresFieldsAddedByLaterVersions() {
        assertEquals(
            ServerConnection.Demo(),
            ServerConnectionCodec.decode("""{"type":"demo","addedLater":true}"""),
        )
    }

    @Test
    fun unknownConnectionTypeIsNull() {
        assertNull(ServerConnectionCodec.decode("""{"type":"oauth","serverUrl":"https://g"}"""))
    }

    @Test
    fun missingFieldIsNull() {
        assertNull(ServerConnectionCodec.decode("""{"type":"api_key","serverUrl":"https://g"}"""))
    }

    @Test
    fun malformedDataIsNull() {
        assertNull(ServerConnectionCodec.decode(""))
        assertNull(ServerConnectionCodec.decode("not json"))
        assertNull(ServerConnectionCodec.decode("""{"type":"api_key""""))
    }
}

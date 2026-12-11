package com.patrickzedler.grocy.core.restore.credentials

import com.patrickzedler.grocy.core.model.SavedSession
import com.patrickzedler.grocy.core.model.ServerConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class LoginBackupPayloadTest {

    @Test
    fun aBackupOfVersionOneStaysReadable() {
        val stored = """
            {"connection":{"type":"api_key","serverUrl":"https://grocy.example","apiKey":"key",
            "headers":{"Authorization":"Basic dXNlcjpwYXNz"}},
            "sessions":[{"connection":{"type":"demo"},"username":"demo"}]}
        """.trimIndent()

        val payload = LoginBackupPayload.decode(stored.encodeToByteArray())

        assertEquals(
            LoginBackupPayload(
                connection = ServerConnection.ApiKey(
                    serverUrl = "https://grocy.example",
                    apiKey = "key",
                    headers = mapOf("Authorization" to "Basic dXNlcjpwYXNz"),
                ),
                sessions = listOf(SavedSession(ServerConnection.Demo(), username = "demo")),
            ),
            payload,
        )
    }

    @Test
    fun whatIsEncodedIsDecodedAgain() {
        val payload = LoginBackupPayload(
            ServerConnection.HomeAssistant("https://ha.example", "token", "key"),
            listOf(SavedSession(ServerConnection.Demo())),
        )

        assertEquals(payload, LoginBackupPayload.decode(payload.encode()))
    }

    @Test
    fun unknownFieldsOfANewerVersionAreIgnored() {
        val stored = """{"connection":{"type":"demo"},"comesLater":1}"""

        val payload = LoginBackupPayload.decode(stored.encodeToByteArray())

        assertEquals(LoginBackupPayload(ServerConnection.Demo()), payload)
    }

    @Test
    fun unreadableDataIsNoBackup() {
        assertNull(LoginBackupPayload.decode("{}".encodeToByteArray()))
        assertNull(LoginBackupPayload.decode(byteArrayOf(-1, 0, 3)))
        assertNull(LoginBackupPayload.decode("""{"connection":{"type":"x"}}""".encodeToByteArray()))
    }

    @Test
    fun toStringKeepsTheSecretsOut() {
        val payload = LoginBackupPayload(
            ServerConnection.ApiKey("https://grocy.example", "secret-key"),
            listOf(SavedSession(ServerConnection.ApiKey("https://other.example", "other-key"))),
        )

        assertFalse("secret-key" in payload.toString())
        assertFalse("other-key" in payload.toString())
    }
}

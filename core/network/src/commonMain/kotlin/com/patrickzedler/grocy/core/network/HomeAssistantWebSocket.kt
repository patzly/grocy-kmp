package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.ServerConnection
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

// Slugs are inserted into a supervisor path, so nothing else may get through
private val ADDON_SLUG_REGEX = Regex("^[a-z0-9_]+$")

// A different shape could point the API key to another path or host ("//other.host")
private val INGRESS_PATH_REGEX = Regex("^(/api/hassio_ingress/[A-Za-z0-9_-]+)(/.*)?$")

/** Text messages of one WebSocket connection, abstracted so the protocol can be tested. */
internal interface WebSocketMessages {
    suspend fun send(text: String)

    suspend fun receive(): String
}

/**
 * Creates an ingress session the way the Home Assistant frontend does: through the WebSocket
 * API, because the REST proxy does not allow the supervisor's ingress endpoints.
 */
internal class WebSocketIngressSessionSource(
    private val httpClient: HttpClient,
) : IngressSessionSource {

    override suspend fun createSession(
        connection: ServerConnection.HomeAssistant,
    ): IngressSession {
        val session = try {
            httpClient.webSocketSession(webSocketUrl(connection.serverUrl))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw connectionFailure(e)
        }
        val messages = object : WebSocketMessages {
            override suspend fun send(text: String) = session.send(Frame.Text(text))

            override suspend fun receive(): String {
                while (true) {
                    val frame = session.incoming.receive()
                    if (frame is Frame.Text) return frame.readText()
                }
            }
        }
        return try {
            withTimeout(HANDSHAKE_TIMEOUT) {
                IngressSessionHandshake(messages).run(connection)
            }
        } catch (e: TimeoutCancellationException) {
            throw connectionFailure(e)
        } finally {
            session.close()
        }
    }

    private companion object {
        val HANDSHAKE_TIMEOUT = 15.seconds
    }
}

/** "https://ha.example.com" -> "wss://ha.example.com/api/websocket" */
internal fun webSocketUrl(serverUrl: String): String =
    serverUrl.replaceFirst(Regex("^http"), "ws") + "/api/websocket"

/** The message exchange that turns an access token into an [IngressSession]. */
internal class IngressSessionHandshake(
    private val messages: WebSocketMessages,
) {
    private var nextId = 1

    suspend fun run(connection: ServerConnection.HomeAssistant): IngressSession {
        if (!ADDON_SLUG_REGEX.matches(connection.addonSlug)) {
            throw GrocyApiException.AddonNotFound()
        }
        authenticate(connection.accessToken)

        val slug = connection.addonSlug
        val url = try {
            ingressUrl(slug)
        } catch (e: CommandError) {
            throw if (e.isUnauthorized) {
                GrocyApiException.HomeAssistantForbidden(e)
            } else {
                GrocyApiException.AddonNotFound(e)
            }
        }
        // Without the add-on's own start page, which may follow the path
        val ingressPath = url?.let { INGRESS_PATH_REGEX.matchEntire(it) }?.groupValues?.get(1)
            ?: throw GrocyApiException.AddonNotFound()

        val session = try {
            createSession(slug)
        } catch (e: CommandError) {
            throw if (e.isUnauthorized) {
                GrocyApiException.HomeAssistantForbidden(e)
            } else {
                GrocyApiException.NotHomeAssistant(e)
            }
        }
        val sessionId = session.text("session")
            ?: throw GrocyApiException.NotHomeAssistant()

        return IngressSession(ingressPath = ingressPath, sessionId = sessionId)
    }

    private suspend fun authenticate(accessToken: String) {
        if (receiveMessage().type != "auth_required") throw GrocyApiException.NotHomeAssistant()
        messages.send(
            buildJsonObject {
                put("type", "auth")
                put("access_token", accessToken)
            }.toString(),
        )
        when (receiveMessage().type) {
            "auth_ok" -> Unit
            "auth_invalid" -> throw GrocyApiException.HomeAssistantTokenRejected()
            else -> throw GrocyApiException.NotHomeAssistant()
        }
    }

    /** Home Assistant before 2026.11 has no ingress commands, only the supervisor's API. */
    private var hasIngressCommands = true

    private suspend fun ingressUrl(slug: String): String? {
        try {
            return command("supervisor/ingress/info", "slug" to slug).text("ingress_url")
        } catch (e: CommandError) {
            if (!e.isUnknownCommand) throw e
            hasIngressCommands = false
        }
        return supervisorApi(endpoint = "/addons/$slug/info", method = "get").text("ingress_entry")
    }

    private suspend fun createSession(slug: String): JsonObject? = if (hasIngressCommands) {
        command("supervisor/ingress/session", "slug" to slug)
    } else {
        supervisorApi(endpoint = "/ingress/session", method = "post")
    }

    private fun JsonObject?.text(key: String): String? =
        this?.get(key)?.jsonPrimitive?.contentOrNull

    /** Calls a supervisor endpoint, which only administrators may since Home Assistant 2026.12. */
    private suspend fun supervisorApi(endpoint: String, method: String): JsonObject? =
        command("supervisor/api", "endpoint" to endpoint, "method" to method)

    /** Sends a command to Home Assistant and returns its result object. */
    private suspend fun command(type: String, vararg arguments: Pair<String, String>): JsonObject? {
        val id = nextId++
        messages.send(
            buildJsonObject {
                put("id", id)
                put("type", type)
                arguments.forEach { (key, value) -> put(key, value) }
            }.toString(),
        )
        while (true) {
            val message = receiveMessage()
            if (message.type != "result" || message.json["id"]?.jsonPrimitive?.intOrNull != id) {
                continue
            }
            val success = message.json["success"]?.jsonPrimitive?.contentOrNull == "true"
            if (!success) throw CommandError(message.json["error"] as? JsonObject)
            return message.json["result"] as? JsonObject
        }
    }

    private suspend fun receiveMessage(): Message {
        val json = try {
            GrocyJson.parseToJsonElement(messages.receive()).jsonObject
        } catch (e: IllegalArgumentException) {
            throw GrocyApiException.NotHomeAssistant(e)
        }
        return Message(json)
    }

    private class Message(val json: JsonObject) {
        val type: String? = json["type"]?.jsonPrimitive?.contentOrNull
    }

    private class CommandError(error: JsonObject?) : Exception(error.toString()) {
        private val code = error?.get("code")?.jsonPrimitive?.contentOrNull
        val isUnauthorized = code == "unauthorized"
        val isUnknownCommand = code == "unknown_command"
    }
}

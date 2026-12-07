package com.patrickzedler.grocy.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * How the app talks to a Grocy server. Serializable so the credential store can persist it.
 */
@Serializable
sealed interface ServerConnection {

    /** Base URL of the Grocy instance, without trailing slash and without "/api". */
    val serverUrl: String

    /** Public demo instance, which runs without authentication. */
    @Serializable
    @SerialName("demo")
    data class Demo(
        override val serverUrl: String = DEFAULT_URL,
    ) : ServerConnection {
        companion object {
            const val DEFAULT_URL = "https://en.demo.grocy.info"
        }
    }

    /**
     * Grocy reached with an API key. [headers] go with every request to the server, for a proxy
     * in front of it that asks for a login of its own (Basic auth, Cloudflare Access, ...).
     * [proxyCookies] are those of a login on the proxy's page in the browser (Authelia,
     * Authentik, ...), sent as `Cookie` header, null without one.
     */
    @Serializable
    @SerialName("api_key")
    data class ApiKey(
        override val serverUrl: String,
        val apiKey: String,
        val headers: Map<String, String> = emptyMap(),
        val proxyCookies: String? = null,
    ) : ServerConnection {
        // Keeps the key, the header values and the cookies out of logs and crash reports
        override fun toString(): String =
            "ApiKey(serverUrl=$serverUrl, apiKey=***, headers=${headers.keys}" +
                (if (proxyCookies != null) ", proxyCookies=***)" else ")")
    }

    /**
     * Grocy add-on reached through Home Assistant ingress, so no port has to be opened.
     *
     * [serverUrl] is the Home Assistant base URL; the ingress path of the add-on with [addonSlug]
     * is looked up with [accessToken] (a long-lived access token) when a session starts.
     */
    @Serializable
    @SerialName("home_assistant")
    data class HomeAssistant(
        override val serverUrl: String,
        val accessToken: String,
        val apiKey: String,
        val addonSlug: String = DEFAULT_ADDON_SLUG,
    ) : ServerConnection {

        // Keeps the secrets out of logs and crash reports
        override fun toString(): String =
            "HomeAssistant(serverUrl=$serverUrl, accessToken=***, apiKey=***, addonSlug=$addonSlug)"

        companion object {
            /** Slug of the community Grocy add-on (hassio-addons repository). */
            const val DEFAULT_ADDON_SLUG = "a0d7b954_grocy"
        }
    }
}

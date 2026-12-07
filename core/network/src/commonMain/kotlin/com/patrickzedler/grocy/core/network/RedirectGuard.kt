package com.patrickzedler.grocy.core.network

import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.Url
import io.ktor.util.AttributeKey

/** The origin a request's secrets (API key, ingress cookie) belong to, set by [GrocyApi]. */
internal val SecretsOrigin = AttributeKey<String>("GrocySecretsOrigin")

/**
 * Ktor follows a redirect with every header but `Authorization`, so the API key and the ingress
 * cookie would go to wherever a server points. A hop to another origin, also from HTTP to HTTPS
 * on the same host, ends in [GrocyApiException.Redirected] instead; redirects within the server
 * are still followed.
 */
internal val RedirectGuard = createClientPlugin("GrocyRedirectGuard") {
    on(Send) { request ->
        val origin = request.attributes.getOrNull(SecretsOrigin)
        val url = request.url.build()
        if (origin != null && originOf(url) != origin) {
            throw GrocyApiException.Redirected(serverUrlOf(url.toString()))
        }
        proceed(request)
    }
}

/** Scheme, host and port of [url], what browsers call its origin. */
internal fun originOf(url: Url): String = "${url.protocol.name}://${url.host}:${url.port}"

/**
 * The server address of an API request's [url]: everything before Grocy's `/api/` path, the
 * address a user enters at login.
 */
internal fun serverUrlOf(url: String): String {
    val withoutQuery = url.substringBefore('#').substringBefore('?')
    val api = withoutQuery.lastIndexOf("/api/")
    return if (api < 0) withoutQuery.trimEnd('/') else withoutQuery.substring(0, api)
}

/** Whether [url] carries the API key as query parameter, as requests of browsers do. */
internal fun carriesApiKey(url: String): Boolean =
    Url(url).parameters.contains(GrocyApi.API_KEY_HEADER)

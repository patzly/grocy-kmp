package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.network.ServerCertificate

/** Errors the UI can tell apart and explain to the user. */
sealed class GrocyApiException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    /** No connection, DNS failure, timeout, or blocked by the browser (mixed content, CORS). */
    class Unreachable(cause: Throwable) : GrocyApiException("Server is not reachable", cause)

    /** The server's [certificate] is not trusted, the user can decide to trust it. */
    class UntrustedCertificate(val certificate: ServerCertificate, cause: Throwable) :
        GrocyApiException("The server's certificate is not trusted", cause)

    /** HTTP 401: the API key is missing or invalid. */
    class Unauthorized : GrocyApiException("API key was rejected")

    /** The server answered, but not like Grocy does. */
    class NotGrocyServer(cause: Throwable? = null) :
        GrocyApiException("Response is not from a Grocy server", cause)

    /**
     * The server rejected the request; [serverMessage] is Grocy's explanation, e.g. a database
     * constraint, shown to the user as technical detail.
     */
    class HttpError(
        val statusCode: Int,
        val serverMessage: String? = null,
    ) : GrocyApiException("Unexpected HTTP status $statusCode")

    /**
     * The server redirects to another address, which the API key must not follow;
     * [serverUrl] is the address to use instead, null where the browser does not tell it.
     */
    class Redirected(val serverUrl: String?) :
        GrocyApiException("The server redirects to another address")

    /** The server runs Grocy [version], older than the app supports. */
    class UnsupportedVersion(val version: String) :
        GrocyApiException("Grocy $version is not supported")

    /** Home Assistant rejected the access token. */
    class HomeAssistantTokenRejected : GrocyApiException("Access token was rejected")

    /** The user of the access token may not open the add-on in Home Assistant. */
    class HomeAssistantForbidden(cause: Throwable? = null) :
        GrocyApiException("The Home Assistant user may not open the add-on", cause)

    /** Home Assistant has no add-on with the slug, or it does not support ingress. */
    class AddonNotFound(cause: Throwable? = null) :
        GrocyApiException("Add-on was not found", cause)

    /** The address answered, but not like Home Assistant does. */
    class NotHomeAssistant(cause: Throwable? = null) :
        GrocyApiException("Response is not from Home Assistant", cause)
}

/** What a request that never got an answer failed with. */
internal fun connectionFailure(cause: Throwable): GrocyApiException =
    cause.untrustedCertificate()?.let { GrocyApiException.UntrustedCertificate(it, cause) }
        ?: GrocyApiException.Unreachable(cause)

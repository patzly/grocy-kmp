package com.patrickzedler.grocy.core.network

import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import kotlin.io.encoding.Base64

/** Why a header for a proxy in front of the server cannot be sent. */
enum class RequestHeaderError {
    /** The name is no HTTP token, e.g. it has a space or a colon. */
    InvalidName,

    /** The value is empty or has characters other than visible ASCII, spaces and tabs. */
    InvalidValue,

    /** The app or the HTTP client sets this header itself. */
    Reserved,

    /** Another header has this name already. */
    Duplicate,
}

/** Headers for a proxy in front of the server, checked before they are stored or sent. */
object RequestHeaders {

    /** The header of a Basic auth login. */
    const val AUTHORIZATION = "Authorization"

    /** The header of the cookies of a login on the proxy's page in the browser. */
    const val COOKIE = "Cookie"

    /**
     * Why the header [name]: [value] cannot be sent, null if it can. [otherNames] are the names
     * of the headers before it.
     */
    fun errorOf(
        name: String,
        value: String,
        otherNames: Collection<String>,
    ): RequestHeaderError? =
        when {
            !TOKEN.matches(name) -> RequestHeaderError.InvalidName
            name.lowercase() in RESERVED -> RequestHeaderError.Reserved
            otherNames.any { it.equals(name, ignoreCase = true) } -> RequestHeaderError.Duplicate
            value.isBlank() || value.any { it != '\t' && it !in ' '..'~' } ->
                RequestHeaderError.InvalidValue

            else -> null
        }

    /**
     * Whether all [headers] and the [proxyCookies] of a browser login, sent after them as
     * `Cookie` header, can be sent, e.g. those of a login from the phone.
     */
    fun areValid(headers: Map<String, String>, proxyCookies: String? = null): Boolean {
        val names = mutableListOf<String>()
        val all = headers.toList() + listOfNotNull(proxyCookies?.let { COOKIE to it })
        return all.all { (name, value) ->
            (errorOf(name, value, names) == null).also { names += name }
        }
    }

    /** The value of an `Authorization` header that logs in as [user] with [password]. */
    fun basicAuthorization(user: String, password: String): String =
        "Basic " + Base64.encode("$user:$password".encodeToByteArray())

    /**
     * Splits a login written into the address (`https://user:password@host`) off [serverUrl].
     * HTTP clients do not send it themselves, and the address is shown and used in links, where
     * a password must not appear. Returns the address without it and the `Authorization` value,
     * null if it has none.
     */
    fun splitLogin(serverUrl: String): Pair<String, String?> {
        val url = try {
            Url(serverUrl)
        } catch (_: IllegalArgumentException) {
            return serverUrl to null
        }
        val user = url.user ?: return serverUrl to null
        if (user.isEmpty() && url.password.isNullOrEmpty()) return serverUrl to null
        // After the last "@" of the authority, like ServerUrl.normalize reads the host
        val rest = serverUrl.substringAfter("://")
        val authorityEnd = rest.indexOfFirst { it == '/' || it == '?' || it == '#' }
            .takeIf { it >= 0 } ?: rest.length
        val hostAndPath = rest.substring(rest.lastIndexOf('@', authorityEnd - 1) + 1)
        val address = serverUrl.substringBefore("://") + "://" + hostAndPath
        return address to basicAuthorization(user, url.password.orEmpty())
    }

    // The characters RFC 9110 allows in a header name
    private val TOKEN = Regex("^[!#$%&'*+.^_`|~0-9A-Za-z-]+$")

    // Set by the app or the HTTP client; another value would break requests or the API key
    private val RESERVED = setOf(
        GrocyApi.API_KEY_HEADER.lowercase(),
        HttpHeaders.Host.lowercase(),
        HttpHeaders.ContentLength.lowercase(),
        HttpHeaders.ContentType.lowercase(),
        HttpHeaders.TransferEncoding.lowercase(),
        HttpHeaders.Connection.lowercase(),
        HttpHeaders.Upgrade.lowercase(),
        HttpHeaders.TE.lowercase(),
        HttpHeaders.Expect.lowercase(),
        HttpHeaders.AcceptEncoding.lowercase(),
        "keep-alive",
        "proxy-connection",
    )
}

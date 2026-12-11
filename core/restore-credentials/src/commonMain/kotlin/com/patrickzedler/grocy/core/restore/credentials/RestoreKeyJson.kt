package com.patrickzedler.grocy.core.restore.credentials

import kotlin.io.encoding.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The WebAuthn JSON of Credential Manager's restore key. No server checks its signatures, the key
 * only carries the user id, so the challenges are random bytes of the app.
 */
internal object RestoreKeyJson {

    /** Only a name: Play services check no Digital Asset Links for restore keys. */
    const val RP_ID = "patrickzedler.com"

    private const val NAME = "Grocy"

    // ECDSA with SHA-256, the algorithm every authenticator supports
    private const val ES256 = -7

    private val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    // WebAuthn encodes without padding, a response with it is read as well
    private val base64UrlLenient = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

    /** The `PublicKeyCredentialCreationOptions` of a key whose user id is [userId]. */
    fun creationOptions(userId: ByteArray, challenge: ByteArray): String = buildJsonObject {
        put("challenge", base64Url.encode(challenge))
        putJsonObject("rp") {
            put("name", NAME)
            put("id", RP_ID)
        }
        putJsonObject("user") {
            put("id", base64Url.encode(userId))
            put("name", NAME)
            put("displayName", NAME)
        }
        putJsonArray("pubKeyCredParams") {
            addJsonObject {
                put("type", "public-key")
                put("alg", ES256)
            }
        }
        put("attestation", "none")
        put("excludeCredentials", JsonArray(emptyList()))
        putJsonObject("authenticatorSelection") {
            put("requireResidentKey", true)
            put("residentKey", "required")
            put("userVerification", "required")
        }
    }.toString()

    /** The `PublicKeyCredentialRequestOptions` that get the key back. */
    fun requestOptions(challenge: ByteArray): String = buildJsonObject {
        put("challenge", base64Url.encode(challenge))
        put("allowCredentials", JsonArray(emptyList()))
        put("rpId", RP_ID)
        // Restoring happens without the user, there is nobody to verify
        put("userVerification", "discouraged")
    }.toString()

    /** The user id in the `authenticationResponseJson` of the key, null if there is none. */
    fun userHandleOf(responseJson: String): ByteArray? = try {
        val response = Json.parseToJsonElement(responseJson).jsonObject["response"] as? JsonObject
        val userHandle = response?.get("userHandle") as? JsonPrimitive
        userHandle?.takeIf { it.isString }?.content
            ?.takeIf { it.isNotEmpty() }
            ?.let(base64UrlLenient::decode)
    } catch (_: IllegalArgumentException) {
        // Not JSON, no object or no Base64: kotlinx.serialization's errors extend this one
        null
    }
}

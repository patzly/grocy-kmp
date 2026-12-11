package com.patrickzedler.grocy.core.restore.credentials

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class RestoreKeyJsonTest {

    private val userId = ByteArray(32) { it.toByte() }

    @Test
    fun creationOptionsCarryTheUserIdUnpadded() {
        val json = Json.parseToJsonElement(RestoreKeyJson.creationOptions(userId, ByteArray(32)))

        val user = json.jsonObject.getValue("user").jsonObject
        assertEquals(
            "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8",
            user.getValue("id").jsonPrimitive.content,
        )
    }

    @Test
    fun creationOptionsNameOurRelyingPartyAndEs256() {
        val json = Json.parseToJsonElement(RestoreKeyJson.creationOptions(userId, ByteArray(32)))
            .jsonObject

        assertEquals(
            "patrickzedler.com",
            json.getValue("rp").jsonObject.getValue("id").jsonPrimitive.content,
        )
        val algorithm = json.getValue("pubKeyCredParams").jsonArray.single().jsonObject
        assertEquals(-7, algorithm.getValue("alg").jsonPrimitive.int)
    }

    @Test
    fun requestOptionsAskForOurRelyingParty() {
        val challenge = ByteArray(32) { 1 }

        val json = Json.parseToJsonElement(RestoreKeyJson.requestOptions(challenge)).jsonObject

        assertEquals("patrickzedler.com", json.getValue("rpId").jsonPrimitive.content)
        assertEquals(
            Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(challenge),
            json.getValue("challenge").jsonPrimitive.content,
        )
    }

    @Test
    fun userHandleIsReadFromAResponseOfPlayServices() {
        // As Play services 26.48 answered on a restored device
        val response = """
            {"id":"zmwVBQiKum9lo4949lvstAAxG3-l41SvtOYS7Pwyc0Q",
            "rawId":"zmwVBQiKum9lo4949lvstAAxG3-l41SvtOYS7Pwyc0Q","type":"public-key",
            "authenticatorAttachment":"platform",
            "response":{"clientDataJSON":"eyJ0eXBlIjoid2ViYXV0aG4uZ2V0In0",
            "authenticatorData":"ya3Pr0pLLVj0i1K6e_t7jAPwckPTa4s2bsitEIEoNvoJAAAAAA",
            "signature":"MEYCIQCSlifZVHBBT0oAcTJ_4TUVPt4",
            "userHandle":"Uql66mK5vmxxxYvaDnS51b4e-bK_URr8-jkyNW5iv1E"},"clientExtensionResults":{}}
        """.trimIndent()

        val userHandle = RestoreKeyJson.userHandleOf(response)

        assertContentEquals(
            Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
                .decode("Uql66mK5vmxxxYvaDnS51b4e-bK_URr8-jkyNW5iv1E"),
            userHandle,
        )
    }

    @Test
    fun userHandleWithPaddingIsReadToo() {
        val response = """{"response":{"userHandle":"AQID"}}"""
        val padded = """{"response":{"userHandle":"AQI="}}"""

        assertContentEquals(byteArrayOf(1, 2, 3), RestoreKeyJson.userHandleOf(response))
        assertContentEquals(byteArrayOf(1, 2), RestoreKeyJson.userHandleOf(padded))
    }

    @Test
    fun responseWithoutUserHandleHasNone() {
        assertNull(RestoreKeyJson.userHandleOf("""{"response":{}}"""))
        assertNull(RestoreKeyJson.userHandleOf("""{"response":{"userHandle":""}}"""))
        assertNull(RestoreKeyJson.userHandleOf("""{"response":{"userHandle":null}}"""))
    }

    @Test
    fun unreadableResponseHasNoUserHandle() {
        assertNull(RestoreKeyJson.userHandleOf("not json"))
        assertNull(RestoreKeyJson.userHandleOf("[]"))
        assertNull(RestoreKeyJson.userHandleOf("""{"response":{"userHandle":"%%%"}}"""))
    }
}

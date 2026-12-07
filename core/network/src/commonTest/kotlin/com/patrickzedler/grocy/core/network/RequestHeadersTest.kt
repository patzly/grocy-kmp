package com.patrickzedler.grocy.core.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RequestHeadersTest {

    @Test
    fun headersOfCommonAuthProxiesAreAccepted() {
        assertNull(RequestHeaders.errorOf("CF-Access-Client-Id", "abc.access", emptyList()))
        assertNull(RequestHeaders.errorOf("Authorization", "Basic dTpw", emptyList()))
        assertNull(RequestHeaders.errorOf("Cookie", "CF_Authorization=x; a=b", emptyList()))
    }

    @Test
    fun nameWithSpaceOrColonIsInvalid() {
        assertEquals(
            RequestHeaderError.InvalidName,
            RequestHeaders.errorOf("Client Id", "x", emptyList()),
        )
        assertEquals(
            RequestHeaderError.InvalidName,
            RequestHeaders.errorOf("Client-Id:", "x", emptyList()),
        )
        assertEquals(RequestHeaderError.InvalidName, RequestHeaders.errorOf("", "x", emptyList()))
    }

    @Test
    fun headersTheAppSetsItselfAreReserved() {
        assertEquals(
            RequestHeaderError.Reserved,
            RequestHeaders.errorOf("grocy-api-key", "other", emptyList()),
        )
        assertEquals(
            RequestHeaderError.Reserved,
            RequestHeaders.errorOf("Content-Length", "1", emptyList()),
        )
        assertEquals(RequestHeaderError.Reserved, RequestHeaders.errorOf("HOST", "a", emptyList()))
    }

    @Test
    fun sameNameTwiceIsADuplicateWhateverItsCase() {
        val error = RequestHeaders.errorOf("authorization", "Basic x", listOf("Authorization"))

        assertEquals(RequestHeaderError.Duplicate, error)
    }

    @Test
    fun emptyValueOrLineBreakOrNonAsciiIsInvalid() {
        listOf(" ", "a\r\nX-B: b", "ä").forEach { value ->
            assertEquals(
                RequestHeaderError.InvalidValue,
                RequestHeaders.errorOf("X-A", value, emptyList()),
            )
        }
    }

    @Test
    fun headersFromElsewhereAreCheckedAsAWhole() {
        assertTrue(RequestHeaders.areValid(mapOf("X-A" to "1", "X-B" to "2")))
        assertFalse(RequestHeaders.areValid(mapOf("X-A" to "1", "x-a" to "2")))
        assertFalse(RequestHeaders.areValid(mapOf("X-A" to "a\nb")))
    }

    @Test
    fun cookiesOfABrowserLoginAreCheckedAfterTheHeaders() {
        assertTrue(RequestHeaders.areValid(mapOf("X-A" to "1"), "authelia_session=abc"))
        assertFalse(RequestHeaders.areValid(mapOf("Cookie" to "a=1"), "authelia_session=abc"))
        assertFalse(RequestHeaders.areValid(emptyMap(), "a=1\nb=2"))
    }

    @Test
    fun basicAuthorizationEncodesUserAndPassword() {
        assertEquals(
            "Basic QWxhZGRpbjpvcGVuIHNlc2FtZQ==",
            RequestHeaders.basicAuthorization("Aladdin", "open sesame"),
        )
    }

    @Test
    fun loginInTheAddressIsSplitOffAsBasicAuthorization() {
        val (address, authorization) =
            RequestHeaders.splitLogin("https://anna:p%40ss@grocy.example.com:8443/grocy")

        assertEquals("https://grocy.example.com:8443/grocy", address)
        assertEquals(RequestHeaders.basicAuthorization("anna", "p@ss"), authorization)
    }

    @Test
    fun addressWithoutLoginStaysAsItIs() {
        val (address, authorization) = RequestHeaders.splitLogin("https://grocy.example.com/a@b")

        assertEquals("https://grocy.example.com/a@b", address)
        assertNull(authorization)
    }

    @Test
    fun userWithoutPasswordLogsInWithAnEmptyOne() {
        val (address, authorization) = RequestHeaders.splitLogin("http://anna@10.0.0.2")

        assertEquals("http://10.0.0.2", address)
        assertEquals(RequestHeaders.basicAuthorization("anna", ""), authorization)
    }
}

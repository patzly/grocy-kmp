package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.network.CertificateSettings
import java.io.IOException
import java.security.Provider
import javax.net.ssl.SSLContext
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import okhttp3.OkHttpClient
import okhttp3.Request
import org.conscrypt.Conscrypt

/** With the Conscrypt of newer Android versions, and Java's own TLS for a library without it. */
class PostQuantumTest {

    private val conscrypt = context("TLS", Conscrypt.newProvider())
    private val java = context("TLS", null)

    private fun context(protocol: String, provider: Provider?): SSLContext {
        val context = if (provider == null) {
            SSLContext.getInstance(protocol)
        } else {
            SSLContext.getInstance(protocol, provider)
        }
        return context.apply { init(null, null, null) }
    }

    @AfterTest
    fun tearDown() {
        System.clearProperty(PROPERTY)
    }

    private fun isOffered() = offersPostQuantum(PostQuantum.clientHello(conscrypt))

    @Test
    fun askingForItOffersItToTheServer() {
        System.setProperty(PROPERTY, "x25519,secp256r1")
        assertFalse(isOffered())

        PostQuantum.setEnabled(true)

        assertTrue(isOffered())
    }

    @Test
    fun switchingItOffLeavesTheChoiceToTheDevice() {
        PostQuantum.setEnabled(true)

        PostQuantum.setEnabled(false)

        assertNull(System.getProperty(PROPERTY))
    }

    @Test
    fun aDeviceThatOffersItOnlyWhenAskedLeavesTheChoice() {
        // Stands for Android 17, whose default has only the classical groups
        System.setProperty(PROPERTY, "x25519,secp256r1")

        assertEquals(PostQuantumSupport.OPTIONAL, PostQuantum.support(conscrypt))
    }

    @Test
    fun aDeviceThatOffersItByItselfIsRecognized() {
        assertEquals(PostQuantumSupport.DEFAULT, PostQuantum.support(conscrypt))
    }

    @Test
    fun aLibraryThatIgnoresTheQuestionDoesNotSupportIt() {
        assertEquals(PostQuantumSupport.UNSUPPORTED, PostQuantum.support(java))
    }

    @Test
    fun findingOutKeepsTheSetting() {
        PostQuantum.support(conscrypt)
        assertNull(System.getProperty(PROPERTY))

        PostQuantum.setEnabled(true)
        PostQuantum.support(conscrypt)
        assertTrue(isOffered())
    }

    @Test
    fun somethingElseThanAClientHelloOffersNothing() {
        assertFalse(offersPostQuantum(ByteArray(0)))
        assertFalse(offersPostQuantum(ByteArray(200) { -1 }))
        assertFalse(offersPostQuantum(PostQuantum.clientHello(conscrypt).copyOf(60)))
    }

    @Test
    fun requestsFollowTheSettingAndItsChange() {
        var settings = CertificateSettings(postQuantum = true)
        val options = TlsOptions(null, { settings }, {})
        val client = OkHttpClient.Builder().also { GrocyTls(options).applyTo(it) }
            // Answers in place of a server, after the app's own interceptor
            .addInterceptor { chain -> throw IOException(chain.request().url.host) }
            .build()
        fun request() = runCatching {
            client.newCall(Request.Builder().url("https://grocy.test").build()).execute()
        }

        request()
        assertTrue(isOffered())

        settings = CertificateSettings()
        options.notifyChanged()
        assertNull(System.getProperty(PROPERTY))
    }

    private companion object {
        const val PROPERTY = "jdk.tls.namedGroups"
    }
}

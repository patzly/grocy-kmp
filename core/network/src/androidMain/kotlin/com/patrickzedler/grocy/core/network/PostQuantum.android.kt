package com.patrickzedler.grocy.core.network

import java.nio.ByteBuffer
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual suspend fun postQuantumSupport(): PostQuantumSupport = withContext(Dispatchers.Default) {
    try {
        PostQuantum.support(SSLContext.getInstance("TLS").apply { init(null, null, null) })
    } catch (_: SSLException) {
        // A device that cannot even begin a handshake has no choice to offer
        PostQuantumSupport.UNSUPPORTED
    }
}

/**
 * Asks Conscrypt, Android's TLS library, for the hybrid key exchange X25519MLKEM768. It follows
 * the property at every handshake, from the version of Android 17 on; older ones ignore it. The
 * classical groups stay offered, so servers without it are reached as before.
 */
internal object PostQuantum {
    private const val PROPERTY = "jdk.tls.namedGroups"
    private const val GROUPS = "X25519MLKEM768,x25519,secp256r1,secp384r1"

    private val lock = Any()

    /** For every connection of the process made from now on. */
    fun setEnabled(enabled: Boolean) = synchronized(lock) {
        if (enabled) System.setProperty(PROPERTY, GROUPS) else System.clearProperty(PROPERTY)
        Unit
    }

    /** What the library of [context] offers as it is now, and when asked. */
    fun support(context: SSLContext): PostQuantumSupport = synchronized(lock) {
        val isEnabled = System.getProperty(PROPERTY) == GROUPS
        // Never switched off for the probe, a connection made meanwhile would go without
        if (!isEnabled && offersPostQuantum(clientHello(context))) {
            return PostQuantumSupport.DEFAULT
        }
        setEnabled(true)
        try {
            if (offersPostQuantum(clientHello(context))) {
                PostQuantumSupport.OPTIONAL
            } else {
                PostQuantumSupport.UNSUPPORTED
            }
        } finally {
            setEnabled(isEnabled)
        }
    }

    /** The first message a client of [context] would send, without any connection. */
    fun clientHello(context: SSLContext): ByteArray {
        val engine = context.createSSLEngine("localhost", 443).apply { useClientMode = true }
        val packet = ByteBuffer.allocate(engine.session.packetBufferSize)
        engine.beginHandshake()
        engine.wrap(ByteBuffer.allocate(0), packet)
        engine.closeOutbound()
        packet.flip()
        return ByteArray(packet.remaining()).also { packet.get(it) }
    }
}

private const val EXTENSION_SUPPORTED_GROUPS = 10
private const val GROUP_X25519_MLKEM768 = 0x11EC

// Record header, handshake header, version and random come before the session id
private const val SESSION_ID_OFFSET = 5 + 4 + 2 + 32

/** Whether the TLS record [clientHello] lists X25519MLKEM768 among its supported groups. */
internal fun offersPostQuantum(clientHello: ByteArray): Boolean = try {
    val hello = ByteBuffer.wrap(clientHello)
    hello.position(SESSION_ID_OFFSET)
    hello.skip(hello.get().toInt() and 0xFF)
    hello.skip(hello.unsignedShort())
    hello.skip(hello.get().toInt() and 0xFF)
    val end = hello.unsignedShort() + hello.position()
    var isOffered = false
    while (!isOffered && hello.position() < end) {
        val type = hello.unsignedShort()
        val next = hello.unsignedShort() + hello.position()
        if (type == EXTENSION_SUPPORTED_GROUPS) {
            val groups = hello.unsignedShort() / 2
            isOffered = (0 until groups).any { hello.unsignedShort() == GROUP_X25519_MLKEM768 }
        }
        hello.position(next)
    }
    isOffered
} catch (_: RuntimeException) {
    // Cut off or no ClientHello at all (buffer underflow, position out of range)
    false
}

private fun ByteBuffer.unsignedShort(): Int = short.toInt() and 0xFFFF

private fun ByteBuffer.skip(count: Int) {
    position(position() + count)
}

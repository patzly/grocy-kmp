package com.patrickzedler.grocy.core.network

/** What this device can do about a key exchange that withstands quantum computers. */
enum class PostQuantumSupport {
    /** Its TLS library does not know one, asking for it changes nothing. */
    UNSUPPORTED,

    /** Only if the app asks for it. */
    OPTIONAL,

    /** Always, without the app asking. */
    DEFAULT,
}

/** Finds out by what the device would really offer a server; nothing is sent. */
expect suspend fun postQuantumSupport(): PostQuantumSupport

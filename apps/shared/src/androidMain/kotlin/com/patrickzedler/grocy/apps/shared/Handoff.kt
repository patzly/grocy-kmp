package com.patrickzedler.grocy.apps.shared

import java.security.MessageDigest

/**
 * Android's handoff ("Continue on" another device of the user): the page as its `grocy://` link
 * and a hash of the server's address, never the address itself or a credential. The other
 * device only opens the page when it is logged in to the same server.
 */
internal object Handoff {
    const val LINK = "com.patrickzedler.grocy.handoff.LINK"
    const val SERVER = "com.patrickzedler.grocy.handoff.SERVER"

    /** What another device gets of [page], null while the window shows nothing to continue. */
    fun extrasOf(page: ShownPage?): Map<String, String>? = page?.let {
        mapOf(LINK to it.link, SERVER to serverIdOf(it.serverUrl))
    }

    /**
     * The page to open of what another device handed over: its [link] when [serverId] is the
     * server this device is logged in to at [ownServerUrl], otherwise none.
     */
    fun linkToOpen(link: String?, serverId: String?, ownServerUrl: String?): String? {
        if (link == null || serverId == null || ownServerUrl == null) return null
        return link.takeIf { serverIdOf(ownServerUrl) == serverId }
    }

    /** The same id for the same server however its address was typed. */
    fun serverIdOf(serverUrl: String): String {
        val normalized = serverUrl.trim().trimEnd('/').lowercase()
        return MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }
}

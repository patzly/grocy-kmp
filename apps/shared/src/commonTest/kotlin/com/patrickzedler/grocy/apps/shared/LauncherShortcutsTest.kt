package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.server.ServerConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LauncherShortcutsTest {

    @Test
    fun loggedInEveryShortcutIsOfferedMostUsedFirst() {
        assertEquals(
            LauncherShortcut.entries,
            launcherShortcutsOf(isLoggedIn = true, ServerConfig()),
        )
    }

    @Test
    fun loggedOutThereAreNone() {
        assertTrue(launcherShortcutsOf(isLoggedIn = false, ServerConfig()).isEmpty())
    }

    @Test
    fun featuresTheServerTurnedOffHaveNoShortcut() {
        val config = ServerConfig(stock = false, tasks = false)

        assertEquals(
            listOf(LauncherShortcut.SHOPPING_LIST, LauncherShortcut.CHORE_TRACKING),
            launcherShortcutsOf(isLoggedIn = true, config),
        )
    }

    @Test
    fun everyShortcutIsALinkThatOpensAPage() {
        LauncherShortcut.entries.forEach { assertNotNull(DeepLinks.routeOf(it.link), it.name) }
    }
}

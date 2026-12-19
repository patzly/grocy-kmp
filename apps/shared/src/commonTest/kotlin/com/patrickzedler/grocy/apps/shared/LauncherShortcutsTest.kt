package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.server.ServerConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LauncherShortcutsTest {

    private fun shortcuts(
        isLoggedIn: Boolean = true,
        config: ServerConfig = ServerConfig(),
        chosen: Set<LauncherShortcut> = LauncherShortcut.DEFAULT,
    ) = launcherShortcutsOf(isLoggedIn, config, chosen)

    @Test
    fun theChosenOnesAreShownInTheLaunchersOrder() {
        val shortcuts = shortcuts(
            chosen = setOf(LauncherShortcut.MEAL_PLAN, LauncherShortcut.CONSUME),
        )

        assertEquals(
            listOf(LauncherShortcut.CONSUME, LauncherShortcut.MEAL_PLAN),
            shortcuts.shown,
        )
    }

    @Test
    fun thoseNotChosenStayAvailableForTheHomeScreen() {
        val shortcuts = shortcuts(chosen = emptySet())

        assertTrue(shortcuts.shown.isEmpty())
        assertEquals(LauncherShortcut.entries, shortcuts.available)
    }

    @Test
    fun loggedOutThereAreNone() {
        val shortcuts = shortcuts(isLoggedIn = false)

        assertTrue(shortcuts.shown.isEmpty())
        assertTrue(shortcuts.available.isEmpty())
    }

    @Test
    fun featuresTheServerTurnedOffHaveNoShortcut() {
        val config = ServerConfig(stock = false, tasks = false)

        assertEquals(
            listOf(LauncherShortcut.SHOPPING_LIST, LauncherShortcut.CHORE_TRACKING),
            shortcuts(config = config).shown,
        )
    }

    @Test
    fun partsOfTheStockTurnedOffHaveNoShortcut() {
        val config = ServerConfig(stockLocationTracking = false, stockPriceTracking = false)

        assertEquals(
            setOf(
                LauncherShortcut.TRANSFER,
                LauncherShortcut.LOCATION_CONTENT_SHEET,
                LauncherShortcut.SPENDINGS,
            ),
            LauncherShortcut.entries.toSet() - shortcuts(config = config).available.toSet(),
        )
    }

    @Test
    fun everyShortcutIsALinkThatOpensItsOwnPage() {
        val routes = LauncherShortcut.entries.map {
            assertNotNull(DeepLinks.routeOf(it.link), it.name)
        }

        assertEquals(routes.size, routes.toSet().size)
    }
}

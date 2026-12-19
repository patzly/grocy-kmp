package com.patrickzedler.grocy.feature.settings.impl.behavior

import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.server.ServerConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShortcutSelectionTest {

    @Test
    fun theGroupsFollowTheLaunchersOrder() {
        val selection = ShortcutSelection.of(ServerConfig(), emptySet(), max = 15)

        assertEquals(LauncherShortcut.entries, selection.groups.flatten())
        assertEquals(4, selection.groups.size)
    }

    @Test
    fun groupsTheServerTurnedOffAreLeftOut() {
        val config = ServerConfig(recipes = false, shoppingList = false)

        val selection = ShortcutSelection.of(config, LauncherShortcut.DEFAULT, max = 15)

        assertEquals(2, selection.groups.size)
        assertFalse(LauncherShortcut.SHOPPING_LIST in selection.selected)
    }

    @Test
    fun atTheLimitOnlyThoseTurnedOnCanChange() {
        val chosen = setOf(LauncherShortcut.PURCHASE, LauncherShortcut.CONSUME)

        val selection = ShortcutSelection.of(ServerConfig(), chosen, max = 2)

        assertTrue(selection.canChange(LauncherShortcut.PURCHASE))
        assertFalse(selection.canChange(LauncherShortcut.RECIPES))
    }

    @Test
    fun belowTheLimitEveryShortcutCanChange() {
        val chosen = setOf(LauncherShortcut.PURCHASE)

        val selection = ShortcutSelection.of(ServerConfig(), chosen, max = 2)

        assertTrue(LauncherShortcut.entries.all(selection::canChange))
    }

    @Test
    fun aFeatureTurnedOffTakesNoPlace() {
        val chosen = setOf(LauncherShortcut.PURCHASE, LauncherShortcut.CHORES)

        val selection = ShortcutSelection.of(ServerConfig(chores = false), chosen, max = 2)

        assertTrue(selection.canChange(LauncherShortcut.RECIPES))
    }
}

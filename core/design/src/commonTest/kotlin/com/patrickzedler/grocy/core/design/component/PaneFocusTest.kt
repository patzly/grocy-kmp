package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PaneFocusTest {

    @Test
    fun listAndDetailAreBesideEachOther() {
        assertEquals(ScreenPane.Detail, paneBeside(ScreenPane.List))
        assertEquals(ScreenPane.List, paneBeside(ScreenPane.Detail))
        assertNull(paneBeside(ScreenPane.Single))
    }

    @Test
    fun f6FromTheListFocusesTheDetail() {
        val paneFocus = PaneFocus()
        var focused: ScreenPane? = null
        paneFocus.register(ScreenPane.List) { focused = ScreenPane.List; true }
        paneFocus.register(ScreenPane.Detail) { focused = ScreenPane.Detail; true }

        val moved = paneFocus.focusBeside(ScreenPane.List)

        assertTrue(moved)
        assertEquals(ScreenPane.Detail, focused)
    }

    @Test
    fun withoutAPaneBesideTheKeyIsLeftToOthers() {
        val paneFocus = PaneFocus()
        paneFocus.register(ScreenPane.List) { true }

        assertFalse(paneFocus.focusBeside(ScreenPane.List))
        assertFalse(paneFocus.focusBeside(ScreenPane.Single))
    }

    @Test
    fun aLeavingScreenKeepsTheScreenThatTookItsPane() {
        val paneFocus = PaneFocus()
        val leaving = { true }
        var newFocused = false
        val arriving = { newFocused = true; true }
        paneFocus.register(ScreenPane.Detail, leaving)
        paneFocus.register(ScreenPane.Detail, arriving)

        paneFocus.unregister(ScreenPane.Detail, leaving)

        assertTrue(paneFocus.focusBeside(ScreenPane.List))
        assertTrue(newFocused)
    }

    @Test
    fun unregisteredPaneIsNoTargetAnymore() {
        val paneFocus = PaneFocus()
        val detail = { true }
        paneFocus.register(ScreenPane.Detail, detail)

        paneFocus.unregister(ScreenPane.Detail, detail)

        assertFalse(paneFocus.focusBeside(ScreenPane.List))
    }

    @Test
    fun onlyPressingF6SwitchesPanes() {
        assertTrue(isPaneSwitchKey(Key.F6, KeyEventType.KeyDown))
        assertFalse(isPaneSwitchKey(Key.F6, KeyEventType.KeyUp))
        assertFalse(isPaneSwitchKey(Key.F5, KeyEventType.KeyDown))
    }
}

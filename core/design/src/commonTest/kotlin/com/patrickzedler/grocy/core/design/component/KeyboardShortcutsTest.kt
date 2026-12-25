package com.patrickzedler.grocy.core.design.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KeyboardShortcutsTest {

    private fun action(
        key: Key,
        ctrl: Boolean = false,
        shift: Boolean = false,
        alt: Boolean = false,
        meta: Boolean = false,
    ) = shortcutActionOf(key, ctrl, shift, alt, meta)

    private fun registration(
        action: ShortcutAction,
        pane: ScreenPane? = null,
        label: String = action.name,
        onAction: () -> Unit = {},
    ) = ShortcutRegistration(action, label, pane, onAction)

    @Test
    fun zoomTakesTheBrowsersKeysOfEveryKeyboard() {
        listOf(
            action(Key.Plus, ctrl = true),
            action(Key.Equals, ctrl = true),
            action(Key.Equals, ctrl = true, shift = true),
            action(Key.NumPadAdd, meta = true),
        ).forEach { assertEquals(ShortcutAction.ZoomIn, it) }
        assertEquals(ShortcutAction.ZoomOut, action(Key.Minus, ctrl = true))
        assertEquals(ShortcutAction.ZoomOut, action(Key.NumPadSubtract, ctrl = true))
        assertEquals(ShortcutAction.ZoomReset, action(Key.Zero, ctrl = true))
        assertEquals(ShortcutAction.ZoomReset, action(Key.NumPad0, ctrl = true))
        assertNull(action(Key.Minus))
    }

    @Test
    fun theListOfShortcutsShowsZoomWithItsPlusKeyOnly() {
        assertEquals(listOf("Ctrl + +"), ShortcutAction.ZoomIn.chords.map { chordText(it) })
        assertEquals(listOf("Ctrl + -"), ShortcutAction.ZoomOut.chords.map { chordText(it) })
        assertEquals(listOf("Ctrl + 0"), ShortcutAction.ZoomReset.chords.map { chordText(it) })
    }

    @Test
    fun browsersZoomKeysAreShortcuts() {
        assertEquals(Key.Equals, keyOfBrowserCode("Equal"))
        assertEquals(Key.Minus, keyOfBrowserCode("Minus"))
        assertEquals(Key.Zero, keyOfBrowserCode("Digit0"))
        assertEquals(Key.NumPadAdd, keyOfBrowserCode("NumpadAdd"))
    }

    @Test
    fun everyActionHasItsKeys() {
        assertEquals(ShortcutAction.Search, action(Key.F, ctrl = true))
        assertEquals(ShortcutAction.New, action(Key.N, ctrl = true))
        assertEquals(ShortcutAction.Save, action(Key.S, ctrl = true))
        assertEquals(ShortcutAction.Refresh, action(Key.R, ctrl = true))
        assertEquals(ShortcutAction.Refresh, action(Key.F5))
        assertEquals(ShortcutAction.Undo, action(Key.Z, ctrl = true))
        assertEquals(ShortcutAction.Previous, action(Key.K))
        assertEquals(ShortcutAction.Next, action(Key.J))
        assertEquals(ShortcutAction.Today, action(Key.T))
        assertEquals(ShortcutAction.Shortcuts, action(Key.Slash, ctrl = true))
    }

    @Test
    fun cmdWorksLikeCtrl() {
        assertEquals(ShortcutAction.Search, action(Key.F, meta = true))
    }

    @Test
    fun otherModifiersMakeItAnotherKey() {
        assertNull(action(Key.F, ctrl = true, alt = true))
        assertNull(action(Key.Z, ctrl = true, shift = true))
        assertNull(action(Key.T, ctrl = true))
        assertNull(action(Key.F))
    }

    @Test
    fun keysWithoutShortcutAreNone() {
        assertNull(action(Key.A, ctrl = true))
        assertNull(action(Key.Enter))
    }

    @Test
    fun focusedPaneWinsOverTheOther() {
        val list = registration(ShortcutAction.Search, ScreenPane.List)
        val detail = registration(ShortcutAction.Search, ScreenPane.Detail)

        val handler = handlerFor(ShortcutAction.Search, listOf(list, detail), ScreenPane.List)

        assertEquals(list, handler)
    }

    @Test
    fun withoutFocusTheDetailWins() {
        val detail = registration(ShortcutAction.Refresh, ScreenPane.Detail)
        val list = registration(ShortcutAction.Refresh, ScreenPane.List)

        val handler = handlerFor(ShortcutAction.Refresh, listOf(detail, list), null)

        assertEquals(detail, handler)
    }

    @Test
    fun theScreenShownLastWinsOtherwise() {
        val first = registration(ShortcutAction.Save)
        val last = registration(ShortcutAction.Save)

        assertEquals(last, handlerFor(ShortcutAction.Save, listOf(first, last), null))
    }

    @Test
    fun noRegistrationTakesNothing() {
        assertNull(handlerFor(ShortcutAction.New, listOf(registration(ShortcutAction.Save)), null))
    }

    @Test
    fun registryRunsTheRegisteredAction() {
        val registry = ShortcutRegistry()
        var refreshed = false
        registry.register(registration(ShortcutAction.Refresh) { refreshed = true })

        val handled = registry.handle(ShortcutAction.Refresh)

        assertTrue(handled)
        assertTrue(refreshed)
    }

    @Test
    fun leftScreenNoLongerTakesItsShortcut() {
        val registry = ShortcutRegistry()
        val search = registration(ShortcutAction.Search)
        registry.register(search)

        registry.unregister(search)

        assertFalse(registry.handle(ShortcutAction.Search))
    }

    @Test
    fun theListOfShortcutsOpensWhereTheWindowShowsIt() {
        val registry = ShortcutRegistry()
        assertFalse(registry.handle(ShortcutAction.Shortcuts))
        var shown = false
        registry.onShowShortcuts = { shown = true }

        registry.handle(ShortcutAction.Shortcuts)

        assertTrue(shown)
    }

    @Test
    fun listShowsTheScreensShortcutsThenTheGeneralOnes() {
        val texts = ShortcutHelpTexts("Grocy", "General", "Back", "Other pane", "Shortcuts")
        val shown = listOf(registration(ShortcutAction.Refresh, label = "Reload"))

        val groups = shortcutGroups(shown, texts)

        assertEquals(listOf("Grocy", "General"), groups.map { it.title })
        assertEquals(
            ShortcutEntry("Reload", listOf(KeyChord(Key.R, ctrl = true), KeyChord(Key.F5))),
            groups[0].entries.single(),
        )
        assertEquals(listOf("Back", "Other pane", "Shortcuts"), groups[1].entries.map { it.label })
    }

    @Test
    fun withoutScreenShortcutsOnlyTheGeneralOnesAreListed() {
        val texts = ShortcutHelpTexts("Grocy", "General", "Back", "Other pane", "Shortcuts")

        assertEquals(listOf("General"), shortcutGroups(emptyList(), texts).map { it.title })
    }

    @Test
    fun registryListsOneShortcutPerAction() {
        val registry = ShortcutRegistry()
        registry.helpTexts = ShortcutHelpTexts("Grocy", "General", "Back", "Pane", "Shortcuts")
        registry.register(registration(ShortcutAction.Search, ScreenPane.List, "Search list"))
        registry.register(registration(ShortcutAction.Search, ScreenPane.Detail, "Search detail"))

        val entries = registry.groups().first().entries

        assertEquals(listOf("Search detail"), entries.map { it.label })
    }

    @Test
    fun chordsReadLikeTheirKeys() {
        assertEquals("Ctrl + F", chordText(KeyChord(Key.F, ctrl = true)))
        assertEquals("Shift + F6", chordText(KeyChord(Key.F6, shift = true)))
        assertEquals("Command + /", chordText(KeyChord(Key.Slash, ctrl = true), isApple = true))
        assertEquals("Esc", chordText(KeyChord(Key.Escape)))
    }

    @Test
    fun applesModifiersAreSymbolsTheFontNeedNotHave() {
        // Google Sans Flex has no ⌘ and ⇧, the browser no font to fall back to
        assertEquals(
            listOf(KeyCapPart.Symbol.Command, KeyCapPart.Symbol.Shift, KeyCapPart.Name("F6")),
            chordParts(KeyChord(Key.F6, ctrl = true, shift = true), isApple = true),
        )
        assertEquals(
            listOf(KeyCapPart.Name("Ctrl"), KeyCapPart.Name("Shift"), KeyCapPart.Name("F6")),
            chordParts(KeyChord(Key.F6, ctrl = true, shift = true)),
        )
    }

    @Test
    fun browserCodesNameTheShortcutKeys() {
        assertEquals(Key.F, keyOfBrowserCode("KeyF"))
        assertEquals(Key.F5, keyOfBrowserCode("F5"))
        assertEquals(Key.Slash, keyOfBrowserCode("Slash"))
        assertNull(keyOfBrowserCode("KeyA"))
        assertNull(keyOfBrowserCode("Digit1"))
        assertNull(keyOfBrowserCode("F"))
    }

    @Test
    fun undoSnackbarIsTheOneWithUndoAsAction() {
        assertTrue(isUndoSnackbar(visuals("Undo"), "Undo"))
        assertFalse(isUndoSnackbar(visuals("Retry"), "Undo"))
        assertFalse(isUndoSnackbar(visuals(null), "Undo"))
    }

    private fun visuals(action: String?) = object : SnackbarVisuals {
        override val message = "Done"
        override val actionLabel = action
        override val withDismissAction = false
        override val duration = SnackbarDuration.Short
    }
}

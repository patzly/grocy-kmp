package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SuggestionKeyActionTest {

    private fun action(
        key: Key,
        isMenuShown: Boolean = true,
        highlighted: Int = -1,
        count: Int = 3,
    ) = suggestionKeyAction(key, isMenuShown, highlighted, count)

    @Test
    fun arrowDownOpensAClosedMenu() {
        assertEquals(SuggestionKeyAction.Open, action(Key.DirectionDown, isMenuShown = false))
    }

    @Test
    fun withoutAMenuOtherKeysStayWithTheField() {
        assertNull(action(Key.Escape, isMenuShown = false))
        assertNull(action(Key.Enter, isMenuShown = false))
        assertNull(action(Key.DirectionUp, isMenuShown = false))
    }

    @Test
    fun arrowsMoveThroughTheSuggestionsAndStopAtTheEnd() {
        assertEquals(SuggestionKeyAction.Highlight(0), action(Key.DirectionDown))
        assertEquals(SuggestionKeyAction.Highlight(2), action(Key.DirectionDown, highlighted = 2))
        assertEquals(SuggestionKeyAction.Highlight(1), action(Key.DirectionUp, highlighted = 2))
    }

    @Test
    fun upFromTheFirstSuggestionGoesBackToTheText() {
        assertEquals(SuggestionKeyAction.Highlight(-1), action(Key.DirectionUp, highlighted = 0))
        assertNull(action(Key.DirectionUp, highlighted = -1))
    }

    @Test
    fun homeAndEndJumpOnlyWhileASuggestionIsHighlighted() {
        assertEquals(SuggestionKeyAction.Highlight(2), action(Key.MoveEnd, highlighted = 0))
        assertEquals(SuggestionKeyAction.Highlight(0), action(Key.MoveHome, highlighted = 2))
        assertNull(action(Key.MoveEnd, highlighted = -1))
    }

    @Test
    fun enterTakesTheHighlightedSuggestionOnly() {
        assertEquals(SuggestionKeyAction.Choose, action(Key.Enter, highlighted = 1))
        assertNull(action(Key.Enter, highlighted = -1))
    }

    @Test
    fun escapeClosesAnOpenMenu() {
        assertEquals(SuggestionKeyAction.Close, action(Key.Escape, highlighted = 1))
    }

    @Test
    fun noSuggestionsHaveNothingToHighlight() {
        assertNull(action(Key.DirectionDown, count = 0))
    }
}

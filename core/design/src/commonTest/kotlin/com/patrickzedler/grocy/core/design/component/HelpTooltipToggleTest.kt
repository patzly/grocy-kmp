package com.patrickzedler.grocy.core.design.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class HelpTooltipToggleTest {

    private val time = TestTimeSource()
    private val toggle = HelpTooltipToggle(time)

    private fun tap(): Boolean {
        toggle.onPress()
        time += 80.milliseconds
        return toggle.onClick()
    }

    @Test
    fun tapOpensItUntilTheNextTap() {
        assertTrue(tap())

        assertTrue(toggle.isPinned)
    }

    @Test
    fun tapOnTheButtonOfAnOpenTooltipClosesIt() {
        tap()
        time += 2.seconds

        // The tap is beside the tooltip too, which closes it on touch down
        toggle.onPress()
        toggle.onDismissRequest()
        time += 80.milliseconds
        val opens = toggle.onClick()

        assertFalse(opens)
        assertFalse(toggle.isPinned)
    }

    @Test
    fun closingReportedJustBeforeThePressStillBelongsToIt() {
        tap()
        time += 2.seconds

        // Android may deliver the tap beside the popup before the press on the button
        toggle.onDismissRequest()
        time += 5.milliseconds
        toggle.onPress()
        time += 80.milliseconds

        assertFalse(toggle.onClick())
    }

    @Test
    fun tapAfterATapBesideItOpensItAgain() {
        tap()
        time += 1.seconds
        toggle.onDismissRequest()
        time += 3.seconds

        assertTrue(tap())
    }

    @Test
    fun clickWhileHoveringKeepsItOpen() {
        // Hovering showed it; the click is beside the tooltip as well
        toggle.onPress()
        toggle.onDismissRequest()
        time += 80.milliseconds
        val opens = toggle.onClick()

        assertTrue(opens)
        assertTrue(toggle.isPinned)
        assertFalse(toggle.onHoverExit())
    }

    @Test
    fun mouseLeavingClosesItWithoutAClick() {
        assertTrue(toggle.onHoverExit())
    }

    @Test
    fun keyboardClicksToggleItWithoutAPress() {
        assertTrue(toggle.onClick())

        assertFalse(toggle.onClick())
    }

    @Test
    fun keyboardClickLaterIsNoPressOfAnEarlierTapBeside() {
        tap()
        time += 1.seconds
        toggle.onDismissRequest()
        time += 1.seconds

        assertTrue(toggle.onClick())
    }

    @Test
    fun escapeOrLeavingFocusEndsTheClick() {
        tap()

        toggle.onClose()

        assertFalse(toggle.isPinned)
        assertTrue(toggle.onClick())
    }
}

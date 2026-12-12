package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FullscreenTest {

    @Test
    fun aDesktopWindowOfAndroid14AsksToFillTheDisplay() {
        assertTrue(requestsFullscreenMode(sdk = 34, isInMultiWindowMode = true))
    }

    @Test
    fun aWindowThatFillsTheDisplayOnlyHidesTheBars() {
        assertFalse(requestsFullscreenMode(sdk = 36, isInMultiWindowMode = false))
    }

    @Test
    fun androidBefore14CannotAskForIt() {
        assertFalse(requestsFullscreenMode(sdk = 33, isInMultiWindowMode = true))
    }
}

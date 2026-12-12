package com.patrickzedler.grocy.apps.wear

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuickButtonsLayoutTest {

    @Test
    fun aLargeWatchWithNormalTextHasThemSideBySide() {
        assertTrue(quickButtonsSideBySide(screenWidthDp = 227f, fontScale = 1f))
        assertTrue(quickButtonsSideBySide(screenWidthDp = 227f, fontScale = 1.15f))
    }

    @Test
    fun largeTextPutsThemBelowEachOther() {
        assertFalse(quickButtonsSideBySide(screenWidthDp = 227f, fontScale = 1.3f))
    }

    @Test
    fun aSmallWatchPutsThemBelowEachOther() {
        assertFalse(quickButtonsSideBySide(screenWidthDp = 192f, fontScale = 1f))
    }
}

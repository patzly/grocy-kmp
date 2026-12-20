package com.patrickzedler.grocy.core.design.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StayAtTopEffectTest {

    @Test
    fun onlyTheVeryBeginningIsTheTop() {
        assertTrue(isAtTop(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 0))
    }

    @Test
    fun aListTheUserScrolledIsNotAtTheTop() {
        assertFalse(isAtTop(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 12))
        assertFalse(isAtTop(firstVisibleItemIndex = 2, firstVisibleItemScrollOffset = 0))
    }
}

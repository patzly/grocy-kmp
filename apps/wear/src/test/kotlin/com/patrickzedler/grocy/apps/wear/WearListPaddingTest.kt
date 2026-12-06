package com.patrickzedler.grocy.apps.wear

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class WearListPaddingTest {

    @Test
    fun theLastItemOfAListCanReachTheMiddleOfTheScreen() {
        assertEquals(85.dp, centeredEndPadding(screenHeight = 226.dp, bottom = 20.dp))
    }

    @Test
    fun aLargerBottomOfTheScaffoldStays() {
        assertEquals(120.dp, centeredEndPadding(screenHeight = 226.dp, bottom = 120.dp))
    }
}

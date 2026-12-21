package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class DialogMaxHeightTest {

    @Test
    fun dialogsStopAtMaterialsHeightByDefault() {
        assertEquals(600.dp, dialogMaxHeight(tall = false))
    }

    @Test
    fun tallDialogsOnlyStopAtTheWindowsMargins() {
        // Unspecified leaves sizeIn's height to the window's constraints
        assertEquals(Dp.Unspecified, dialogMaxHeight(tall = true))
    }
}

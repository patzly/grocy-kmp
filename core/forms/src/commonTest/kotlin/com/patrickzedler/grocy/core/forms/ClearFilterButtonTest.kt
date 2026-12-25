package com.patrickzedler.grocy.core.forms

import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ClearFilterButtonTest {

    @Test
    fun besideDefaultChipsTheButtonIsExtraSmallLikeTheChips() {
        val height = clearFilterButtonHeight(ChipSize.DEFAULT)

        assertEquals(ButtonDefaults.ExtraSmallContainerHeight, height)
        assertEquals(32.dp, height)
    }

    @Test
    fun besideLargeChipsTheButtonIsSmallLikeTheChips() {
        assertEquals(ButtonDefaults.MinHeight, clearFilterButtonHeight(ChipSize.LARGE))
        assertEquals(40.dp, clearFilterButtonHeight(ChipSize.LARGE))
    }
}

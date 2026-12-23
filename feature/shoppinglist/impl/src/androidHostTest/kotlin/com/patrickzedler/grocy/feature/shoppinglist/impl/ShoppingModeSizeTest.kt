package com.patrickzedler.grocy.feature.shoppinglist.impl

import com.patrickzedler.grocy.core.forms.ChipSize
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingModeSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShoppingModeSizeTest {

    @Test
    fun largeByDefaultAndUntilTheSettingsAreRead() {
        assertEquals(ShoppingModeSize.LARGE, ShoppingModeSize.of(ShoppingModeSettings()))
        assertEquals(ShoppingModeSize.LARGE, ShoppingModeSize.of(null))
    }

    @Test
    fun smallerTextUsesTheShoppingListsSizesWithoutCheckboxes() {
        val size = ShoppingModeSize.of(ShoppingModeSettings(smallerText = true))

        assertEquals(ShoppingModeSize.LIST, size)
        assertEquals(ChipSize.DEFAULT, size.chips)
        assertFalse(size.hasCheckbox)
    }

    @Test
    fun theLargeModeKeepsItsCheckboxesAndLargeChips() {
        assertEquals(ChipSize.LARGE, ShoppingModeSize.LARGE.chips)
        assertTrue(ShoppingModeSize.LARGE.hasCheckbox)
    }
}

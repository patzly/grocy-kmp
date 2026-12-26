package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.model.masterdata.DueType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChoiceItemsTest {

    @Test
    fun aRadioChoiceIsItsTitleAndAnItemPerOption() {
        val items = radioChoiceItems(
            title = { "Server type" },
            options = listOf("Grocy", "Home Assistant"),
            selected = "Grocy",
            onSelect = {},
            optionLabel = { it },
        )

        assertEquals(3, items.size)
        // Segmented items of one run, so the options line up with the items around them
        assertTrue(items.all { it is GroupItem.Row })
        assertEquals(listOf(null, "Grocy", "Home Assistant"), items.map { it.key })
    }

    @Test
    fun theDueTypeOffersGrocysTwoTypes() {
        val items = dueTypeItems(selected = DueType.BEST_BEFORE, onSelect = {})

        assertEquals(1 + DueType.entries.size, items.size)
        assertEquals(DueType.entries, items.drop(1).map { it.key })
    }
}

package com.patrickzedler.grocy.core.forms

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import com.patrickzedler.grocy.core.design.component.AppBarMenuItem
import kotlin.test.Test
import kotlin.test.assertEquals

class ContextMenuGroupsTest {
    @Test
    fun buttonsComeFirstThenTheMenuGroups() {
        var clicked = ""
        val buttons = listOf(
            ItemButton(ColorPainter(Color.Black), "Consume") { clicked = "consume" },
            ItemButton(ColorPainter(Color.Black), "Open", enabled = false) { clicked = "open" },
        )
        val menu = listOf(listOf(AppBarMenuItem("Edit") { clicked = "edit" }))

        val groups = contextMenuGroups(buttons, menu)

        assertEquals(listOf("Consume", "Open"), groups[0].map { it.text })
        assertEquals(listOf(true, false), groups[0].map { it.enabled })
        assertEquals(listOf("Edit"), groups[1].map { it.text })
        groups[0][0].onClick()
        assertEquals("consume", clicked)
    }
}

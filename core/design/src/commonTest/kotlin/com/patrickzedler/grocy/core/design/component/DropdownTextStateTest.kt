package com.patrickzedler.grocy.core.design.component

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DropdownTextStateTest {

    private val saverScope = SaverScope { true }

    @Test
    fun restoredTypedTextIsNotReplacedBySelection() {
        val typed = DropdownTextState(writtenText = "Oat", reportedId = null, isTyped = true)

        val restored = roundTrip(typed)

        assertNull(restored.onSelection(selectedId = null, selectedLabel = ""))
    }

    @Test
    fun selectionFromOutsideReplacesTypedText() {
        val state = DropdownTextState(writtenText = "Oat", reportedId = null, isTyped = true)

        val written = state.onSelection(selectedId = 3, selectedLabel = "Oat milk")

        assertEquals("Oat milk", written)
        assertEquals(3, state.reportedId)
    }

    @Test
    fun arrivingOptionsReplaceTextTheUserDidNotType() {
        val state = DropdownTextState(writtenText = "", reportedId = 3)

        assertEquals("Oat milk", state.onSelection(selectedId = 3, selectedLabel = "Oat milk"))
    }

    @Test
    fun saverRestoresAllValues() {
        val state = DropdownTextState(
            writtenText = "Oat",
            reportedId = 3,
            isTyped = true,
            submittedText = "Oat",
        )

        val restored = roundTrip(state)

        assertEquals(
            listOf<Any?>("Oat", 3, true, "Oat"),
            listOf(
                restored.writtenText,
                restored.reportedId,
                restored.isTyped,
                restored.submittedText,
            ),
        )
    }

    private fun roundTrip(state: DropdownTextState): DropdownTextState {
        val saved = with(DropdownTextState.Saver) { saverScope.save(state) }!!
        return DropdownTextState.Saver.restore(saved)!!
    }
}

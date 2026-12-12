package com.patrickzedler.grocy.core.wear

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WearAddSavedStateTest {

    @Test
    fun keptChoicesStayReadable() {
        assertEquals(WearAddChoice.Note, wearAddChoiceOf("note"))
        assertEquals(WearAddChoice.Product(12), wearAddChoiceOf("product:12"))
    }

    @Test
    fun anUnknownChoiceIsNone() {
        assertNull(wearAddChoiceOf(null))
        assertNull(wearAddChoiceOf("product:x"))
        assertNull(wearAddChoiceOf("recipe:1"))
    }

    @Test
    fun aChoiceIsKeptAsItIsReadBack() {
        listOf(WearAddChoice.Note, WearAddChoice.Product(3)).forEach {
            assertEquals(it, wearAddChoiceOf(it.stored()))
        }
    }

    @Test
    fun nothingWasEnteredWithoutAText() {
        assertNull(wearAddInputOf(text = null, amount = 2, choice = "note"))
    }

    @Test
    fun anAmountOutsideTheStepperIsOne() {
        assertEquals(WearAddInput("milk", 1), wearAddInputOf("milk", amount = 500, choice = null))
        assertEquals(WearAddInput("milk", 1), wearAddInputOf("milk", amount = null, choice = null))
    }
}

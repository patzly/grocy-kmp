package com.patrickzedler.grocy.core.wear

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class WearAmbientTest {

    @Test
    fun theAmbientStepIsTheShownPageWithItsNumber() {
        val steps = listOf("Boil water", "Add pasta", "Drain")

        assertEquals(WearAmbientStep(2, 3, "Add pasta"), cookingAmbientStep(steps, 1))
    }

    @Test
    fun withoutStepsThereIsNoAmbientStep() {
        assertNull(cookingAmbientStep(emptyList(), 0))
    }

    @Test
    fun theAmbientListShowsOnlyWhatIsStillToBuy() {
        val state = WearShoppingState(
            groups = listOf(
                WearShoppingGroup(null, listOf(item(1, done = false), item(2, done = true))),
                WearShoppingGroup(null, listOf(item(3, done = false))),
            ),
        )

        assertEquals(listOf(1, 3), state.ambientItems.map { it.id })
    }

    @Test
    fun theAmbientScreenMovesEveryMinuteAndComesBack() {
        assertNotEquals(burnInOffset(0), burnInOffset(1))
        assertEquals(burnInOffset(0), burnInOffset(4))
        assertEquals(burnInOffset(3), burnInOffset(-1))
    }

    private fun item(id: Int, done: Boolean) =
        WearShoppingItem(id = id, title = "Item $id", details = null, done = done, sync = null)
}

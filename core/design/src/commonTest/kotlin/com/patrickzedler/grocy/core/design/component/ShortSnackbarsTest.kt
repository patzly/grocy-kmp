package com.patrickzedler.grocy.core.design.component

import androidx.compose.material3.SnackbarDuration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShortSnackbarsTest {

    @Test
    fun withoutTheSettingMaterialsTimersStay() {
        SnackbarDuration.entries.forEach {
            assertNull(forcedSnackbarMillis(it, shortOnly = false))
        }
    }

    @Test
    fun theSettingClosesLongAndIndefiniteOnesAfterMaterialsShortTime() {
        assertEquals(4_000L, forcedSnackbarMillis(SnackbarDuration.Long, shortOnly = true))
        assertEquals(4_000L, forcedSnackbarMillis(SnackbarDuration.Indefinite, shortOnly = true))
        // Material's own timer is the short one already
        assertNull(forcedSnackbarMillis(SnackbarDuration.Short, shortOnly = true))
    }

    @Test
    fun androidsTimeToTakeActionStillMakesItLonger() {
        assertEquals(
            30_000L,
            forcedSnackbarMillis(SnackbarDuration.Indefinite, shortOnly = true) { 30_000L },
        )
    }
}

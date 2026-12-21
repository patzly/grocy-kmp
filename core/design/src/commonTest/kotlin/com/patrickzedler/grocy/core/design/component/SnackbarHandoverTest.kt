package com.patrickzedler.grocy.core.design.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

class SnackbarHandoverTest {

    private val handover = SnackbarHandover()

    @Test
    fun aHandedOverSnackbarIsTakenOnce() {
        val snackbar = HandedOverSnackbar("Added 1 Milk to stock")
        handover.handOver(snackbar)

        assertEquals(snackbar, handover.take())
        assertNull(handover.take())
    }

    @Test
    fun aNewerSnackbarReplacesOneNobodyTook() {
        handover.handOver(HandedOverSnackbar("Added 1 Milk to stock"))
        handover.handOver(HandedOverSnackbar("Added 2 Bread to stock"))

        assertEquals("Added 2 Bread to stock", handover.take()?.message)
    }

    @Test
    fun aPageThatWatchesTakesSnackbarsFromThePagesOpenedLater() = runTest {
        val shown = mutableListOf<HandedOverSnackbar>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            handover.snackbars.toList(shown)
        }

        handover.handOver(HandedOverSnackbar("Added 1 Milk to stock"))
        handover.handOver(HandedOverSnackbar("Added 2 Bread to stock"))

        assertEquals(
            listOf("Added 1 Milk to stock", "Added 2 Bread to stock"),
            shown.map { it.message },
        )
        // The next purchase page finds nothing left
        assertNull(handover.take())
    }
}

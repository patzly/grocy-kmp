package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.text.input.TextFieldState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchScanTest {

    @Test
    fun aScannedCodeReplacesTheSearchAndClosesTheCamera() {
        val state = TextFieldState("milk")
        val scan = SearchScan(state)
        scan.toggle()
        assertTrue(scan.isOpen)

        scan.onScanned(" 4006381333931 ")

        assertEquals("4006381333931", state.text.toString())
        assertFalse(scan.isOpen)
    }

    @Test
    fun aHardwareScanWithTheCameraClosedKeepsItClosed() {
        val state = TextFieldState()
        val scan = SearchScan(state)

        scan.onScanned("123")

        assertEquals("123", state.text.toString())
        assertFalse(scan.isOpen)
    }

    @Test
    fun closingTheSearchClosesTheCamera() {
        val scan = SearchScan(TextFieldState())
        scan.toggle()

        scan.close()

        assertFalse(scan.isOpen)
    }
}

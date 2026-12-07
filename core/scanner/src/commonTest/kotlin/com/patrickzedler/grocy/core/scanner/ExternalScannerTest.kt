package com.patrickzedler.grocy.core.scanner

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExternalScannerTest {

    @Test
    fun codeGoesToTheScannerFieldShownLast() {
        val scanner = ExternalScanner()
        val screen = mutableListOf<String>()
        val dialog = mutableListOf<String>()
        scanner.register { screen += it }
        scanner.register { dialog += it }

        scanner.dispatch("4006381333931")

        assertEquals(listOf("4006381333931"), dialog)
        assertEquals(emptyList(), screen)
    }

    @Test
    fun closedDialogHandsCodesBackToTheScreenBelow() {
        val scanner = ExternalScanner()
        val screen = mutableListOf<String>()
        scanner.register { screen += it }
        val unregisterDialog = scanner.register {}

        unregisterDialog()
        scanner.dispatch("4006381333931")

        assertEquals(listOf("4006381333931"), screen)
    }

    @Test
    fun codeWithoutScannerFieldIsNotTaken() {
        val scanner = ExternalScanner()

        val taken = scanner.dispatch("4006381333931")

        assertFalse(taken)
    }

    @Test
    fun codeNoScannerFieldTakesGoesToTheUnclaimedReceiver() {
        val scanner = ExternalScanner()
        val unclaimed = mutableListOf<String>()
        scanner.registerUnclaimed { unclaimed += it }

        val taken = scanner.dispatch("4006381333931")

        assertTrue(taken)
        assertEquals(listOf("4006381333931"), unclaimed)
    }

    @Test
    fun scannerFieldComesBeforeTheUnclaimedReceiver() {
        val scanner = ExternalScanner()
        val unclaimed = mutableListOf<String>()
        val field = mutableListOf<String>()
        scanner.registerUnclaimed { unclaimed += it }
        scanner.register { field += it }

        scanner.dispatch("4006381333931")

        assertEquals(listOf("4006381333931"), field)
        assertEquals(emptyList(), unclaimed)
    }

    @Test
    fun unregisteringAnOlderUnclaimedReceiverKeepsTheNewerOne() {
        val scanner = ExternalScanner()
        val newer = mutableListOf<String>()
        val unregisterOlder = scanner.registerUnclaimed {}
        scanner.registerUnclaimed { newer += it }

        unregisterOlder()
        scanner.dispatch("4006381333931")

        assertEquals(listOf("4006381333931"), newer)
    }

    @Test
    fun lineEndAndSeparatorsOfTheScannerAreRemoved() {
        val scanner = ExternalScanner()
        val codes = mutableListOf<String>()
        scanner.register { codes += it }

        val taken = scanner.dispatch("0104006381333931\u001D10ABC\r\n")

        assertTrue(taken)
        assertEquals(listOf("010400638133393110ABC"), codes)
    }

    @Test
    fun emptyOrOverlongBroadcastsAreNoCodes() {
        assertNull(scannedCode(null))
        assertNull(scannedCode(" \n"))
        assertNull(scannedCode("1".repeat(2049)))
    }

    @Test
    fun configuredExtraComesBeforeTheExtrasOfDataWedgeAndHoneywell() {
        val extras = mapOf(
            "barcode" to "1",
            DATAWEDGE_DATA_EXTRA to "2",
            HONEYWELL_DATA_EXTRA to "3",
        )

        val code = codeOfBroadcast("barcode", extras::get)

        assertEquals("1", code)
    }

    @Test
    fun dataWedgeAndHoneywellAreReadWithoutTheirExtraBeingConfigured() {
        assertEquals("2", codeOfBroadcast("barcode", mapOf(DATAWEDGE_DATA_EXTRA to "2")::get))
        assertEquals("3", codeOfBroadcast("", mapOf(HONEYWELL_DATA_EXTRA to "3")::get))
    }
}

package com.patrickzedler.grocy.core.model.scanner

import kotlinx.serialization.Serializable

/**
 * How the app scans besides the engine, kept on the device.
 *
 * @param frontCamera scans with the front camera, e.g. a tablet on the kitchen wall.
 * @param scanSound beeps on every recognized code, helpful when scanning one after another.
 * @param hardwareScanner takes codes of a built-in scanner (Zebra, Honeywell, other devices
 *   sending a broadcast), Android only.
 * @param hardwareScannerAction the broadcast action other devices send their codes with.
 * @param hardwareScannerExtra the broadcast's extra holding the code on other devices.
 */
@Serializable
data class ScannerOptions(
    val frontCamera: Boolean = false,
    val scanSound: Boolean = false,
    val hardwareScanner: Boolean = false,
    val hardwareScannerAction: String = DEFAULT_HARDWARE_SCANNER_ACTION,
    val hardwareScannerExtra: String = DEFAULT_HARDWARE_SCANNER_EXTRA,
) {
    companion object {
        /** Also what the app sets up in DataWedge and Honeywell's scanner service. */
        const val DEFAULT_HARDWARE_SCANNER_ACTION = "com.patrickzedler.grocy.SCAN"

        const val DEFAULT_HARDWARE_SCANNER_EXTRA = "barcode"
    }
}

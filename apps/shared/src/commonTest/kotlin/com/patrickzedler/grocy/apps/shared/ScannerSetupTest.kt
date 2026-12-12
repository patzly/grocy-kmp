package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.scanner.CameraLens
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import com.patrickzedler.grocy.core.scanner.HardwareScannerConfig
import com.patrickzedler.grocy.core.scanner.ScannerBehavior
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScannerSetupTest {

    @Test
    fun hardwareScannerIsOffByDefaultAndUntilTheOptionsAreRead() {
        assertNull(hardwareScannerConfigOf(null))
        assertNull(hardwareScannerConfigOf(ScannerOptions()))
    }

    @Test
    fun hardwareScannerListensToTheTypedActionAndTheOneItSetsUp() {
        val options = ScannerOptions(
            hardwareScanner = true,
            hardwareScannerAction = " com.example.SCAN ",
            hardwareScannerExtra = "code ",
        )

        val config = hardwareScannerConfigOf(options)

        assertEquals(
            HardwareScannerConfig(
                action = "com.example.SCAN",
                extra = "code",
                setupAction = ScannerOptions.DEFAULT_HARDWARE_SCANNER_ACTION,
            ),
            config,
        )
    }

    @Test
    fun cameraBehaviorFollowsTheOptions() {
        val options = ScannerOptions(frontCamera = true, scanSound = true)

        assertEquals(
            ScannerBehavior(camera = CameraLens.FRONT, scanSound = true),
            scannerBehaviorOf(options),
        )
        assertEquals(
            CameraLens.EXTERNAL,
            scannerBehaviorOf(ScannerOptions(externalCamera = true)).camera,
        )
        assertEquals(ScannerBehavior(), scannerBehaviorOf(null))
    }
}

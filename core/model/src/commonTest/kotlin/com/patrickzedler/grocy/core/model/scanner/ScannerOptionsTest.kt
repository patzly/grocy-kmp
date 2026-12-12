package com.patrickzedler.grocy.core.model.scanner

import kotlin.test.Test
import kotlin.test.assertEquals

class ScannerOptionsTest {

    @Test
    fun theBackCameraIsTheDefault() {
        assertEquals(CameraLens.BACK, ScannerOptions().camera)
    }

    @Test
    fun anExternalCameraWinsOverTheFrontCamera() {
        val options = ScannerOptions(frontCamera = true, externalCamera = true)

        assertEquals(CameraLens.EXTERNAL, options.camera)
    }

    @Test
    fun choosingACameraSetsOnlyItsOwnOption() {
        val options = ScannerOptions(frontCamera = true, scanSound = true)

        assertEquals(
            ScannerOptions(externalCamera = true, scanSound = true),
            options.withCamera(CameraLens.EXTERNAL),
        )
        assertEquals(CameraLens.FRONT, options.withCamera(CameraLens.FRONT).camera)
        assertEquals(CameraLens.BACK, options.withCamera(CameraLens.BACK).camera)
    }
}

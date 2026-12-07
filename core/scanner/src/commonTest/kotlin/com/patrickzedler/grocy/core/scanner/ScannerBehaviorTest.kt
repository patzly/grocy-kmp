package com.patrickzedler.grocy.core.scanner

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScannerBehaviorTest {

    @Test
    fun chosenCameraComesFirstAndTheOtherIsTheFallback() {
        assertEquals(listOf(CameraFacing.FRONT, CameraFacing.BACK), cameraFacings(true))
        assertEquals(listOf(CameraFacing.BACK, CameraFacing.FRONT), cameraFacings(false))
    }

    @Test
    fun theCameraTheBrowserStartedDecidesTheMirror() {
        assertTrue(isMirrored("user", requested = CameraFacing.BACK))
        assertFalse(isMirrored("environment", requested = CameraFacing.FRONT))
    }

    @Test
    fun withoutAReportedCameraTheRequestedOneDecidesTheMirror() {
        assertTrue(isMirrored("", requested = CameraFacing.FRONT))
        assertFalse(isMirrored("", requested = CameraFacing.BACK))
    }
}

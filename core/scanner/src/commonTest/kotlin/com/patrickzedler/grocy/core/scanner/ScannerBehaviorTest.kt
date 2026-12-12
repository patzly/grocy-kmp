package com.patrickzedler.grocy.core.scanner

import com.patrickzedler.grocy.core.model.scanner.CameraLens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScannerBehaviorTest {

    @Test
    fun theCameraTheBrowserStartedDecidesTheMirror() {
        assertTrue(isMirrored("user", requested = CameraLens.BACK))
        assertFalse(isMirrored("environment", requested = CameraLens.FRONT))
    }

    @Test
    fun withoutAReportedCameraTheRequestedOneDecidesTheMirror() {
        assertTrue(isMirrored("", requested = CameraLens.FRONT))
        assertFalse(isMirrored("", requested = CameraLens.BACK))
    }

    @Test
    fun theReportedDirectionNamesABrowsersCamera() {
        assertEquals(CameraLens.FRONT, browserCameraLens("user", "USB Camera"))
        assertEquals(CameraLens.BACK, browserCameraLens("environment", ""))
    }

    @Test
    fun withoutADirectionTheLabelNamesABrowsersCamera() {
        assertEquals(CameraLens.FRONT, browserCameraLens("", "camera2 1, facing front"))
        assertEquals(CameraLens.FRONT, browserCameraLens("", "Integrated Camera (04f2:b6dd)"))
        assertEquals(CameraLens.BACK, browserCameraLens("", "camera2 0, facing back"))
        assertEquals(CameraLens.EXTERNAL, browserCameraLens("", "Logitech C920 (046d:082d)"))
    }
}

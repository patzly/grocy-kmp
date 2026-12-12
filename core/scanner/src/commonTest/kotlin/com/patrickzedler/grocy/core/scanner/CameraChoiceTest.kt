package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.saveable.SaverScope
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CameraChoiceTest {

    private val back = CameraOption("0", CameraLens.BACK)
    private val wide = CameraOption("2", CameraLens.BACK)
    private val front = CameraOption("1", CameraLens.FRONT)
    private val usb = CameraOption("usb", CameraLens.EXTERNAL)
    private val otherUsb = CameraOption("usb2", CameraLens.EXTERNAL)

    @Test
    fun oneBackAndOneFrontCameraComeBeforeThePluggedInOnes() {
        val ordered = orderedCameras(listOf(usb, back, wide, front, otherUsb))

        assertEquals(listOf(back, front, usb, otherUsb), ordered)
    }

    @Test
    fun theCameraChosenInTheScannerWinsWhileItIsThere() {
        assertEquals(usb, chooseCamera(listOf(back, front, usb), "usb", CameraLens.FRONT))
    }

    @Test
    fun theCameraOfTheSettingsStartsOtherwise() {
        val cameras = listOf(back, front, usb)

        assertEquals(front, chooseCamera(cameras, null, CameraLens.FRONT))
        assertEquals(usb, chooseCamera(cameras, "unplugged", CameraLens.EXTERNAL))
    }

    @Test
    fun aMissingCameraFallsBackToBackFrontAndExternal() {
        assertEquals(back, chooseCamera(listOf(back, front), null, CameraLens.EXTERNAL))
        assertEquals(front, chooseCamera(listOf(front, usb), null, CameraLens.BACK))
        assertEquals(usb, chooseCamera(listOf(usb), null, CameraLens.FRONT))
        assertNull(chooseCamera(emptyList(), null, CameraLens.BACK))
    }

    @Test
    fun switchingGoesRoundAllCameras() {
        val cameras = listOf(back, front, usb)

        assertEquals(front, nextCamera(cameras, back))
        assertEquals(back, nextCamera(cameras, usb))
    }

    @Test
    fun switchingChoosesTheNextCamera() {
        val selection = CameraSelection().apply {
            cameras = listOf(back, front)
            current = back
        }

        assertEquals(front, selection.switch())
        assertEquals("1", selection.chosenId)
    }

    @Test
    fun withOneCameraThereIsNothingToSwitchTo() {
        val selection = CameraSelection().apply {
            cameras = listOf(back)
            current = back
        }

        assertNull(selection.switch())
        assertNull(selection.chosenId)
    }

    @Test
    fun theChosenCameraIsSavedWithTheScreen() {
        val saved = with(CameraSelection.Saver) { SaverScope { true }.save(CameraSelection("usb")) }

        assertEquals("usb", CameraSelection.Saver.restore(saved!!)?.chosenId)
    }
}

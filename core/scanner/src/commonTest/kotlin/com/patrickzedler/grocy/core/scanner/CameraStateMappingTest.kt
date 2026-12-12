package com.patrickzedler.grocy.core.scanner

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CameraStateMappingTest {

    @Test
    fun cameraInUseShowsInUse() {
        listOf(
            CameraErrorKind.InUse,
            CameraErrorKind.MaxCamerasInUse,
            CameraErrorKind.OtherRecoverable,
        ).forEach { error ->
            assertEquals(CameraState.InUse, cameraStateOf(CameraStatus.Opening, error, false))
        }
    }

    @Test
    fun pendingOpenShowsInUse() {
        assertEquals(CameraState.InUse, cameraStateOf(CameraStatus.PendingOpen, null, false))
    }

    @Test
    fun reopenedCameraIsRunningAgain() {
        assertEquals(CameraState.Running(true), cameraStateOf(CameraStatus.Open, null, true))
    }

    @Test
    fun fatalErrorStaysError() {
        listOf(
            CameraErrorKind.StreamConfig,
            CameraErrorKind.Disabled,
            CameraErrorKind.Fatal,
            CameraErrorKind.DoNotDisturb,
        ).forEach { error ->
            assertEquals(
                CameraState.Failed(CameraFailure.Error),
                cameraStateOf(CameraStatus.Closed, error, false),
            )
        }
    }

    @Test
    fun openingAndClosingKeepWhatIsShown() {
        listOf(CameraStatus.Opening, CameraStatus.Closing, CameraStatus.Closed).forEach {
            assertNull(cameraStateOf(it, null, false))
        }
    }
}

package com.patrickzedler.grocy.core.scanner

/** The state a platform reports of the camera it opens, e.g. CameraX's `CameraState.Type`. */
internal enum class CameraStatus { PendingOpen, Opening, Open, Closing, Closed }

/** Why the camera could not open or stopped, e.g. CameraX's `CameraState` error codes. */
internal enum class CameraErrorKind {
    InUse,
    MaxCamerasInUse,
    OtherRecoverable,
    StreamConfig,
    Disabled,
    Fatal,
    DoNotDisturb,
}

/**
 * What the scanner shows for the camera's [status] and [error]; null keeps what it shows.
 * Waiting for the camera and the errors the platform recovers from itself mean another app took
 * it; other errors need a retry.
 */
internal fun cameraStateOf(
    status: CameraStatus,
    error: CameraErrorKind?,
    hasTorch: Boolean,
): CameraState? = when (error) {
    CameraErrorKind.InUse,
    CameraErrorKind.MaxCamerasInUse,
    CameraErrorKind.OtherRecoverable,
    -> CameraState.InUse

    null -> when (status) {
        CameraStatus.PendingOpen -> CameraState.InUse
        CameraStatus.Open -> CameraState.Running(hasTorch)
        CameraStatus.Opening, CameraStatus.Closing, CameraStatus.Closed -> null
    }

    else -> CameraState.Failed(CameraFailure.Error)
}

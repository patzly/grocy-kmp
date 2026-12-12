package com.patrickzedler.grocy.core.scanner

/** A use case of the camera whose pictures follow the display, e.g. CameraX's `Preview`. */
internal fun interface RotationTarget {
    fun setTargetRotation(rotation: Int)
}

/**
 * Hands the display's rotation (`Surface.ROTATION_*`) to the camera's use cases. Turning the
 * device by 180° recreates no activity, so without it the preview and the frames to read would
 * stand on their head.
 */
internal class CameraRotation(initial: Int, private val targets: List<RotationTarget>) {
    private var rotation = initial

    fun update(rotation: Int) {
        if (rotation == this.rotation) return
        this.rotation = rotation
        targets.forEach { it.setTargetRotation(rotation) }
    }
}

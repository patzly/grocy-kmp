package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.pow

/**
 * Zoom and offset of a document scaled around its center. Saved, so rotating or folding keeps
 * them; the offset never moves the pages out of the window.
 */
internal class PdfZoomState(zoom: Float = 1f, offset: Offset = Offset.Zero) {
    var zoom by mutableFloatStateOf(zoom)
        private set
    var offset by mutableStateOf(offset)
        private set

    /** Zooms by [factor] and moves by [pan] within a window of [size]. */
    fun transform(factor: Float, pan: Offset, size: Size) {
        zoom = (zoom * factor).coerceIn(1f, MAX_ZOOM)
        offset = coercedOffset(offset + pan, size)
    }

    /**
     * Zooms by mouse wheel with Ctrl held: [wheelDelta] is the wheel's vertical scroll, away from
     * the user (negative) zooms in, a step of [WHEEL_STEP] per notch.
     */
    fun wheel(wheelDelta: Float, size: Size) {
        transform(WHEEL_STEP.pow(-wheelDelta), Offset.Zero, size)
    }

    /** Ctrl+Plus and Ctrl+Minus: one [KEY_STEP] in or out. */
    fun step(zoomIn: Boolean, size: Size) {
        transform(if (zoomIn) KEY_STEP else 1f / KEY_STEP, Offset.Zero, size)
    }

    /** Ctrl+0: back to the pages' width. */
    fun reset() {
        zoom = 1f
        offset = Offset.Zero
    }

    /** Keeps the offset within a window that changed to [size]. */
    fun coerceOffset(size: Size) {
        offset = coercedOffset(offset, size)
    }

    // Scaled around the center, the pages reach (zoom - 1) / 2 of the window beyond each edge
    private fun coercedOffset(offset: Offset, size: Size): Offset {
        if (zoom == 1f) return Offset.Zero
        val maxX = size.width * (zoom - 1f) / 2f
        val maxY = size.height * (zoom - 1f) / 2f
        return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
    }

    companion object {
        const val MAX_ZOOM = 4f
        const val WHEEL_STEP = 1.2f
        const val KEY_STEP = 1.25f

        val Saver: Saver<PdfZoomState, Any> = listSaver(
            save = { listOf(it.zoom, it.offset.x, it.offset.y) },
            restore = { PdfZoomState(it[0], Offset(it[1], it[2])) },
        )
    }
}

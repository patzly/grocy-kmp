package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

class PdfZoomStateTest {

    private val window = Size(400f, 800f)

    @Test
    fun saverRestoresZoomAndOffset() {
        val state = PdfZoomState(zoom = 2f, offset = Offset(30f, -40f))

        val saved = with(PdfZoomState.Saver) { SaverScope { true }.save(state) }!!
        val restored = PdfZoomState.Saver.restore(saved)!!

        assertEquals(2f to Offset(30f, -40f), restored.zoom to restored.offset)
    }

    @Test
    fun offsetIsClampedAfterResize() {
        val state = PdfZoomState(zoom = 2f, offset = Offset(180f, 350f))

        state.coerceOffset(Size(200f, 400f))

        assertEquals(Offset(100f, 200f), state.offset)
    }

    @Test
    fun panningStopsAtTheEdgeOfThePages() {
        val state = PdfZoomState(zoom = 2f)

        state.transform(factor = 1f, pan = Offset(-500f, 900f), size = window)

        assertEquals(Offset(-200f, 400f), state.offset)
    }

    @Test
    fun zoomOneResetsOffset() {
        val state = PdfZoomState(zoom = 2f, offset = Offset(50f, 50f))

        state.transform(factor = 0.25f, pan = Offset(10f, 10f), size = window)

        assertEquals(1f to Offset.Zero, state.zoom to state.offset)
    }

    @Test
    fun zoomStaysWithinItsLimits() {
        val state = PdfZoomState()

        state.transform(factor = 10f, pan = Offset.Zero, size = window)

        assertEquals(PdfZoomState.MAX_ZOOM, state.zoom)
    }

    @Test
    fun aNotchOfTheWheelAwayFromTheUserZoomsIn() {
        val state = PdfZoomState()

        state.wheel(wheelDelta = -1f, size = window)

        assertEquals(PdfZoomState.WHEEL_STEP, state.zoom)
    }

    @Test
    fun theWheelNeverZoomsOutBelowThePagesWidth() {
        val state = PdfZoomState(zoom = 1.5f, offset = Offset(50f, 50f))

        state.wheel(wheelDelta = 10f, size = window)

        assertEquals(1f to Offset.Zero, state.zoom to state.offset)
    }

    @Test
    fun theKeysZoomInStepsUpToTheMaximum() {
        val state = PdfZoomState()

        repeat(20) { state.step(zoomIn = true, size = window) }

        assertEquals(PdfZoomState.MAX_ZOOM, state.zoom)
    }

    @Test
    fun ctrlZeroGoesBackToThePagesWidth() {
        val state = PdfZoomState(zoom = 3f, offset = Offset(100f, -100f))

        state.reset()

        assertEquals(1f to Offset.Zero, state.zoom to state.offset)
    }
}

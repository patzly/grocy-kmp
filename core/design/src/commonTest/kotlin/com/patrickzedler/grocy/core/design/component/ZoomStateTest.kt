package com.patrickzedler.grocy.core.design.component

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

class ZoomStateTest {

    private val window = Size(400f, 800f)

    @Test
    fun saverRestoresZoomAndOffset() {
        val state = ZoomState(zoom = 2f, offset = Offset(30f, -40f))

        val saved = with(ZoomState.Saver) { SaverScope { true }.save(state) }!!
        val restored = ZoomState.Saver.restore(saved)!!

        assertEquals(2f to Offset(30f, -40f), restored.zoom to restored.offset)
    }

    @Test
    fun offsetIsClampedAfterResize() {
        val state = ZoomState(zoom = 2f, offset = Offset(180f, 350f))

        state.coerceOffset(Size(200f, 400f))

        assertEquals(Offset(100f, 200f), state.offset)
    }

    @Test
    fun panningStopsAtTheEdgeOfThePages() {
        val state = ZoomState(zoom = 2f)

        state.transform(factor = 1f, pan = Offset(-500f, 900f), size = window)

        assertEquals(Offset(-200f, 400f), state.offset)
    }

    @Test
    fun zoomOneResetsOffset() {
        val state = ZoomState(zoom = 2f, offset = Offset(50f, 50f))

        state.transform(factor = 0.25f, pan = Offset(10f, 10f), size = window)

        assertEquals(1f to Offset.Zero, state.zoom to state.offset)
    }

    @Test
    fun zoomStaysWithinItsLimits() {
        val state = ZoomState()

        state.transform(factor = 10f, pan = Offset.Zero, size = window)

        assertEquals(ZoomState.MAX_ZOOM, state.zoom)
    }

    @Test
    fun aNotchOfTheWheelAwayFromTheUserZoomsIn() {
        val state = ZoomState()

        state.wheel(wheelDelta = -1f, size = window)

        assertEquals(ZoomState.WHEEL_STEP, state.zoom)
    }

    @Test
    fun theWheelNeverZoomsOutBelowThePagesWidth() {
        val state = ZoomState(zoom = 1.5f, offset = Offset(50f, 50f))

        state.wheel(wheelDelta = 10f, size = window)

        assertEquals(1f to Offset.Zero, state.zoom to state.offset)
    }

    @Test
    fun theKeysZoomInStepsUpToTheMaximum() {
        val state = ZoomState()

        repeat(20) { state.step(zoomIn = true, size = window) }

        assertEquals(ZoomState.MAX_ZOOM, state.zoom)
    }

    @Test
    fun ctrlZeroGoesBackToThePagesWidth() {
        val state = ZoomState(zoom = 3f, offset = Offset(100f, -100f))

        state.reset()

        assertEquals(1f to Offset.Zero, state.zoom to state.offset)
    }

    @Test
    fun thePointUnderTheMouseStaysWhileTheWheelZooms() {
        val state = ZoomState()
        val mouse = Offset(300f, 100f)
        val before = contentPointUnder(state, mouse)

        state.wheel(wheelDelta = -2f, size = window, focus = mouse)

        assertOffsetEquals(before, contentPointUnder(state, mouse))
    }

    @Test
    fun thePointBetweenTheFingersStaysWhilePinching() {
        val state = ZoomState(zoom = 1.5f, offset = Offset(20f, -30f))
        val fingers = Offset(120f, 600f)
        val before = contentPointUnder(state, fingers)

        state.transform(factor = 1.6f, pan = Offset.Zero, size = window, focus = fingers)

        assertOffsetEquals(before, contentPointUnder(state, fingers))
    }

    @Test
    fun aDoubleTapZoomsInAtTheTapAndBackOut() {
        val state = ZoomState()
        val tap = Offset(250f, 500f)

        state.toggle(window, tap)
        val zoomedIn = state.zoom
        val point = contentPointUnder(state, tap)
        state.toggle(window, tap)

        assertEquals(ZoomState.DOUBLE_TAP_ZOOM, zoomedIn)
        assertOffsetEquals(contentPointUnder(ZoomState(), tap), point)
        assertEquals(1f to Offset.Zero, state.zoom to state.offset)
    }

    // Where on the unscaled content a point of the window shows, scaled around the center
    private fun contentPointUnder(state: ZoomState, point: Offset): Offset {
        val center = Offset(window.width / 2f, window.height / 2f)
        return center + (point - center - state.offset) / state.zoom
    }

    private fun assertOffsetEquals(expected: Offset, actual: Offset) {
        assertEquals(expected.x, actual.x, absoluteTolerance = 0.01f)
        assertEquals(expected.y, actual.y, absoluteTolerance = 0.01f)
    }
}

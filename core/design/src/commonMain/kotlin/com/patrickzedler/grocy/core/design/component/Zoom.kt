package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.zoom_in
import com.patrickzedler.grocy.core.resources.zoom_out
import com.patrickzedler.grocy.core.resources.zoom_reset
import kotlin.math.pow
import org.jetbrains.compose.resources.stringResource

/**
 * Zoom and offset of content scaled around its center by a `graphicsLayer`, 1 to [MAX_ZOOM]
 * times. The point under the fingers or the mouse stays where it is while zooming, the offset
 * never moves the content out of its window.
 */
@Stable
class ZoomState(zoom: Float = 1f, offset: Offset = Offset.Zero) {
    /** How many times larger the content is shown. */
    var zoom by mutableFloatStateOf(zoom)
        private set

    /** How far the scaled content is moved from the center. */
    var offset by mutableStateOf(offset)
        private set

    /** Whether the content is larger than its window, so dragging moves it. */
    val isZoomed: Boolean get() = zoom > 1f

    /**
     * Zooms by [factor] around [focus] (the window's center without one) and moves by [pan],
     * within a window of [size].
     */
    fun transform(factor: Float, pan: Offset, size: Size, focus: Offset? = null) {
        val newZoom = (zoom * factor).coerceIn(1f, MAX_ZOOM)
        val center = Offset(size.width / 2f, size.height / 2f)
        val fromCenter = (focus ?: center) - center
        // The content's point under the focus stays under it at the new zoom
        val kept = fromCenter - (fromCenter - offset) * (newZoom / zoom)
        zoom = newZoom
        offset = coercedOffset(kept + pan, size)
    }

    /**
     * Zooms by mouse wheel with Ctrl held: [wheelDelta] is the wheel's vertical scroll, away from
     * the user (negative) zooms in, a step of [WHEEL_STEP] per notch around the mouse at [focus].
     */
    fun wheel(wheelDelta: Float, size: Size, focus: Offset? = null) {
        transform(WHEEL_STEP.pow(-wheelDelta), Offset.Zero, size, focus)
    }

    /** Ctrl+Plus and Ctrl+Minus: one [KEY_STEP] in or out around the center. */
    fun step(zoomIn: Boolean, size: Size) {
        transform(if (zoomIn) KEY_STEP else 1f / KEY_STEP, Offset.Zero, size)
    }

    /** A double tap: [DOUBLE_TAP_ZOOM] times around [focus], or back to the window's size. */
    fun toggle(size: Size, focus: Offset) {
        if (isZoomed) reset() else transform(DOUBLE_TAP_ZOOM, Offset.Zero, size, focus)
    }

    /** Ctrl+0: back to the window's size. */
    fun reset() {
        zoom = 1f
        offset = Offset.Zero
    }

    /** Keeps the offset within a window that changed to [size]. */
    fun coerceOffset(size: Size) {
        offset = coercedOffset(offset, size)
    }

    // Scaled around the center, the content reaches (zoom - 1) / 2 of the window beyond each edge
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
        const val DOUBLE_TAP_ZOOM = 2f

        /** Saves zoom and offset, so rotating or folding keeps them. */
        val Saver: Saver<ZoomState, Any> = listSaver(
            save = { listOf(it.zoom, it.offset.x, it.offset.y) },
            restore = { ZoomState(it[0], Offset(it[1], it[2])) },
        )
    }
}

/** A [ZoomState] that survives configuration changes. */
@Composable
fun rememberZoomState(): ZoomState = rememberSaveable(saver = ZoomState.Saver) { ZoomState() }

/**
 * Lets [state] zoom what this modifier's `graphicsLayer` shows, like Google's viewers: two fingers
 * (and a trackpad's pinch, which arrives as two pointers) zoom and move, Ctrl and the mouse wheel
 * zoom around the mouse, a double tap zooms in or back, Ctrl+Plus, Ctrl+Minus and Ctrl+0 zoom
 * once focused and through the window's shortcuts, which list them. Zoomed in, the mouse drags
 * the content with the grab cursor; [panWithOneFinger] lets one finger move it too, where no list
 * scrolls below it.
 */
@Composable
fun Modifier.zoomable(state: ZoomState, panWithOneFinger: Boolean = false): Modifier {
    val holder = remember { SizeHolder() }
    val zoomIn = stringResource(Res.string.zoom_in)
    val zoomOut = stringResource(Res.string.zoom_out)
    val zoomReset = stringResource(Res.string.zoom_reset)
    fun zoom(action: ShortcutAction): Boolean {
        when (action) {
            ShortcutAction.ZoomIn -> state.step(zoomIn = true, holder.size)
            ShortcutAction.ZoomOut -> state.step(zoomIn = false, holder.size)
            ShortcutAction.ZoomReset -> state.reset()
            else -> return false
        }
        return true
    }
    KeyboardShortcutEffect(ShortcutAction.ZoomIn, zoomIn) { zoom(ShortcutAction.ZoomIn) }
    KeyboardShortcutEffect(ShortcutAction.ZoomOut, zoomOut) { zoom(ShortcutAction.ZoomOut) }
    KeyboardShortcutEffect(ShortcutAction.ZoomReset, zoomReset) { zoom(ShortcutAction.ZoomReset) }
    return this
        // A new window size keeps the zoomed content in it
        .onSizeChanged {
            holder.size = it.toSize()
            state.coerceOffset(holder.size)
        }
        // A mouse zooms with Ctrl and the wheel and, zoomed in, moves the content by dragging,
        // before a list below scrolls or drags it
        .pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull() ?: continue
                    val modifiers = event.keyboardModifiers
                    when {
                        event.type == PointerEventType.Scroll &&
                            (modifiers.isCtrlPressed || modifiers.isMetaPressed) -> {
                            state.wheel(change.scrollDelta.y, size.toSize(), change.position)
                            change.consume()
                        }
                        event.type == PointerEventType.Move &&
                            change.type == PointerType.Mouse &&
                            event.buttons.isPrimaryPressed &&
                            state.isZoomed -> {
                            state.transform(
                                factor = 1f,
                                pan = change.position - change.previousPosition,
                                size = size.toSize(),
                            )
                            change.consume()
                        }
                    }
                }
            }
        }
        .pointerHoverIcon(if (state.isZoomed) GrabPointerIcon else PointerIcon.Default)
        // Once Tab reached the content; the window's shortcuts do it otherwise
        .onKeyEvent { event -> shortcutActionOf(event)?.let(::zoom) ?: false }
        .pointerInput(state) {
            detectTapGestures(onDoubleTap = { state.toggle(size.toSize(), it) })
        }
        .pointerInput(state, panWithOneFinger) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val event = awaitPointerEvent()
                    val fingers = event.changes.count { it.pressed }
                    val moves = fingers >= 2 || panWithOneFinger && fingers == 1 && state.isZoomed
                    if (moves) {
                        state.transform(
                            factor = event.calculateZoom(),
                            pan = event.calculatePan(),
                            size = size.toSize(),
                            focus = event.calculateCentroid(useCurrent = true)
                                .takeIf { it.isSpecified },
                        )
                        event.changes.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
}

/** The size of the last layout for the key handlers, which run outside of it. */
private class SizeHolder {
    var size: Size = Size.Zero
}

/** The cursor over zoomed content that the mouse drags. */
internal expect val GrabPointerIcon: PointerIcon

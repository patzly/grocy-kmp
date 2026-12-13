package com.patrickzedler.grocy.core.design.component

import androidx.compose.animation.core.animate
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.split_action
import com.patrickzedler.grocy.core.resources.split_handle
import com.patrickzedler.grocy.core.resources.split_state
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Where the handle between two columns snaps to, as the first column's share of the width: half
 * and half first, like the panes of a list-detail layout, at the edges one column folded away.
 */
internal val SplitAnchors = listOf(1f / 2, 1f / 3, 2f / 3, 0f, 1f)

/** The anchors in their order on the screen, from the start edge. */
private val SplitAnchorsInOrder = SplitAnchors.sorted()

/**
 * The anchor an arrow key moves the handle to from [current], null at the edge; [towardsEnd] is
 * the reading direction's end, where the first column grows.
 */
internal fun neighbourSplit(current: Float, towardsEnd: Boolean): Float? {
    val index = SplitAnchorsInOrder.indexOf(current)
    if (index == -1) return SplitAnchors.first()
    return SplitAnchorsInOrder.getOrNull(if (towardsEnd) index + 1 else index - 1)
}

/**
 * Where a drag let go at [fraction] settles: the next anchor in the direction of a fling
 * ([flingDirection] 1 towards the end, -1 towards the start, 0 for none), else the nearest one.
 */
internal fun settledSplit(fraction: Float, flingDirection: Int): Float {
    val ahead = when {
        flingDirection > 0 -> SplitAnchorsInOrder.firstOrNull { it > fraction }
        flingDirection < 0 -> SplitAnchorsInOrder.lastOrNull { it < fraction }
        else -> null
    }
    return ahead ?: SplitAnchors.minBy { abs(it - fraction) }
}

/** The first column's share as whole percent, as the screen reader says it. */
internal fun splitPercent(fraction: Float): Int = (fraction * 100).roundToInt()

/** The anchor of a kept [percent], half and half for one that is none. */
internal fun splitAnchorOf(percent: Int): Float =
    SplitAnchors.firstOrNull { splitPercent(it) == percent } ?: SplitAnchors.first()

/**
 * How wide the first of two columns starts, [firstPercent] of the width (0 folds it away, 100
 * the second), and where the handle's new width goes, e.g. into the settings.
 */
@Immutable
class SplitLayout(val firstPercent: Int, val onFirstPercentChange: (Int) -> Unit) {
    companion object {
        /** Half and half each time, nothing kept. */
        val Default = SplitLayout(firstPercent = 50, onFirstPercentChange = {})
    }
}

/** The [SplitLayout] of every [SplitColumns], provided at the app's root. */
val LocalSplitLayout = staticCompositionLocalOf { SplitLayout.Default }

/**
 * Two columns side by side with Material's [VerticalDragHandle] in the [SplitSpacing] between
 * them, like the panes of a list-detail layout: as wide as [LocalSplitLayout] kept it, dragging,
 * the screen reader's actions or the arrow keys move it between the [SplitAnchors] (a column
 * folded away at the edges), each snap ticks and is kept.
 * [start] and [end] put the given modifier on their outermost layout. A vertical [hinge] (book
 * posture, window coordinates) that divides them fixes the split: one column on each half, no
 * handle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SplitColumns(
    modifier: Modifier = Modifier,
    hinge: Rect? = null,
    start: @Composable (Modifier) -> Unit,
    end: @Composable (Modifier) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val interactionSource = remember { MutableInteractionSource() }

    val splitLayout = LocalSplitLayout.current
    val onFirstPercentChange by rememberUpdatedState(splitLayout.onFirstPercentChange)
    var anchor by rememberSaveable { mutableFloatStateOf(splitAnchorOf(splitLayout.firstPercent)) }
    var fraction by remember { mutableFloatStateOf(anchor) }
    // Measured width the columns share, read by drags only
    val available = remember { FloatArray(1) { 1f } }
    val settling = remember { arrayOfNulls<Job>(1) }

    LaunchedEffect(Unit) {
        // Not for the initial anchor
        snapshotFlow { anchor }.drop(1).collect {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onFirstPercentChange(splitPercent(it))
        }
    }

    fun settleTo(target: Float) {
        anchor = target
        settling[0]?.cancel()
        settling[0] = scope.launch {
            animate(fraction, target, animationSpec = spec) { value, _ -> fraction = value }
        }
    }

    val handleLabel = stringResource(Res.string.split_handle)
    val stateText = stringResource(Res.string.split_state, splitPercent(anchor))
    val actions = SplitAnchors.filter { it != anchor }.map { target ->
        CustomAccessibilityAction(
            label = stringResource(Res.string.split_action, splitPercent(target)),
        ) {
            settleTo(target)
            true
        }
    }
    val flingVelocity = with(density) { FlingVelocity.toPx() }
    // Where the columns start in the window, to find the hinge between them
    var originX by remember { mutableFloatStateOf(Float.NaN) }

    Layout(
        modifier = if (hinge != null) {
            modifier.onPlaced { originX = it.positionInWindow().x }
        } else {
            modifier
        },
        content = {
            start(Modifier)
            end(Modifier)
            if (hinge == null) VerticalDragHandle(
                modifier = Modifier
                    .draggable(
                        state = rememberDraggableState { delta ->
                            fraction = (fraction + delta / available[0]).coerceIn(
                                SplitAnchorsInOrder.first(),
                                SplitAnchorsInOrder.last(),
                            )
                        },
                        orientation = Orientation.Horizontal,
                        interactionSource = interactionSource,
                        reverseDirection = isRtl,
                        onDragStarted = { settling[0]?.cancel() },
                        onDragStopped = { velocity ->
                            val direction = when {
                                velocity >= flingVelocity -> 1
                                velocity <= -flingVelocity -> -1
                                else -> 0
                            }
                            settleTo(settledSplit(fraction, direction))
                        },
                    )
                    .focusable(interactionSource = interactionSource)
                    .onKeyEvent { event ->
                        val towardsEnd = when (event.key) {
                            Key.DirectionRight -> !isRtl
                            Key.DirectionLeft -> isRtl
                            else -> return@onKeyEvent false
                        }
                        if (event.type == KeyEventType.KeyDown) {
                            neighbourSplit(anchor, towardsEnd)?.let(::settleTo)
                        }
                        true
                    }
                    .semantics(mergeDescendants = true) {
                        contentDescription = handleLabel
                        stateDescription = stateText
                        customActions = actions
                    }
                    .resizeCursor()
                    .minimumInteractiveComponentSize(),
                interactionSource = interactionSource,
            )
        },
    ) { measurables, constraints ->
        val spacing = SplitSpacing.roundToPx()
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val hingeSplit = hinge?.takeUnless { originX.isNaN() }?.let {
            hingeSplit(originX, width.toFloat(), it.left, it.right, spacing.toFloat())
        }
        if (hingeSplit != null) {
            val left = hingeSplit.first.roundToInt()
            val right = hingeSplit.second.roundToInt()
            val (startWidth, endWidth) = if (isRtl) right to left else left to right
            val startColumn = measurables[0].measure(Constraints.fixed(startWidth, height))
            val endColumn = measurables[1].measure(Constraints.fixed(endWidth, height))
            val (leftColumn, rightColumn) =
                if (isRtl) endColumn to startColumn else startColumn to endColumn
            return@Layout layout(width, height) {
                leftColumn.place(0, 0)
                rightColumn.place(width - right, 0)
            }
        }
        val shared = (width - spacing).coerceAtLeast(0)
        available[0] = shared.coerceAtLeast(1).toFloat()
        val startWidth = (shared * fraction).roundToInt()
        val endWidth = shared - startWidth
        // A column folded away is not placed, so neither focus nor screen readers reach it
        val startColumn = measurables[0].measure(Constraints.fixed(startWidth, height))
            .takeIf { startWidth > 0 }
        val endColumn = measurables[1].measure(Constraints.fixed(endWidth, height))
            .takeIf { endWidth > 0 }
        // None while a hinge is known, until the columns know where they lie
        val handle = measurables.getOrNull(2)
            ?.measure(Constraints(maxWidth = width, maxHeight = height))
        layout(width, height) {
            startColumn?.placeRelative(0, 0)
            endColumn?.placeRelative(startWidth + spacing, 0)
            // Last, so its touch target lies above the columns' edges
            handle?.placeRelative(
                x = startWidth + (spacing - handle.width) / 2,
                y = (height - handle.height) / 2,
            )
        }
    }
}

/** The space between two columns, Material's spacer between panes. */
internal val SplitSpacing = 24.dp

// A drag let go faster than this goes on to the next anchor
private val FlingVelocity = 400.dp

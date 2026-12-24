package com.patrickzedler.grocy.core.design.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ScrollIndicatorState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.interactiveScrollbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Material's interactive scrollbar for the vertical scrolling of [state], drawn over the end edge
 * of this node: no visible track, only a thin round thumb in Material's outline at 70 %, shown
 * while scrolling or hovered. Dragging the thumb scrolls, pressing beside it jumps there; while
 * hovered, pressed or dragged the thumb grows from [ScrollbarThickness] to
 * [GrabbedScrollbarThickness].
 * Apply it before the scrolling modifier, so it spans the viewport and not the content.
 * The thumb keeps the same distance from the top and bottom as from the end edge; rounded
 * corners of a clipping parent (panes, menus) cover it there. [endInset] moves it away from this
 * node's end edge, a negative one into the padding beside this node.
 * A lazy list's thumb keeps its length while scrolling ([LazyListScrollIndicatorState]).
 */
@Composable
fun Modifier.verticalScrollbar(
    state: ScrollableState,
    endInset: Dp = ScrollbarInset,
): Modifier {
    val lazyIndicatorState = remember(state) {
        (state as? LazyListState)?.let(::LazyListScrollIndicatorState)
    }
    return scrollbar(
        state = state,
        indicatorState = lazyIndicatorState ?: state.scrollIndicatorState,
        orientation = Orientation.Vertical,
        crossAxisInset = endInset,
        scrollTo = lazyIndicatorState?.let { it::scrollTo },
    )
}

/**
 * [verticalScrollbar] for sideways scrolling: the thumb along the bottom edge of this node, e.g.
 * for unwrapped text. Rows of chips have none.
 */
@Composable
fun Modifier.horizontalScrollbar(state: ScrollableState): Modifier = scrollbar(
    state = state,
    indicatorState = state.scrollIndicatorState,
    orientation = Orientation.Horizontal,
    crossAxisInset = ScrollbarInset,
    scrollTo = null,
)

/** [scrollTo] scrolls to a fraction of the way; by default by the pixels [indicatorState] tells. */
@Composable
private fun Modifier.scrollbar(
    state: ScrollableState,
    indicatorState: ScrollIndicatorState?,
    orientation: Orientation,
    crossAxisInset: Dp,
    scrollTo: (suspend (fraction: Float) -> Unit)?,
): Modifier {
    val scope = rememberCoroutineScope()
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val dragged by interactions.collectIsDraggedAsState()
    val thickness by animateDpAsState(
        targetValue = if (hovered || pressed || dragged) {
            GrabbedScrollbarThickness
        } else {
            ScrollbarThickness
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "scrollbar thickness",
    )
    if (indicatorState == null) return this
    val onScroll: (Float) -> Unit = { fraction ->
        scope.launch {
            if (scrollTo != null) {
                scrollTo(fraction)
            } else {
                state.scrollBy(indicatorState.scrollDeltaTo(fraction).toFloat())
            }
        }
    }
    return interactiveScrollbar(
        state = indicatorState,
        orientation = orientation,
        onThumbDrag = onScroll,
        onTrackPress = onScroll,
        thickness = thickness,
        mainAxisTrackInset = ScrollbarInset,
        crossAxisTrackInset = crossAxisInset,
        thumbInteractionSource = interactions,
    )
}

/** The pixels to scroll from the current offset to [fraction] of the way to the end. */
internal fun ScrollIndicatorState.scrollDeltaTo(fraction: Float): Int {
    val max = (contentSize - viewportSize).coerceAtLeast(0)
    return (fraction.coerceIn(0f, 1f) * max).toInt() - scrollOffset
}

internal val ScrollbarThickness = 4.dp

// While hovered, pressed or dragged, Material's default
internal val GrabbedScrollbarThickness = 8.dp

// From the edges of the scrolling area
internal val ScrollbarInset = 2.dp

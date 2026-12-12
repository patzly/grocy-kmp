package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material's scrollbar for the vertical scrolling of [state], drawn over the end edge of this
 * node: no visible track, only a thin round thumb in Material's outline at 70 %, shown while
 * scrolling.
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
    val indicatorState = lazyIndicatorState ?: state.scrollIndicatorState ?: return this
    return nonInteractiveScrollbar(
        state = indicatorState,
        orientation = Orientation.Vertical,
        thickness = ScrollbarThickness,
        mainAxisTrackInset = ScrollbarInset,
        crossAxisTrackInset = endInset,
    )
}

/**
 * [verticalScrollbar] for sideways scrolling: the thumb along the bottom edge of this node,
 * [bottomInset] above it, e.g. for rows of chips and unwrapped text a mouse cannot scroll
 * sideways.
 */
@Composable
fun Modifier.horizontalScrollbar(
    state: ScrollableState,
    bottomInset: Dp = ScrollbarInset,
): Modifier {
    val indicatorState = state.scrollIndicatorState ?: return this
    return nonInteractiveScrollbar(
        state = indicatorState,
        orientation = Orientation.Horizontal,
        thickness = ScrollbarThickness,
        mainAxisTrackInset = ScrollbarInset,
        crossAxisTrackInset = bottomInset,
    )
}

internal val ScrollbarThickness = 4.dp

// From the edges of the scrolling area
internal val ScrollbarInset = 3.dp

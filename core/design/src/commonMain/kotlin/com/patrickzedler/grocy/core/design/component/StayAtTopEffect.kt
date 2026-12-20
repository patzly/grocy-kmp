package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Keeps a list that shows its beginning there when items appear above the others, e.g. a warning
 * whose state is read after the first frame: lazy lists hold on to the first visible item by its
 * key, which leaves new ones out of sight above it. [leadingItems] are those that come and go. A
 * list the user scrolled stays where it is.
 */
@Composable
fun StayAtTopEffect(listState: LazyListState, leadingItems: List<Any>) {
    // Runs before the list is measured with the new items, so it never shows the wrong place
    DisposableEffect(listState, leadingItems) {
        if (isAtTop(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)) {
            listState.requestScrollToItem(0)
        }
        onDispose {}
    }
}

/** Whether a list shows its very beginning, by its first visible item and how far it is cut. */
internal fun isAtTop(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int): Boolean =
    firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0

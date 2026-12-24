package com.patrickzedler.grocy.core.forms

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.data.util.RefreshError
import com.patrickzedler.grocy.core.data.util.RefreshState
import com.patrickzedler.grocy.core.design.component.FieldPlacement
import com.patrickzedler.grocy.core.design.component.LocalFieldPlacement
import com.patrickzedler.grocy.core.design.component.RoundedTextField
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.insetItem
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_clear
import com.patrickzedler.grocy.core.resources.action_retry
import com.patrickzedler.grocy.core.resources.action_search
import com.patrickzedler.grocy.core.resources.data_load_failed
import com.patrickzedler.grocy.core.resources.data_offline
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import com.patrickzedler.grocy.core.scanner.BarcodeScanner
import com.patrickzedler.grocy.core.scanner.ExternalScanEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Disabled objects are greyed out like Grocy's muted rows. */
const val DisabledAlpha = 0.6f

/**
 * The search below the filter chips, a segmented item of its own that springs open from its top
 * edge, so it can be focused (keyboard included) right away without scrolling the list.
 *
 * @param scannable a list of products, whose search finds barcodes: a camera button scans the code
 *   to search for, and the codes of a hardware scanner go there while the search is open.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun LazyListScope.searchItem(
    isVisible: Boolean,
    state: TextFieldState,
    onCloseClick: () -> Unit,
    scannable: Boolean = false,
) {
    insetItem(key = "search") {
        // Group spacing around the search, which springs open below the chips
        Column(Modifier.padding(top = SearchSpacing)) {
            val motionScheme = MaterialTheme.motionScheme
            AnimatedVisibility(
                visible = isVisible,
                // From the top: the focused field then lies in view while it grows, so focusing
                // it right away (keyboard included) does not scroll the list
                enter = expandVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(motionScheme.defaultEffectsSpec()),
            ) {
                SearchField(
                    state = state,
                    onCloseClick = onCloseClick,
                    scannable = scannable,
                    // The keyboard closes with the start of the closing, not after it
                    isClosing = transition.targetState != EnterExitState.Visible,
                    modifier = Modifier.padding(
                        top = ListItemDefaults.SegmentedGap,
                        bottom = SearchSpacing + ListItemDefaults.SegmentedGap,
                    ),
                )
            }
        }
    }
}

/**
 * Opens the search at the top of the list, once the list scrolled up: a search opened while
 * scrolling took the focus when the list passed it, and bringing the field into view stopped
 * the scrolling short of the top.
 */
fun CoroutineScope.showSearchAtTop(listState: LazyListState, showSearch: () -> Unit) {
    launch {
        try {
            listState.animateScrollToItem(0)
        } finally {
            showSearch()
        }
    }
}

/**
 * The space below the filter chips of a list without search: the same group gap that the
 * closed [searchItem] leaves.
 */
fun LazyListScope.filterGapItem() {
    insetItem(key = "filter-gap") {
        Spacer(Modifier.height(SearchSpacing))
    }
}

/** True once the start screen's download finished: empty tables are then really empty. */
val LocalEverythingDownloaded = compositionLocalOf { false }

/** Whether an empty list can say so at once, no download has to tell first. */
internal fun isEmptyListKnown(
    hasData: Boolean,
    storedByStart: Boolean,
    isEverythingDownloaded: Boolean,
    loadedOnce: Boolean = false,
): Boolean = hasData || loadedOnce || (storedByStart && isEverythingDownloaded)

/**
 * Whether the pull to refresh indicator shows the running download: always, except while an empty
 * list waits for its first one, which [emptyListItem] shows in place of the list.
 */
@Composable
fun RefreshState.showsPullIndicator(hasData: Boolean, storedByStart: Boolean = false): Boolean =
    isRefreshing &&
        isEmptyListKnown(hasData, storedByStart, LocalEverythingDownloaded.current, loadedOnce)

/**
 * What an empty list shows instead of its items: the first download, its failure, or that
 * nothing (or nothing matching the filters) exists.
 *
 * @param storedByStart the start screen downloads this list too, so an empty list shows at once
 *   that nothing exists, while its own download runs in the background.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun LazyListScope.emptyListItem(
    hasData: Boolean,
    refresh: RefreshState,
    emptyText: @Composable () -> String,
    filteredEmptyText: @Composable () -> String,
    onRetryClick: () -> Unit,
    storedByStart: Boolean = false,
) {
    insetItem(key = "empty state") {
        val isKnown = isEmptyListKnown(
            hasData,
            storedByStart,
            LocalEverythingDownloaded.current,
            refresh.loadedOnce,
        )
        when {
            !isKnown && refresh.isRefreshing -> Box(
                Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }

            !isKnown && refresh.error != null -> MessageItem(
                text = stringResource(
                    if (refresh.error == RefreshError.OFFLINE) {
                        Res.string.data_offline
                    } else {
                        Res.string.data_load_failed
                    },
                ),
                actionText = stringResource(Res.string.action_retry),
                onActionClick = onRetryClick,
            )

            else -> MessageItem(text = if (hasData) filteredEmptyText() else emptyText())
        }
    }
}

@Composable
private fun SearchField(
    state: TextFieldState,
    onCloseClick: () -> Unit,
    scannable: Boolean,
    isClosing: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val scan = remember(state) { SearchScan(state) }
    LaunchedEffect(isClosing) {
        if (isClosing) {
            focusManager.clearFocus()
            scan.close()
        } else {
            focusRequester.requestFocus()
        }
    }
    ExternalScanEffect(enabled = scannable && !isClosing) { scan.onScanned(it) }

    Column(modifier = modifier.fillMaxWidth()) {
        // The camera below is a container of its own, with the field's room before it
        CompositionLocalProvider(
            LocalFieldPlacement provides FieldPlacement(reservesSupportingLine = scan.isOpen),
        ) {
            RoundedTextField(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        // Escape leaves the search like closing it with its button
                        val isEscape = event.key == Key.Escape
                        if (isEscape && event.type == KeyEventType.KeyDown) onCloseClick()
                        isEscape
                    },
                label = { Text(stringResource(Res.string.action_search)) },
                trailingIcon = {
                    Row {
                        if (scannable) {
                            ScannerToggleButton(isScannerOpen = scan.isOpen, onClick = scan::toggle)
                        }
                        IconButton(
                            onClick = {
                                haptic.confirm()
                                onCloseClick()
                            },
                            modifier = Modifier.clickCursor(),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_close),
                                contentDescription = stringResource(Res.string.action_clear),
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                // The list filters while typing, the action only makes room to see it
                onKeyboardAction = { focusManager.clearFocus() },
            )
        }
        if (scannable && scan.isOpen) {
            ScannerBackHandler(onClose = scan::toggle)
            SegmentedContainer(index = 0, count = 1) {
                BarcodeScanner(
                    onBarcodeScanned = { scan.onScanned(it.value) },
                    shape = MaterialTheme.shapes.small,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}

/**
 * The camera of a [searchItem] of products: a scanned code becomes the search, which finds its
 * product, and the camera closes so the list shows it.
 */
@Stable
internal class SearchScan(private val state: TextFieldState) {
    var isOpen by mutableStateOf(false)
        private set

    fun toggle() {
        isOpen = !isOpen
    }

    fun close() {
        isOpen = false
    }

    fun onScanned(code: String) {
        state.setTextAndPlaceCursorAtEnd(code.trim())
        isOpen = false
    }
}

/** A message in a container of its own, e.g. why a page has nothing to show, with a button. */
@Composable
fun MessageItem(
    text: String,
    actionText: String? = null,
    onActionClick: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current

    SegmentedContainer(index = 0, count = 1) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (actionText != null) {
            Button(
                onClick = {
                    haptic.confirm()
                    onActionClick()
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 16.dp)
                    .clickCursor(),
            ) {
                Text(actionText)
            }
        }
    }
}

// The list puts the segmented gap between items: chips, gap, this, gap, items make a group gap
private val SearchSpacing =
    SegmentedListDefaults.GroupSpacing - ListItemDefaults.SegmentedGap * 2

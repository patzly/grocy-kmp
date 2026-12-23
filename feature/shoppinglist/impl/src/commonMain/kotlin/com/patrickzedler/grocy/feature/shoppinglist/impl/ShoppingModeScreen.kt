@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonDefaults.IconButtonWidthOption
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.patrickzedler.grocy.core.data.util.RefreshState
import com.patrickzedler.grocy.core.design.component.AppBarIconButton
import com.patrickzedler.grocy.core.design.component.AppBarMenuItem
import com.patrickzedler.grocy.core.design.component.ItemAnimation
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedListScreen
import com.patrickzedler.grocy.core.design.component.SyncIndicator
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.edgeToEdgeItem
import com.patrickzedler.grocy.core.design.component.insetItem
import com.patrickzedler.grocy.core.design.component.insetItems
import com.patrickzedler.grocy.core.design.component.smallIconButtonSize
import com.patrickzedler.grocy.core.forms.ChipSize
import com.patrickzedler.grocy.core.forms.LocalChipSize
import com.patrickzedler.grocy.core.forms.ProductThumbnailButton
import com.patrickzedler.grocy.core.forms.emptyListItem
import com.patrickzedler.grocy.core.forms.filterGapItem
import com.patrickzedler.grocy.core.forms.showsPullIndicator
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingModeSettings
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.formatCurrency
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.action_collapse
import com.patrickzedler.grocy.core.resources.action_expand
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import com.patrickzedler.grocy.core.resources.ic_rounded_expand_more
import com.patrickzedler.grocy.core.resources.shopping_list_empty
import com.patrickzedler.grocy.core.resources.shopping_list_empty_filtered
import com.patrickzedler.grocy.core.resources.shopping_mode
import com.patrickzedler.grocy.core.resources.shopping_mode_auto_sync
import com.patrickzedler.grocy.core.resources.shopping_mode_settings
import com.patrickzedler.grocy.core.resources.stock_overview_total_value
import com.patrickzedler.grocy.core.ui.KeepScreenOn
import com.patrickzedler.grocy.core.ui.RefreshErrorEffect
import com.patrickzedler.grocy.core.ui.ShowWhenLocked
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The shopping mode, for the store: the shown shopping list in large type, a tap checks an item
 * off (offline too), done items move into a "Done" group at the end with the setting, the
 * list's total value below it. With auto sync the list is downloaded every few seconds while
 * the screen is visible, so everyone shopping together sees what the others checked off. List,
 * status filter and table options are the shopping list's chips; no search, no toolbar. The
 * screen stays on while shown if the user wants it. Each group can be collapsed with the arrow
 * at the end of its title.
 */
@Composable
internal fun ShoppingModeScreen(
    viewModel: ShoppingModeViewModel,
    onCloseClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    // What happens on the list needs no notification while the user is looking at it
    LifecycleStartEffect(viewModel) {
        viewModel.setOnScreen(true)
        onStopOrDispose { viewModel.setOnScreen(false) }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refresh by viewModel.refresh.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val size = ShoppingModeSize.of(settings)
    val snackbarHostState = remember { SnackbarHostState() }

    KeepScreenOn(enabled = settings?.keepScreenOn == true)
    ShowWhenLocked(enabled = settings?.showWhenLocked == true)
    // Only while visible: a list in the background needs no downloads
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.syncWhileShown() }
    }
    RefreshErrorEffect(
        error = refresh.error,
        hasData = state?.hasData == true,
        snackbarHostState = snackbarHostState,
        onErrorShown = viewModel::onErrorShown,
    )

    // The group whose arrow was tapped last, while its items move in or out
    var toggle by remember { mutableStateOf<GroupToggle?>(null) }
    LaunchedEffect(toggle) {
        if (toggle != null) {
            delay((GROUP_FADE_MILLIS + GROUP_MOVE_MILLIS).toLong())
            toggle = null
        }
    }

    val shownPicture = rememberShownPicture()
    ShownPictureViewer(shownPicture, viewModel.pictures)

    val current = state
    SegmentedListScreen(
        title = stringResource(Res.string.shopping_mode),
        modifier = modifier,
        pane = pane,
        navigationIcon = {
            AppBarIconButton(
                painter = painterResource(Res.drawable.ic_rounded_close),
                contentDescription = stringResource(Res.string.action_close),
                onClick = onCloseClick,
            )
        },
        actionMenuGroups = listOf(
            listOfNotNull(
                settings?.let {
                    AppBarMenuItem(
                        text = stringResource(Res.string.shopping_mode_auto_sync),
                        checked = it.autoSync,
                        onClick = { viewModel.setAutoSync(!it.autoSync) },
                    )
                },
                AppBarMenuItem(
                    text = stringResource(Res.string.shopping_mode_settings),
                    onClick = onSettingsClick,
                ),
            ),
        ),
        snackbarHostState = snackbarHostState,
        // The first download shows its own indicator in the empty list
        isRefreshing = refresh.showsPullIndicator(current?.hasData == true, storedByStart = true),
        onRefresh = viewModel::refresh,
        itemSpacing = ListItemDefaults.SegmentedGap,
    ) {
        if (current == null) return@SegmentedListScreen
        edgeToEdgeItem(key = "filters") { contentPadding ->
            CompositionLocalProvider(LocalChipSize provides size.chips) {
                ShoppingListFilterBar(
                    state = current,
                    onListSelect = viewModel::selectList,
                    onStatusChange = viewModel::setStatus,
                    onGroupingChange = viewModel::setGrouping,
                    onSortChange = viewModel::setSort,
                    onFieldShownChange = viewModel::setFieldShown,
                    onClearClick = viewModel::clearFilter,
                    contentPadding = contentPadding,
                )
            }
        }
        // No search, but the same group gap below the chips as the shopping list
        filterGapItem()
        shoppingModeRows(
            state = current,
            size = size,
            refresh = refresh,
            collapsedGroups = viewModel.collapsedGroups,
            toggle = toggle,
            onToggleDone = viewModel::toggleDone,
            onShowPicture = shownPicture::show,
            loadThumbnail = viewModel.pictures::thumbnail,
            onToggleGroup = { title ->
                toggle = GroupToggle(title, collapsing = title !in viewModel.collapsedGroups)
                viewModel.toggleGroup(title)
            },
            onRetryClick = viewModel::refresh,
        )
        current.totalValue?.takeIf { !current.isEmpty }?.let { value ->
            insetItem(key = "total", animate = true, animation = itemAnimation(toggle, false)) {
                Text(
                    text = stringResource(
                        Res.string.stock_overview_total_value,
                        formatCurrency(value, current.currency, current.priceDecimals),
                    ),
                    style = size.totalStyle,
                    modifier = Modifier.padding(top = GroupTitleTopPadding),
                )
            }
        }
    }
}

private fun LazyListScope.shoppingModeRows(
    state: ShoppingListUiState,
    size: ShoppingModeSize,
    refresh: RefreshState,
    collapsedGroups: Set<ShoppingListGroupTitle>,
    toggle: GroupToggle?,
    onToggleDone: (ShoppingListRow) -> Unit,
    onShowPicture: (ShoppingListRow) -> Unit,
    loadThumbnail: suspend (fileName: String) -> ByteArray?,
    onToggleGroup: (ShoppingListGroupTitle) -> Unit,
    onRetryClick: () -> Unit,
) {
    if (state.isEmpty) {
        emptyListItem(
            // Without a filter an empty list means nothing is on it
            hasData = state.hasData && state.status != null,
            storedByStart = true,
            refresh = refresh,
            emptyText = { stringResource(Res.string.shopping_list_empty) },
            filteredEmptyText = { stringResource(Res.string.shopping_list_empty_filtered) },
            onRetryClick = onRetryClick,
        )
        return
    }
    val style = ShoppingListRowStyle(
        fields = state.fields,
        currency = state.currency,
        priceDecimals = state.priceDecimals,
        hasStock = state.config.stock,
    )
    val othersAnimation = itemAnimation(toggle, false)
    state.groups.forEachIndexed { groupIndex, group ->
        val title = group.title
        val collapsed = title != null && title in collapsedGroups
        if (title != null) {
            // Titles and rows move with a spring when items change groups, e.g. into "Done"
            insetItem(
                key = "group-$title",
                contentType = "groupTitle",
                animate = true,
                animation = othersAnimation,
            ) {
                ShoppingModeGroupTitle(
                    text = groupTitleText(title),
                    size = size,
                    expanded = !collapsed,
                    onToggle = { onToggleGroup(title) },
                    isFirst = groupIndex == 0,
                )
            }
        }
        if (collapsed) return@forEachIndexed
        insetItems(
            items = group.rows.withIndex().toList(),
            key = { it.value.id },
            contentType = { "item" },
            animate = true,
            animation = itemAnimation(toggle, toggle != null && toggle.title == title),
        ) { (index, row) ->
            ShoppingModeRowItem(
                row = row,
                style = style,
                size = size,
                sync = state.syncStates[row.id],
                index = index,
                count = group.rows.size,
                onToggleDone = { onToggleDone(row) },
                onShowPicture = { onShowPicture(row) },
                loadThumbnail = loadThumbnail,
            )
        }
    }
}

/** The arrow of the group [title] was tapped to collapse it ([collapsing]) or expand it. */
private data class GroupToggle(val title: ShoppingListGroupTitle, val collapsing: Boolean)

/**
 * How an item moves while a group collapses or expands, null outside of that for the default
 * springs. Like the answers of the help dialog nothing is cut off on the way: a group that
 * expands makes room first, then its items fade in; one that collapses fades its items out
 * first, then the items below it move up.
 */
private fun itemAnimation(toggle: GroupToggle?, ofToggledGroup: Boolean): ItemAnimation? {
    if (toggle == null) return null
    val move = tween<IntOffset>(
        durationMillis = GROUP_MOVE_MILLIS,
        delayMillis = if (toggle.collapsing) GROUP_FADE_MILLIS else 0,
        easing = FastOutSlowInEasing,
    )
    val fadeIn = if (ofToggledGroup) {
        tween<Float>(GROUP_FADE_MILLIS, delayMillis = GROUP_MOVE_MILLIS)
    } else {
        DefaultFade
    }
    val fadeOut = if (ofToggledGroup) tween<Float>(GROUP_FADE_MILLIS) else DefaultFade
    return ItemAnimation(fadeIn = fadeIn, placement = move, fadeOut = fadeOut)
}

// The fade of animateItem's defaults
private val DefaultFade = spring<Float>(stiffness = Spring.StiffnessMediumLow)

private const val GROUP_MOVE_MILLIS = 300
private const val GROUP_FADE_MILLIS = 150

/**
 * The title of a group of the shopping mode with an arrow at its end that collapses the group
 * or expands it again; the arrow turns with it. The same space above and below it. A tap
 * anywhere on the title works like the arrow, whose ripple shows it; screen readers and the
 * keyboard reach the arrow itself.
 */
@Composable
private fun ShoppingModeGroupTitle(
    text: String,
    size: ShoppingModeSize,
    expanded: Boolean,
    onToggle: () -> Unit,
    isFirst: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    val toggle by rememberUpdatedState {
        haptic.confirm()
        onToggle()
    }
    val buttonInteractions = remember { MutableInteractionSource() }
    var buttonSize by remember { mutableStateOf(IntSize.Zero) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickCursor()
            .pointerInput(buttonInteractions) {
                detectTapGestures(
                    onPress = {
                        showPress(
                            interactions = buttonInteractions,
                            center = { buttonSize.center.toOffset() },
                            awaitRelease = { tryAwaitRelease() },
                        )
                    },
                    onTap = { toggle() },
                )
            }
            .padding(
                // Below the chips the filter gap is room enough
                top = if (isFirst) 0.dp else GroupTitleVerticalPadding,
                bottom = GroupTitleVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = size.groupTitleStyle,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(
            onClick = toggle,
            modifier = smallIconButtonSize(IconButtonWidthOption.Narrow)
                .clickCursor()
                .onSizeChanged { buttonSize = it },
            shapes = IconButtonDefaults.shapes(),
            interactionSource = buttonInteractions,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_expand_more),
                contentDescription = stringResource(
                    if (expanded) Res.string.action_collapse else Res.string.action_expand,
                ),
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

/**
 * Shows a press elsewhere as a press of the button with [interactions] at [center], like a
 * clickable does: only after a short delay, so scrolling over it shows none, but always for a
 * tap released before. [awaitRelease] is true for a release, false for a cancelled gesture.
 */
internal suspend fun showPress(
    interactions: MutableInteractionSource,
    center: () -> Offset,
    awaitRelease: suspend () -> Boolean,
): Unit = coroutineScope {
    val shown = async {
        delay(TAP_INDICATION_DELAY_MILLIS)
        PressInteraction.Press(center()).also { interactions.emit(it) }
    }
    val released = awaitRelease()
    val press = if (shown.isCompleted) {
        shown.await()
    } else {
        shown.cancel()
        if (released) PressInteraction.Press(center()).also { interactions.emit(it) } else null
    }
    if (press != null) {
        interactions.emit(
            if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press),
        )
    }
}

// The tap timeout after which a clickable in a scrolling list shows its press
private const val TAP_INDICATION_DELAY_MILLIS = 100L

/**
 * A row of the shopping mode: the checkbox shows whether the item is done, a tap anywhere checks
 * it off or on again; the title in headline small wraps instead of being cut off, struck
 * through once done; note and chips large below it. Only the picture at its end, if shown, does
 * something else: a tap on it shows it large. In [ShoppingModeSize.LIST] it has the shopping
 * list's sizes and no checkbox, the struck through title shows what is done.
 */
@Composable
private fun ShoppingModeRowItem(
    row: ShoppingListRow,
    style: ShoppingListRowStyle,
    size: ShoppingModeSize,
    sync: SyncState?,
    index: Int,
    count: Int,
    onToggleDone: () -> Unit,
    onShowPicture: () -> Unit,
    loadThumbnail: suspend (fileName: String) -> ByteArray?,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val supportingContent = supporting(row, style)
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onToggleDone()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(row.done)
            }
            .clickCursor(),
        leadingContent = if (size.hasCheckbox) {
            {
                LeadingTrailingContentWrapper {
                    // The item handles the tap, the checkbox only shows the state
                    Checkbox(checked = row.done, onCheckedChange = null)
                }
            }
        } else {
            null
        },
        trailingContent = style.pictureOf(row)?.let { fileName ->
            { ProductThumbnailButton(fileName, loadThumbnail, onShowPicture) }
        },
        supportingContent = supportingContent?.let { content ->
            when (size) {
                ShoppingModeSize.LARGE -> {
                    {
                        CompositionLocalProvider(LocalChipSize provides ChipSize.LARGE) {
                            ProvideTextStyle(MaterialTheme.typography.titleMedium, content)
                        }
                    }
                }
                ShoppingModeSize.LIST -> content
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = row.title,
                modifier = Modifier.weight(1f, fill = false),
                style = size.titleStyle,
                // Grocy writes notes in italics
                fontStyle = if (row.productId == null) FontStyle.Italic else null,
                textDecoration = if (row.done) TextDecoration.LineThrough else null,
                color = if (row.done) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    LocalContentColor.current
                },
            )
            when (size) {
                ShoppingModeSize.LARGE -> SyncIndicator(sync, iconSize = SyncIconSize)
                ShoppingModeSize.LIST -> SyncIndicator(sync)
            }
        }
    }
}

// The list puts the segmented gap between its items, the title adds the rest of a group gap
private val GroupTitleTopPadding =
    SegmentedListDefaults.GroupSpacing - ListItemDefaults.SegmentedGap

// The arrow's touch target already puts space around the title's text
private val GroupTitleVerticalPadding = 4.dp

// As large as the icons of the larger text
private val SyncIconSize = 24.dp

/**
 * The sizes of the shopping mode: [LARGE] to read at arm's length, [LIST] the shopping list's
 * ("Use smaller text"), without checkboxes, to see more items at once.
 */
internal enum class ShoppingModeSize(val chips: ChipSize, val hasCheckbox: Boolean) {
    LARGE(ChipSize.LARGE, hasCheckbox = true),
    LIST(ChipSize.DEFAULT, hasCheckbox = false),
    ;

    companion object {
        /** Large until the settings are read, which is how most open it. */
        fun of(settings: ShoppingModeSettings?): ShoppingModeSize =
            if (settings?.smallerText == true) LIST else LARGE
    }
}

// The list's title is the item's default text, its group titles are GroupTitle's
private val ShoppingModeSize.titleStyle: TextStyle
    @Composable get() = when (this) {
        ShoppingModeSize.LARGE -> MaterialTheme.typography.headlineSmall
        ShoppingModeSize.LIST -> LocalTextStyle.current
    }

private val ShoppingModeSize.groupTitleStyle: TextStyle
    @Composable get() = when (this) {
        ShoppingModeSize.LARGE -> MaterialTheme.typography.titleLargeEmphasized
        ShoppingModeSize.LIST -> MaterialTheme.typography.titleSmall
    }

private val ShoppingModeSize.totalStyle: TextStyle
    @Composable get() = when (this) {
        ShoppingModeSize.LARGE -> MaterialTheme.typography.titleLarge
        ShoppingModeSize.LIST -> MaterialTheme.typography.titleSmall
    }

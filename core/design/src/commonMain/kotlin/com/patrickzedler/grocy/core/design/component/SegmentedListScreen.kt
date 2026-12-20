package com.patrickzedler.grocy.core.design.component

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonDefaults.IconButtonWidthOption
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.patrickzedler.grocy.core.design.LocalPointerKind
import com.patrickzedler.grocy.core.design.StatusBarColorEffect
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_reload
import com.patrickzedler.grocy.core.resources.action_undo
import com.patrickzedler.grocy.core.resources.ic_rounded_refresh
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The standard screen: surfaceContainer background, a large top app bar that turns
 * surfaceContainerHighest when scrolled, and an [InsetLazyColumn] for [segmentedGroup]s.
 * Screens with [onRefresh] get a small centered app bar that stays in place: collapsing it would
 * fight with pulling to refresh. So do all screens while a mouse is used, whose wheel cannot
 * collapse the large bar reliably. It always has its scrolled color, so the loading indicator
 * visibly comes out from below it.
 * The list shrinks with the keyboard, so a focused text field always stays above it.
 *
 * [subtitle] (e.g. a summary of the list) shows below the title in onSurfaceVariant.
 * [navigationIcon] is usually a [NavigateBackButton], [actions] are [AppBarIconButton]s or
 * menus, together with "Reload" and the overflow menu one standard button group whose pressed
 * button grows; [menuItems] go into the overflow menu at the end of the bar, after
 * [actionMenuItems] (the actions on the screen's object) as a group of their own, which
 * [actionMenuGroups] precede where a screen has several groups of actions.
 * [pane]: the screen is one of two panes of a list-detail layout ([ScreenPane]): a small bar in
 * the background's color that lines both bars up, the list on a rounded surface below it.
 * Without one it is a single such pane where the window is wide enough for two
 * ([LocalShowsPanes]), so its bar always has the scrolled color there.
 * [floatingToolbar] (a [FloatingToolbarWithFab], or a single [ScreenFab] with
 * [floatingToolbarAlignment] at the bottom end) floats above the bottom edge; the list ends
 * [SegmentedListDefaults.GroupSpacing] above it. Only in windows of a compact height (a phone in
 * landscape) it hides while the list scrolls down, taller ones have room for both; with
 * [floatingToolbarHides] it does in every window, e.g. a wide extended FAB. It must
 * apply the given modifier itself: the scroll behavior measures how far to move it within the
 * screen high box it is placed in.
 * [itemSpacing] is the space between list items, the segmented gap for long lists whose items
 * are one group each. With [onRefresh] the list can be pulled down to download its data again
 * (Material's contained loading indicator), or through "Reload" in the app bar's overflow menu
 * for keyboards and screen readers. With a mouse, which cannot pull (its wheel would only show
 * the indicator), pulling is off and "Reload" is a button of the app bar.
 * [secondContent] is a second list beside [content] that scrolls on its own
 * ([secondListState]) where the screen is as wide as Material's expanded width class; on
 * narrower screens it follows [content] in the same list.
 * [body] replaces the list for screens that lay out and scroll themselves, e.g. parts that stay
 * while others scroll or page sideways; it gets the bar's height and the padding a list would
 * have ([ScreenBodyPadding]).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedListScreen(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: List<AppBarAction> = emptyList(),
    onMenuExpandedChange: (Boolean) -> Unit = {},
    menuItems: List<AppBarMenuItem> = emptyList(),
    actionMenuItems: List<AppBarMenuItem> = emptyList(),
    actionMenuGroups: List<List<AppBarMenuItem>> = emptyList(),
    pane: ScreenPane? = null,
    listState: LazyListState = rememberLazyListState(),
    snackbarHostState: SnackbarHostState? = null,
    floatingToolbar: (@Composable (FloatingToolbarScrollBehavior, Modifier) -> Unit)? = null,
    floatingToolbarAlignment: Alignment = Alignment.BottomCenter,
    floatingToolbarHides: Boolean = false,
    itemSpacing: Dp = SegmentedListDefaults.GroupSpacing,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    secondListState: LazyListState = rememberLazyListState(),
    secondContent: (LazyListScope.() -> Unit)? = null,
    body: (@Composable (ScreenBodyPadding) -> Unit)? = null,
    content: LazyListScope.() -> Unit = {},
) {
    val shownPane = shownPane(pane, LocalShowsPanes.current)
    val isRefreshable = onRefresh != null
    val usesMouse = LocalPointerKind.current.usesMouse
    // A mouse wheel has no gesture end the large bar could settle on, it stayed half collapsed
    val isSmallBar = isRefreshable || usesMouse || shownPane != null
    val scrollBehavior = if (isSmallBar) {
        TopAppBarDefaults.pinnedScrollBehavior(listState)
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    }
    val toolbarScrollBehavior = FloatingToolbarDefaults.exitAlwaysScrollBehavior(
        exitDirection = FloatingToolbarExitDirection.Bottom,
    )
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val hidesToolbar = hidesToolbarOnScroll(windowHeight, always = floatingToolbarHides)
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    // A window grown out of the compact height brings a hidden toolbar back, as does a list that
    // fits now: without scrolling nothing else would
    LaunchedEffect(hidesToolbar, canScroll) {
        if (!hidesToolbar || !canScroll) toolbarScrollBehavior.state.offset = 0f
    }
    // Content of a pane never scrolls below the bar, which keeps the scrolled color
    val scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val containerColor = if (isRefreshable || shownPane != null) {
        scrolledContainerColor
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    // The small bar switches its color once content lies below it, animated like the bar does
    val isOverlapped by remember(scrollBehavior) {
        derivedStateOf { scrollBehavior.state.overlappedFraction > OVERLAP_THRESHOLD }
    }
    val smallBarFraction by animateFloatAsState(
        targetValue = if (isOverlapped || containerColor == scrolledContainerColor) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    // How far the bar has turned into its scrolled color, the large one like Material computes it
    val scrolledFraction = {
        if (isSmallBar) {
            smallBarFraction
        } else {
            FastOutLinearInEasing.transform(scrollBehavior.state.collapsedFraction)
        }
    }
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
    StatusBarColorEffect { lerp(surfaceContainer, scrolledContainerColor, scrolledFraction()) }

    // The last item can scroll above the toolbar's bar, the group spacing from its top edge,
    // snackbars appear above it
    val toolbarSpace = if (floatingToolbar != null) {
        with(FloatingToolbarDefaults) { ScreenOffset + ContainerSize }
    } else {
        0.dp
    }

    val snackbarSpace = snackbarSpace(
        hasToolbar = floatingToolbar != null,
        isPane = shownPane != null,
    )

    val keyboardInsets = WindowInsets.keyboard
    val navigationBarInsets = WindowInsets.navigationBars

    val reload = stringResource(Res.string.action_reload)
    val undo = stringResource(Res.string.action_undo)
    // The shortcuts of this pane: refreshing and taking back what the snackbar offers to undo
    CompositionLocalProvider(LocalShortcutPane provides shownPane) {
        if (onRefresh != null) {
            KeyboardShortcutEffect(ShortcutAction.Refresh, reload, onAction = onRefresh)
        }
        val snackbarData = snackbarHostState?.currentSnackbarData
        KeyboardShortcutEffect(
            action = ShortcutAction.Undo,
            label = undo,
            enabled = snackbarData != null && isUndoSnackbar(snackbarData.visuals, undo),
        ) { snackbarHostState?.currentSnackbarData?.performAction() }
    }
    Scaffold(
        modifier = modifier
            .then(
                // A single pane lies in no list-detail scene, whose background fills the margin
                if (shownPane == ScreenPane.Single) {
                    Modifier.background(scrolledContainerColor)
                } else {
                    Modifier
                },
            )
            .then(if (shownPane != null) Modifier.paneMargin(shownPane) else Modifier)
            .paneFocus(shownPane)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .then(
                if (floatingToolbar != null && hidesToolbar) {
                    Modifier.nestedScroll(toolbarScrollBehavior)
                } else {
                    Modifier
                },
            ),
        topBar = {
            val titleContent: @Composable () -> Unit = { AppBarTitle(title) }
            // Material 3 Expressive: the expanded title starts at the edge, the collapsed one is
            // centered. Compose aligns both rows alike, so the bar centers its titles and the
            // expanded row's title fills its width with the text at its start, which places it
            // exactly where a start aligned title would be.
            val collapsedTitleStyle = MaterialTheme.typography.titleLarge
            val largeTitleContent: @Composable () -> Unit = {
                val isExpandedRow = LocalTextStyle.current.fontSize != collapsedTitleStyle.fontSize
                AppBarTitle(
                    text = title,
                    modifier = if (isExpandedRow) Modifier.fillMaxWidth() else Modifier,
                )
            }
            // The subtitle lines up with its title the same way
            val collapsedSubtitleStyle = MaterialTheme.typography.labelMedium
            val subtitleContent: (@Composable () -> Unit)? = subtitle?.let { text ->
                {
                    val isExpandedRow =
                        LocalTextStyle.current.fontSize != collapsedSubtitleStyle.fontSize
                    Text(
                        text = text,
                        modifier = if (isExpandedRow) Modifier.fillMaxWidth() else Modifier,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val reloadIcon = painterResource(Res.drawable.ic_rounded_refresh)
            val allActions: @Composable RowScope.() -> Unit = {
                // Pulling is a gesture; the menu refreshes for keyboards and screen readers
                val reloadItems = if (onRefresh != null && !usesMouse) {
                    listOf(AppBarMenuItem(reload, onClick = onRefresh))
                } else {
                    emptyList()
                }
                val menuGroups =
                    listOf(reloadItems) + actionMenuGroups + listOf(actionMenuItems, menuItems)
                val shownActions = buildList {
                    addAll(actions)
                    if (onRefresh != null && usesMouse) {
                        add(
                            AppBarAction { modifier, interactionSource ->
                                AppBarIconButton(
                                    painter = reloadIcon,
                                    contentDescription = reload,
                                    onClick = onRefresh,
                                    modifier = modifier,
                                    interactionSource = interactionSource,
                                )
                            },
                        )
                    }
                    if (menuGroups.any { it.isNotEmpty() }) {
                        add(
                            AppBarAction(narrow = true) { modifier, interactionSource ->
                                AppBarOverflowMenu(
                                    groups = menuGroups,
                                    modifier = modifier,
                                    interactionSource = interactionSource,
                                    onExpandedChange = onMenuExpandedChange,
                                )
                            },
                        )
                    }
                }
                CompositionLocalProvider(LocalShortcutPane provides shownPane) {
                    AppBarActions(shownActions)
                }
            }
            val colors = TopAppBarDefaults.topAppBarColors(
                containerColor = containerColor,
                scrolledContainerColor = scrolledContainerColor,
            )
            if (isSmallBar && subtitleContent != null) {
                TopAppBar(
                    title = titleContent,
                    subtitle = subtitleContent,
                    navigationIcon = navigationIcon,
                    actions = allActions,
                    titleHorizontalAlignment = Alignment.CenterHorizontally,
                    colors = colors,
                    scrollBehavior = scrollBehavior,
                )
            } else if (isSmallBar) {
                CenterAlignedTopAppBar(
                    title = titleContent,
                    navigationIcon = navigationIcon,
                    actions = allActions,
                    colors = colors,
                    scrollBehavior = scrollBehavior,
                )
            } else {
                LargeFlexibleTopAppBar(
                    title = largeTitleContent,
                    subtitle = subtitleContent,
                    titleHorizontalAlignment = Alignment.CenterHorizontally,
                    navigationIcon = navigationIcon,
                    actions = allActions,
                    colors = colors,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = {
            snackbarHostState?.let {
                // Above the toolbar, following it while it slides out and back in, read during
                // placement so scrolling never recomposes
                SnackbarHost(
                    hostState = it,
                    modifier = Modifier.offset {
                        val state = toolbarScrollBehavior.state
                        val lift = snackbarLift(
                            toolbarSpace = snackbarSpace.toPx(),
                            toolbarOffset = state.offset,
                            offsetLimit = state.offsetLimit,
                        )
                        val keyboardLift = if (floatingToolbar != null) {
                            (keyboardInsets.getBottom(this) - navigationBarInsets.getBottom(this))
                                .coerceAtLeast(0)
                        } else {
                            0
                        }
                        IntOffset(x = 0, y = -lift - keyboardLift)
                    },
                    snackbar = { data ->
                        ScreenSnackbar(data, maxWidth = snackbarMaxWidth(shownPane))
                    },
                )
            }
        },
        containerColor = if (shownPane != null) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Two lists side by side, each on a surface of its own in a pane like list and details;
            // in tabletop posture the second one above the first
            val fold = currentWindowFold()
            val isSplit = body == null && secondContent != null && showsSecondColumn(maxWidth, fold)
            val tabletopHinge = fold.horizontalHinge.takeIf { isSplit }
            // Below the list only the part of the navigation bar the keyboard leaves visible; a
            // pane's surface ends above both
            val bottomInsets = if (shownPane != null) {
                PaddingValues()
            } else {
                WindowInsets.navigationBars.exclude(WindowInsets.keyboard).asPaddingValues()
            }
            // A pane's surface starts below the bar, so do its list and the loading indicator
            val barPadding = if (shownPane != null) 0.dp else padding.calculateTopPadding()
            val topPadding = barPadding + SegmentedListDefaults.GroupSpacing
            val pullToRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { onRefresh?.invoke() },
                modifier = if (shownPane != null) {
                    Modifier
                        .fillMaxSize()
                        .padding(top = padding.calculateTopPadding())
                        .paneSurfaceBounds()
                        .then(if (isSplit) Modifier else Modifier.paneSurfaceShape())
                } else {
                    Modifier.fillMaxSize()
                },
                state = pullToRefreshState,
                enabled = onRefresh != null && !usesMouse,
                indicator = {
                    // Slides out from below the app bar
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullToRefreshState,
                        isRefreshing = isRefreshing,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = barPadding),
                    )
                },
            ) {
                Box(Modifier.fillMaxSize()) {
                    if (floatingToolbar != null) {
                        // First for the accessibility order, so its actions are reached without the
                        // list. A direct child of this box: hiding moves it below the bottom edge.
                        val toolbarModifier = Modifier
                            .align(floatingToolbarAlignment)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            // The bar itself, not its layout, the screen offset above the
                            // bottom
                            .offset(
                                y = -(FloatingToolbarDefaults.ScreenOffset - ToolbarBarInset),
                            )
                            // Read during placement, in step with the keyboard's animation
                            .offset {
                                IntOffset(
                                    x = 0,
                                    y = toolbarKeyboardShift(
                                        keyboard = keyboardInsets.getBottom(this),
                                        navigationBar = navigationBarInsets.getBottom(this),
                                        isPane = shownPane != null,
                                        paneMargin = PaneMargin.roundToPx(),
                                    ),
                                )
                            }
                            .zIndex(1f)
                        CompositionLocalProvider(LocalShortcutPane provides shownPane) {
                            floatingToolbar(toolbarScrollBehavior, toolbarModifier)
                        }
                    }
                    val contentPadding = remember(topPadding, bottomInsets, toolbarSpace) {
                        ScreenContentPadding(
                            top = topPadding,
                            bottomInsets = bottomInsets,
                            spacing = SegmentedListDefaults.GroupSpacing + toolbarSpace,
                        )
                    }
                    // The upper row of the tabletop posture ends at the hinge, the lower one starts
                    // there: only one of them lies below the bar, only the other one above the
                    // navigation bar
                    val upperPadding = remember(topPadding) {
                        ScreenContentPadding(
                            top = topPadding,
                            bottomInsets = PaddingValues(),
                            spacing = SegmentedListDefaults.GroupSpacing,
                        )
                    }
                    val lowerPadding = remember(bottomInsets, toolbarSpace) {
                        ScreenContentPadding(
                            top = SegmentedListDefaults.GroupSpacing,
                            bottomInsets = bottomInsets,
                            spacing = SegmentedListDefaults.GroupSpacing + toolbarSpace,
                        )
                    }
                    // Over the list's part between the app bar and the navigation bar (a pane's
                    // surface), beside the cutouts at the [sides]; [row] is the tabletop
                    // posture's upper (true) or lower (false) one
                    @Composable
                    fun ScreenList(
                        state: LazyListState,
                        sides: WindowInsetsSides,
                        modifier: Modifier,
                        row: Boolean? = null,
                        items: LazyListScope.() -> Unit,
                    ) {
                        Box(modifier) {
                            InsetLazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    // Before consuming the scaffold padding: it ends above the
                                    // keyboard
                                    .windowInsetsPadding(WindowInsets.keyboard)
                                    .consumeWindowInsets(padding),
                                state = state,
                                contentPadding = when (row) {
                                    null -> contentPadding
                                    true -> upperPadding
                                    false -> lowerPadding
                                },
                                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                                content = items,
                            )
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .windowInsetsPadding(WindowInsets.keyboard)
                                    .padding(top = if (row == false) 0.dp else barPadding)
                                    .padding(if (row == true) PaddingValues() else bottomInsets)
                                    .then(
                                        if (shownPane != null) {
                                            Modifier
                                        } else {
                                            Modifier.windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(sides),
                                            )
                                        },
                                    )
                                    .verticalScrollbar(state),
                            )
                        }
                    }
                    val horizontal = WindowInsetsSides.Horizontal
                    when {
                        body != null -> Box(
                            Modifier
                                .fillMaxSize()
                                .consumeWindowInsets(padding),
                        ) {
                            body(ScreenBodyPadding(barPadding, contentPadding))
                        }
                        secondContent == null -> ScreenList(
                            listState,
                            horizontal,
                            Modifier.fillMaxSize(),
                            items = content,
                        )
                        tabletopHinge != null -> SplitRows(
                            hinge = tabletopHinge,
                            modifier = Modifier.fillMaxSize(),
                            // The second content is read, the first one worked with
                            top = { rowModifier ->
                                ScreenList(
                                    secondListState,
                                    horizontal,
                                    rowModifier,
                                    row = true,
                                    items = secondContent,
                                )
                            },
                            bottom = { rowModifier ->
                                ScreenList(
                                    listState,
                                    horizontal,
                                    rowModifier,
                                    row = false,
                                    items = content,
                                )
                            },
                        )
                        isSplit -> {
                            val surface = if (shownPane != null) {
                                Modifier.paneSurfaceShape()
                            } else {
                                Modifier
                            }
                            SplitColumns(
                                modifier = Modifier.fillMaxSize(),
                                hinge = fold.verticalHinge,
                                start = { columnModifier ->
                                    ScreenList(
                                        listState,
                                        WindowInsetsSides.Start,
                                        columnModifier.then(surface),
                                        items = content,
                                    )
                                },
                                end = { columnModifier ->
                                    ScreenList(
                                        secondListState,
                                        WindowInsetsSides.End,
                                        columnModifier.then(surface),
                                        items = secondContent,
                                    )
                                },
                            )
                        }
                        // One list on narrow screens, the second content following the first
                        else -> ScreenList(listState, horizontal, Modifier.fillMaxSize()) {
                            content()
                            secondContent()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Where the [SegmentedListScreen.body] of a screen lies: [top] is the app bar's height above it,
 * [content] the padding a list of the screen would have (below the bar, above the navigation bar
 * and floating toolbar), for the parts that scroll.
 */
@Immutable
class ScreenBodyPadding(val top: Dp, val content: PaddingValues)

/**
 * A button of a top app bar beside the overflow menu: [content] puts the modifier on its
 * outermost layout and passes the interaction source to its [AppBarIconButton]; a [narrow] one
 * (a menu's three dots) keeps less room at the bar's end.
 */
@Immutable
class AppBarAction(
    val narrow: Boolean = false,
    val content: @Composable (Modifier, MutableInteractionSource) -> Unit,
)

/**
 * The actions of a top app bar as a standard button group: 12.dp between the visible buttons,
 * the pressed one grows. Its edges keep the room of single buttons' touch targets, so the
 * buttons stay where single buttons would be.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppBarActions(actions: List<AppBarAction>) {
    if (actions.isEmpty()) return
    fun room(action: AppBarAction) = touchTargetRoom(
        if (action.narrow) IconButtonWidthOption.Narrow else IconButtonWidthOption.Uniform,
    )

    StandardButtonGroup(
        // A bar's few buttons always fit
        overflowIndicator = {},
        modifier = Modifier.padding(start = room(actions.first()), end = room(actions.last())),
    ) {
        actions.forEach { action -> animatedItem(content = action.content) }
    }
}

/**
 * Icon button of a top app bar on surfaceContainerHighest, which stands out on the
 * surfaceContainer bar (High was a single tone step above it) and becomes one surface with the
 * scrolled bar.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppBarIconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    narrow: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    val haptic = LocalHapticFeedback.current

    HapticTooltipBox(
        text = contentDescription,
        modifier = modifier,
        position = TooltipPosition.Below,
    ) {
        FilledIconButton(
            onClick = {
                haptic.confirm()
                onClick()
            },
            modifier = smallIconButtonSize(
                if (narrow) IconButtonWidthOption.Narrow else IconButtonWidthOption.Uniform,
            ).clickCursor(),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            shapes = IconButtonDefaults.shapes(),
            interactionSource = interactionSource,
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
            )
        }
    }
}

// A snackbar keeps its margin around itself, the rest makes the screen offset
private val SnackbarToolbarGap = FloatingToolbarDefaults.ScreenOffset - SnackbarMargin

/**
 * How far snackbars lie above the scaffold's bottom to keep the screen offset to a floating
 * toolbar's bar: a pane's toolbar lies in its surface, which ends the margin above that bottom.
 */
internal fun snackbarSpace(hasToolbar: Boolean, isPane: Boolean): Dp {
    if (!hasToolbar) return 0.dp
    val toolbarSpace = with(FloatingToolbarDefaults) { ScreenOffset + ContainerSize }
    return toolbarSpace + SnackbarToolbarGap + if (isPane) PaneMargin else 0.dp
}

/**
 * How far a floating toolbar moves down (negative: up) so it keeps the screen offset above a
 * keyboard: it rests above the navigation bar and the keyboard's height includes that. A pane's
 * surface already ends the [paneMargin] above the keyboard, which would count twice.
 */
internal fun toolbarKeyboardShift(
    keyboard: Int,
    navigationBar: Int,
    isPane: Boolean,
    paneMargin: Int,
): Int {
    val aboveBar = (keyboard - navigationBar).coerceAtLeast(0)
    return if (isPane) aboveBar.coerceAtMost(paneMargin) else -aboveBar
}

// Material lays a toolbar with FAB out 80 dp high and centers its 64 dp bar in it
internal val ToolbarBarInset = 8.dp

// Material switches the small app bar's color once content scrolled below it
private const val OVERLAP_THRESHOLD = 0.01f

/**
 * How far snackbars lie above the bottom: the [toolbarSpace] of a floating toolbar, less the
 * part it has slid out of the screen ([toolbarOffset] from 0 to its negative [offsetLimit]).
 */
internal fun snackbarLift(toolbarSpace: Float, toolbarOffset: Float, offsetLimit: Float): Int {
    val hidden = if (offsetLimit == 0f) 0f else (toolbarOffset / offsetLimit).coerceIn(0f, 1f)
    return (toolbarSpace * (1 - hidden)).roundToInt()
}

// Material's compact window height class ends below 480 dp, a phone in landscape
private val CompactHeightLimit = 480.dp

/**
 * Whether a floating toolbar hides while scrolling down: where a phone lies sideways, or [always]
 * if the screen wants it.
 */
internal fun hidesToolbarOnScroll(windowHeight: Dp, always: Boolean = false): Boolean =
    always || windowHeight < CompactHeightLimit

// Material's expanded window width class starts at 840 dp, room for two panes
private val ExpandedWidth = 840.dp

/**
 * Whether a [SegmentedListScreen] this [width] shows its second content beside the first one, or
 * above it in tabletop posture, for screens whose content differs then: in expanded windows and
 * wherever a [fold] divides the window, which is two halves anyway.
 */
fun showsSecondColumn(width: Dp, fold: WindowFold = WindowFold.None): Boolean =
    width >= ExpandedWidth || fold.verticalHinge != null || fold.horizontalHinge != null

/**
 * A title in one line, which a bar's height leaves no room to wrap: one too long for it stands
 * still for a moment, then runs through to its end and around to its start a few times, like a
 * marquee TextView's, so the whole title is readable without moving forever.
 */
@Composable
private fun AppBarTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.basicMarquee(
            iterations = TITLE_MARQUEE_ITERATIONS,
            repeatDelayMillis = TITLE_MARQUEE_DELAY_MILLIS,
            initialDelayMillis = TITLE_MARQUEE_DELAY_MILLIS,
        ),
        maxLines = 1,
    )
}

private const val TITLE_MARQUEE_ITERATIONS = 3
private const val TITLE_MARQUEE_DELAY_MILLIS = 2_000

package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.fab_menu_collapsed
import com.patrickzedler.grocy.core.resources.fab_menu_expanded
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Material 3 Expressive floating toolbar with the screen's main action as FAB at its end, for
 * the floatingToolbar slot of [SegmentedListScreen]. It hides while the list scrolls down.
 *
 * [content] holds [FloatingToolbarIconButton]s. [fabShortcut] is the FAB's keyboard shortcut,
 * usually [ShortcutAction.New] for adding. While [fabLoading], e.g. while the form it saves
 * waits for the server, the FAB shows a loading indicator in place of its icon and does nothing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingToolbarWithFab(
    scrollBehavior: FloatingToolbarScrollBehavior,
    fabPainter: Painter,
    fabDescription: String,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
    fabShortcut: ShortcutAction? = null,
    fabLoading: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    if (fabShortcut != null) {
        KeyboardShortcutEffect(
            fabShortcut,
            fabDescription,
            enabled = !fabLoading,
            onAction = onFabClick,
        )
    }

    HorizontalFloatingToolbar(
        // Centered on the bottom edge it stays expanded, the scroll behavior hides it as a whole
        expanded = true,
        floatingActionButton = {
            HapticTooltipBox(text = fabDescription) {
                FloatingToolbarDefaults.VibrantFloatingActionButton(
                    onClick = {
                        if (!fabLoading) {
                            haptic.confirm()
                            onFabClick()
                        }
                    },
                    modifier = Modifier.clickCursor(enabled = !fabLoading),
                ) {
                    if (fabLoading) {
                        LoadingIndicator(
                            modifier = Modifier.semantics { contentDescription = fabDescription },
                            color = LocalContentColor.current,
                        )
                    } else {
                        Icon(painter = fabPainter, contentDescription = fabDescription)
                    }
                }
            }
        },
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        scrollBehavior = scrollBehavior,
        content = content,
    )
}

/**
 * The screen's main action as extended FAB on its own, for the floatingToolbar slot of a
 * [SegmentedListScreen] without other actions. It looks and hides like the FAB of a
 * [FloatingToolbarWithFab], its [text] says what it does.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScreenFab(
    scrollBehavior: FloatingToolbarScrollBehavior,
    painter: Painter,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    SmallExtendedFloatingActionButton(
        onClick = {
            haptic.confirm()
            onClick()
        },
        modifier = modifier
            // The screen places the bar of a toolbar, which lies higher in its layout
            .padding(bottom = ToolbarBarInset)
            .then(scrollBehavior.floatingScrollBehaviorModifier)
            .clickCursor(),
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Icon(painter = painter, contentDescription = null)
        Spacer(Modifier.width(ExtendedFabIconSpacing))
        Text(text)
    }
}

/** An entry of the FAB menu of a [FloatingToolbarWithFabMenu]. */
class FabMenuItem(
    val text: String,
    val painter: Painter,
    val onClick: () -> Unit,
)

/**
 * [FloatingToolbarWithFab] whose FAB opens Material 3 Expressive's FAB menu of [menuItems] above
 * it, the first item on top; the FAB turns into its close button meanwhile. Choosing an item,
 * the FAB, back, Escape or a tap outside closes the menu.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingToolbarWithFabMenu(
    scrollBehavior: FloatingToolbarScrollBehavior,
    fabPainter: Painter,
    fabDescription: String,
    menuItems: List<FabMenuItem>,
    modifier: Modifier = Modifier,
    fabShortcut: ShortcutAction? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
    val menuColors = fabMenuColors(MaterialTheme.colorScheme)
    val stateText = stringResource(
        if (expanded) Res.string.fab_menu_expanded else Res.string.fab_menu_collapsed,
    )
    val closePainter = painterResource(Res.drawable.ic_rounded_close)
    // The shortcut opens the menu, whose items the keyboard reaches from there
    if (fabShortcut != null) {
        KeyboardShortcutEffect(fabShortcut, fabDescription, enabled = !expanded) {
            expanded = true
        }
    }

    HorizontalFloatingToolbar(
        expanded = true,
        floatingActionButton = {
            Box {
                HapticTooltipBox(text = fabDescription) {
                    ToggleFloatingActionButton(
                        checked = expanded,
                        onCheckedChange = {
                            haptic.confirm()
                            expanded = it
                        },
                        modifier = Modifier
                            .semantics {
                                contentDescription = fabDescription
                                stateDescription = stateText
                            }
                            .clickCursor(),
                        containerColor = ToggleFloatingActionButtonDefaults.containerColor(
                            initialColor = menuColors.fabContainer,
                            finalColor = menuColors.openFabContainer,
                        ),
                    ) {
                        val painter = if (checkedProgress > 0.5f) closePainter else fabPainter
                        // animateIcon records the icon once into a layer: a vector that loads
                        // after the first frame (browsers load resources asynchronously) fills
                        // the same painter, which would stay blank without a new node
                        key(painter, painter.intrinsicSize) {
                            Icon(
                                painter = painter,
                                contentDescription = null,
                                modifier = Modifier.animateIcon(
                                    checkedProgress = { checkedProgress },
                                    color = ToggleFloatingActionButtonDefaults.iconColor(
                                        initialColor = menuColors.fabContent,
                                        finalColor = menuColors.openFabContent,
                                    ),
                                ),
                            )
                        }
                    }
                }
                // Always there, so the items animate in and out; it only takes input when open
                Popup(
                    popupPositionProvider = remember(density) { FabMenuPositionProvider(density) },
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = expanded),
                ) {
                    FloatingActionButtonMenu(expanded = expanded, button = {}) {
                        menuItems.forEach { item ->
                            FloatingActionButtonMenuItem(
                                onClick = {
                                    haptic.confirm()
                                    expanded = false
                                    item.onClick()
                                },
                                text = { Text(item.text) },
                                icon = { Icon(item.painter, contentDescription = null) },
                                modifier = Modifier.clickCursor(),
                                containerColor = menuColors.itemContainer,
                                contentColor = menuColors.itemContent,
                            )
                        }
                    }
                }
            }
        },
        modifier = modifier,
        colors = colors,
        scrollBehavior = scrollBehavior,
        content = content,
    )
}

/** The colors of a FAB menu: one of Material's sets for the closed FAB, open FAB and items. */
internal class FabMenuColors(
    val fabContainer: Color,
    val fabContent: Color,
    val openFabContainer: Color,
    val openFabContent: Color,
    val itemContainer: Color,
    val itemContent: Color,
)

/**
 * Material's tertiary set of the FAB menu, whose closed FAB is the vibrant toolbar's FAB, so it
 * looks like every other toolbar FAB and keeps its color family when it opens.
 */
internal fun fabMenuColors(scheme: ColorScheme): FabMenuColors = FabMenuColors(
    fabContainer = scheme.tertiaryContainer,
    fabContent = scheme.onTertiaryContainer,
    openFabContainer = scheme.tertiary,
    openFabContent = scheme.onTertiary,
    itemContainer = scheme.tertiaryContainer,
    itemContent = scheme.onTertiaryContainer,
)

/** Right above the FAB and ending with it, like Material's FAB menu above its button. */
private class FabMenuPositionProvider(private val density: Density) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = with(density) {
        fabMenuPosition(
            anchor = anchorBounds,
            windowWidth = windowSize.width,
            menu = popupContentSize,
            isRtl = layoutDirection == LayoutDirection.Rtl,
            distance = FabMenuDistance.roundToPx(),
            endInset = FabMenuEndInset.roundToPx(),
            sideMargin = MenuSideMargin.roundToPx(),
            topMargin = MenuTopMargin.roundToPx(),
        )
    }
}

/**
 * Where a FAB menu above [anchor] goes: its bottom [distance] above the anchor, its items ending
 * at the anchor's end (the menu reaches [endInset] beyond them), within the window's sides, and
 * below [topMargin] if it is too high to fit.
 */
internal fun fabMenuPosition(
    anchor: IntRect,
    windowWidth: Int,
    menu: IntSize,
    isRtl: Boolean,
    distance: Int,
    endInset: Int,
    sideMargin: Int,
    topMargin: Int,
): IntOffset {
    val start = if (isRtl) anchor.left - endInset else anchor.right + endInset - menu.width
    val lastX = windowWidth - sideMargin - menu.width
    return IntOffset(
        x = if (lastX < sideMargin) {
            (windowWidth - menu.width) / 2
        } else {
            start.coerceIn(sideMargin, lastX)
        },
        y = (anchor.top - distance - menu.height).coerceAtLeast(topMargin),
    )
}

/**
 * An action of a [FloatingToolbarWithFab], with tooltip and haptic feedback, and with the
 * keyboard's [shortcut] while it is enabled, e.g. [ShortcutAction.Search].
 */
@Composable
fun FloatingToolbarIconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shortcut: ShortcutAction? = null,
) {
    val haptic = LocalHapticFeedback.current
    if (shortcut != null) {
        KeyboardShortcutEffect(shortcut, contentDescription, enabled = enabled, onAction = onClick)
    }

    HapticTooltipBox(text = contentDescription, modifier = modifier) {
        IconButton(
            onClick = {
                haptic.confirm()
                onClick()
            },
            modifier = Modifier.clickCursor(enabled = enabled),
            enabled = enabled,
        ) {
            Icon(painter = painter, contentDescription = contentDescription)
        }
    }
}

/**
 * The menu of a button in a [FloatingToolbarWithFab], right above the toolbar. Place it in a Box
 * around the button.
 */
@Composable
fun FloatingToolbarMenu(
    expanded: Boolean,
    groups: List<List<AppBarMenuItem>>,
    onDismissRequest: () -> Unit,
) {
    val density = LocalDensity.current
    MenuPopup(
        expanded = expanded,
        groups = groups,
        onDismissRequest = onDismissRequest,
        positionProvider = remember(density) { AboveToolbarPositionProvider(density) },
    )
}

/**
 * Directly above the button. Material's own provider measures its 48.dp margin from a window
 * height without the system bars, but its positions include the status bar, so below a high
 * status bar it pushed the menu away from the toolbar.
 */
private class AboveToolbarPositionProvider(
    private val density: Density,
) : DropdownMenuPopupPositionProvider {
    override val transformOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 1f)

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = with(density) {
        menuPositionAboveAnchor(
            anchor = anchorBounds,
            windowWidth = windowSize.width,
            menu = popupContentSize,
            isRtl = layoutDirection == LayoutDirection.Rtl,
            distance = FloatingToolbarMenuDistance.roundToPx(),
            sideMargin = MenuSideMargin.roundToPx(),
            topMargin = MenuTopMargin.roundToPx(),
        )
    }
}

/**
 * Where a menu above [anchor] goes: its bottom [distance] above the anchor, starting at the
 * anchor's start, within the window's sides, and below [topMargin] if it is too high to fit.
 */
internal fun menuPositionAboveAnchor(
    anchor: IntRect,
    windowWidth: Int,
    menu: IntSize,
    isRtl: Boolean,
    distance: Int,
    sideMargin: Int,
    topMargin: Int,
): IntOffset {
    val start = if (isRtl) anchor.right - menu.width else anchor.left
    val lastX = windowWidth - sideMargin - menu.width
    return IntOffset(
        x = when {
            lastX < sideMargin -> (windowWidth - menu.width) / 2
            else -> start.coerceIn(sideMargin, lastX)
        },
        y = (anchor.top - distance - menu.height).coerceAtLeast(topMargin),
    )
}

// Material's space between icon and label of a small extended FAB
private val ExtendedFabIconSpacing = 8.dp

// From the button's touch target: the 8.dp of toolbar above it, then the 8.dp to the menu
private val FloatingToolbarMenuDistance = 16.dp

// Material's gap between the FAB menu's items above the button, plus a little: the toolbar beside
// the FAB is higher than it and came too close to the items
private val FabMenuDistance = 12.dp

// Material's FAB menu pads its items at the sides
private val FabMenuEndInset = 16.dp
private val MenuSideMargin = 8.dp
private val MenuTopMargin = 48.dp

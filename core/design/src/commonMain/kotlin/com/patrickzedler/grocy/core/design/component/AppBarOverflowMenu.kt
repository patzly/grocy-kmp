package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemShapes
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_more_options
import com.patrickzedler.grocy.core.resources.ic_rounded_check
import com.patrickzedler.grocy.core.resources.ic_rounded_more_vert
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * An item of an overflow menu; a disabled one shows that its action is not possible now. A
 * [checked] one turns an option on and off (a check mark while on) and keeps the menu open. A
 * [selected] one is one of the menu's choices, the current one marked; choosing closes the menu.
 */
@Immutable
class AppBarMenuItem(
    val text: String,
    val enabled: Boolean = true,
    val checked: Boolean? = null,
    val selected: Boolean? = null,
    val onClick: () -> Unit,
)

/**
 * The narrow three dots button at the end of a top app bar and its menu: one expressive menu
 * group per entry of [groups], empty groups are left out. In a button group, pass the item's
 * modifier and interaction source. [onExpandedChange] tells when it opens and closes.
 */
@Composable
fun AppBarOverflowMenu(
    groups: List<List<AppBarMenuItem>>,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    val shownGroups = groups.filter { it.isNotEmpty() }
    if (shownGroups.isEmpty()) return
    var showMenu by remember { mutableStateOf(false) }

    // One box, so a button group sees one item and the menu opens at the button
    Box(modifier, propagateMinConstraints = true) {
        AppBarIconButton(
            painter = painterResource(Res.drawable.ic_rounded_more_vert),
            contentDescription = stringResource(Res.string.action_more_options),
            onClick = {
                showMenu = true
                onExpandedChange(true)
            },
            narrow = true,
            interactionSource = interactionSource,
        )
        OverflowMenuPopup(
            expanded = showMenu,
            groups = shownGroups,
            onDismissRequest = {
                showMenu = false
                onExpandedChange(false)
            },
        )
    }
}

/**
 * The standard narrow three dots button at the end of a list item and its menu with the
 * actions on the item's object, like [AppBarOverflowMenu]. In a button group, pass the
 * group's `animateWidth` as [modifier] with the same [interactionSource]. With a
 * [contextMenu], whose [Modifier.contextMenu] the item has, a right click on the item opens the
 * same menu where the pointer is.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ListItemOverflowMenu(
    groups: List<List<AppBarMenuItem>>,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
    contextMenu: ContextMenuState? = null,
) {
    NarrowOverflowMenu(groups, modifier, contextMenu = contextMenu) { description, onClick ->
        IconButton(
            onClick = onClick,
            modifier = smallIconButtonSize(IconButtonDefaults.IconButtonWidthOption.Narrow)
                .clickCursor(),
            shapes = IconButtonDefaults.shapes(),
            interactionSource = interactionSource,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_more_vert),
                contentDescription = description,
            )
        }
    }
}

/**
 * [ListItemOverflowMenu] as narrow filled button (`primary`), the last of a button group of
 * filled buttons whose less important actions it holds, e.g. the product overview's.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilledOverflowMenu(
    groups: List<List<AppBarMenuItem>>,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    NarrowOverflowMenu(groups, modifier) { description, onClick ->
        FilledIconButton(
            onClick = onClick,
            modifier = smallIconButtonSize(IconButtonDefaults.IconButtonWidthOption.Narrow)
                .clickCursor(),
            shapes = IconButtonDefaults.shapes(),
            interactionSource = interactionSource,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_more_vert),
                contentDescription = description,
            )
        }
    }
}

/**
 * A narrow standard icon button at the end of a list item whose [groups] are choices of one
 * action, e.g. "Add" with the kinds of things to add, [description] naming it for its tooltip
 * and screen readers.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ListItemMenuButton(
    painter: Painter,
    description: String,
    groups: List<List<AppBarMenuItem>>,
    modifier: Modifier = Modifier,
) {
    NarrowOverflowMenu(groups, modifier, description) { text, onClick ->
        IconButton(
            onClick = onClick,
            modifier = smallIconButtonSize(IconButtonDefaults.IconButtonWidthOption.Narrow)
                .clickCursor(),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(painter = painter, contentDescription = text)
        }
    }
}

@Composable
private fun NarrowOverflowMenu(
    groups: List<List<AppBarMenuItem>>,
    modifier: Modifier,
    description: String = stringResource(Res.string.action_more_options),
    contextMenu: ContextMenuState? = null,
    button: @Composable (description: String, onClick: () -> Unit) -> Unit,
) {
    val shownGroups = groups.filter { it.isNotEmpty() }
    if (shownGroups.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    // A box of its own, so the menu opens at the button; the button takes the width it is given
    Box(modifier, propagateMinConstraints = true) {
        HapticTooltipBox(text = description) {
            button(description) {
                haptic.confirm()
                showMenu = true
            }
        }
        OverflowMenuPopup(
            expanded = showMenu,
            groups = shownGroups,
            onDismissRequest = { showMenu = false },
        )
        if (contextMenu != null) ContextMenuPopup(contextMenu, shownGroups)
    }
}

/**
 * The expressive menu of [AppBarOverflowMenu], for a button of another kind: below it, [offset]
 * away from the button's bounds.
 */
@Composable
fun OverflowMenuPopup(
    expanded: Boolean,
    groups: List<List<AppBarMenuItem>>,
    onDismissRequest: () -> Unit,
    offset: DpOffset = DpOffset(x = (-8).dp, y = 0.dp),
) {
    MenuPopup(
        expanded = expanded,
        groups = groups,
        onDismissRequest = onDismissRequest,
        positionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
            dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
            offset = offset,
        ),
    )
}

/** The expressive menu at the place [positionProvider] chooses. */
@Composable
internal fun MenuPopup(
    expanded: Boolean,
    groups: List<List<AppBarMenuItem>>,
    onDismissRequest: () -> Unit,
    positionProvider: DropdownMenuPopupPositionProvider,
) {
    val haptic = LocalHapticFeedback.current

    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        popupPositionProvider = positionProvider,
    ) {
        // The popup inherits the touch target size of where it opens: the trailing slot of a list
        // item lowers it by its padding, which shrank the items below the 48dp of other menus
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides MenuTouchTarget) {
            MenuGroups(groups, haptic, onDismissRequest)
        }
    }
}

/** The groups of a menu, children of the popup's column, so they share its width. */
@Composable
private fun MenuGroups(
    groups: List<List<AppBarMenuItem>>,
    haptic: HapticFeedback,
    onDismissRequest: () -> Unit,
) {
    groups.forEachIndexed { groupIndex, items ->
        if (groupIndex > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
        DropdownMenuGroup(
            shapes = MenuDefaults.groupShape(index = groupIndex, count = groups.size),
        ) {
            items.forEachIndexed { index, item ->
                val shape = menuItemShape(
                    index = index,
                    count = items.size,
                    groupIndex = groupIndex,
                    groupCount = groups.size,
                )
                val checked = item.checked
                val selected = item.selected
                if (selected != null) {
                    SelectableDropdownMenuItem(
                        selected = selected,
                        onClick = {
                            haptic.confirm()
                            onDismissRequest()
                            item.onClick()
                        },
                        text = { Text(item.text) },
                        shapes = MenuItemShapes(
                            shape = shape,
                            selectedShape = MenuDefaults.itemShape(index, items.size)
                                .selectedShape,
                        ),
                        modifier = Modifier.clickCursor(item.enabled),
                        enabled = item.enabled,
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )
                } else if (checked != null) {
                    CheckableDropdownMenuItem(
                        checked = checked,
                        onCheckedChange = { isChecked ->
                            haptic.performHapticFeedback(
                                if (isChecked) {
                                    HapticFeedbackType.ToggleOn
                                } else {
                                    HapticFeedbackType.ToggleOff
                                },
                            )
                            item.onClick()
                        },
                        text = { Text(item.text) },
                        shapes = MenuItemShapes(
                            shape = shape,
                            selectedShape = MenuDefaults.itemShape(index, items.size)
                                .selectedShape,
                        ),
                        modifier = Modifier.clickCursor(item.enabled),
                        enabled = item.enabled,
                        checkedLeadingIcon = {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(item.text) },
                        modifier = Modifier.clickCursor(item.enabled),
                        enabled = item.enabled,
                        onClick = {
                            haptic.confirm()
                            onDismissRequest()
                            item.onClick()
                        },
                        shape = shape,
                    )
                }
            }
        }
    }
}

/** Material's minimum touch target, which menu items take as their height too. */
val MenuTouchTarget = 48.dp

/**
 * Shape of the item at [index] of [count] items in group [groupIndex] of [groupCount] groups of
 * a menu, so its ripple follows the group's corners: large corners only where the group has
 * them (top of the first group, bottom of the last one), small ones elsewhere. Material's own
 * shapes look at the group alone; its shape for a single item even has small corners all round.
 */
@Composable
fun menuItemShape(index: Int, count: Int, groupIndex: Int = 0, groupCount: Int = 1): Shape {
    val leading = MenuDefaults.itemShape(index = 0, count = 2).shape
    val middle = MenuDefaults.itemShape(index = 1, count = 3).shape
    val trailing = MenuDefaults.itemShape(index = 1, count = 2).shape
    if (leading !is CornerBasedShape || middle !is CornerBasedShape ||
        trailing !is CornerBasedShape
    ) {
        return MenuDefaults.itemShape(index = index, count = count).shape
    }
    val top = if (index == 0 && groupIndex == 0) leading else middle
    val bottom = if (index == count - 1 && groupIndex == groupCount - 1) trailing else middle
    return top.copy(bottomStart = bottom.bottomStart, bottomEnd = bottom.bottomEnd)
}

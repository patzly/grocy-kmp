package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupMenuState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import androidx.compose.ui.util.fastForEachIndexed
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_more_options
import com.patrickzedler.grocy.core.resources.ic_rounded_more_vert
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Single choice between [options] as connected toggle buttons. Options that do not fit move
 * into an overflow menu.
 *
 * @param onBackground the group stands on the page's background, not in an item, e.g. below the
 *   field it belongs to: unchecked buttons take the fields' fill instead of Material's
 *   surfaceContainer, which is the background itself ([ConnectedButtonGroupDefaults]).
 */
@Composable
fun <T> ConnectedButtonGroup(
    options: List<T>,
    checked: T,
    onCheckedChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onBackground: Boolean = false,
    label: @Composable (T) -> String = { it.toString() },
) {
    if (options.isEmpty()) return
    val colors = if (onBackground) {
        ConnectedButtonGroupDefaults.onBackgroundColors()
    } else {
        ToggleButtonDefaults.colors()
    }
    val unchecked = colors.containerColor
    val haptic = LocalHapticFeedback.current

    // A minimum width (e.g. from fillMaxWidth) breaks the group's overflow measuring once the
    // buttons do not fit, so the group only ever gets a maximum width
    Box(modifier = modifier) {
        StandardButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupOverflowIndicator {
                    OverflowIndicator(
                    menuState = menuState,
                    enabled = enabled,
                    containerColor = unchecked,
                )
                }
            },
            expandedRatio = 0f,
            horizontalArrangement =
                Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            options.fastForEachIndexed { index, option ->
                val isSelected = option == checked

                customItem(
                    buttonGroupContent = {
                        ToggleButton(
                            checked = isSelected,
                            modifier = Modifier.clickCursor(enabled = enabled),
                            onCheckedChange = {
                                haptic.confirm()
                                if (!isSelected) onCheckedChange(option)
                            },
                            enabled = enabled,
                            shapes = connectedShapes(index = index, count = options.size),
                            colors = colors,
                        ) {
                            Text(
                                text = label(option),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { menuState ->
                        SelectableDropdownMenuItem(
                            selected = isSelected,
                            modifier = Modifier.clickCursor(enabled = enabled),
                            onClick = {
                                haptic.confirm()
                                if (!isSelected) onCheckedChange(option)
                                menuState.dismiss()
                            },
                            text = { Text(label(option)) },
                            shapes = MenuDefaults.itemShape(index, options.size),
                            enabled = enabled,
                        )
                    },
                )
            }
        }
    }
}

/** Colors of [ConnectedButtonGroup]. */
object ConnectedButtonGroupDefaults {

    /**
     * Material's toggle button colors, only unchecked in the fields' fill surfaceContainerHighest
     * (`FormTextFieldDefaults.filledColors`), for a group on the page's background.
     */
    @Composable
    fun onBackgroundColors(): ToggleButtonColors =
        ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun connectedShapes(index: Int, count: Int): ToggleButtonShapes =
    when {
        count == 1 -> ToggleButtonDefaults.shapesFor(ButtonDefaults.MinHeight)
        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        index == count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

@Composable
private fun OverflowIndicator(
    menuState: ButtonGroupMenuState,
    enabled: Boolean,
    containerColor: Color,
) {
    val haptic = LocalHapticFeedback.current
    val contentDescription = stringResource(Res.string.action_more_options)

    // The toggle buttons are as high as their touch targets and the group lines its items up at
    // the top, so the smaller indicator is centered in that height to sit level with them
    val touchTarget = LocalMinimumInteractiveComponentSize.current.takeOrElse { 0.dp }
    Box(
        modifier = Modifier.heightIn(min = touchTarget),
        contentAlignment = Alignment.Center,
    ) {
        HapticTooltipBox(text = contentDescription) {
            FilledIconButton(
                onClick = {
                    haptic.confirm()
                    if (menuState.isShowing) menuState.dismiss() else menuState.show()
                },
                enabled = enabled,
                modifier = smallIconButtonSize().clickCursor(enabled = enabled),
                colors = IconButtonDefaults.filledIconButtonColors(
                    // Like an unchecked button of the group
                    containerColor = containerColor,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_more_vert),
                    contentDescription = contentDescription,
                )
            }
        }
    }
}

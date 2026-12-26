package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A segmented item that toggles a setting with a switch at its end; the whole item is the
 * touch target. [help] explains it in the tooltip of a [HelpButton] before the switch; a
 * [required] one, a mandatory checkbox, gets the asterisk of required fields ([FieldLabel]).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedSwitchItem(
    headline: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    help: String? = null,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    required: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current

    // The checkable item takes the selected shape and color of the segmented defaults while on
    SegmentedListItem(
        checked = checked,
        onCheckedChange = { value ->
            // Not ToggleOn/ToggleOff: many devices barely vibrate for on and not at all for off
            haptic.confirm()
            onCheckedChange(value)
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        // Announced as switch, not as the checkbox of the checkable item
        modifier = modifier
            .semantics { role = Role.Switch }
            .clickCursor(enabled = enabled),
        enabled = enabled,
        colors = SegmentedListDefaults.colors(),
        leadingContent = leadingContent,
        supportingContent = supporting?.let { { Text(it) } },
        trailingContent = {
            LeadingTrailingContentWrapper {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HelpSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Stays usable while the switch is off limits, it may explain why
                    if (help != null) {
                        // As high as the switch, so the item keeps its height and alignment
                        HelpButton(title = headline, text = help, lineHeight = SwitchHeight)
                    }
                    Switch(checked = checked, onCheckedChange = null, enabled = enabled)
                }
            }
        },
    ) {
        // A headline wraps, unlike a field's label
        FieldLabel(text = headline, required = required, maxLines = Int.MAX_VALUE)
    }
}

// What a button group keeps between its containers
private val HelpSpacing = 12.dp

// Material's switch track
private val SwitchHeight = 32.dp

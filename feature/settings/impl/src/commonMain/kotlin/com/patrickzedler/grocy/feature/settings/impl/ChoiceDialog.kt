package com.patrickzedler.grocy.feature.settings.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import org.jetbrains.compose.resources.stringResource

/**
 * A setting's single choice between [options], opened from its [SettingDialogItem]: a choice
 * takes effect and closes the dialog, like the language's.
 */
@Composable
internal fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismissRequest: () -> Unit,
    description: @Composable (T) -> String? = { null },
) {
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ChoiceDialogContent(
            title = title,
            options = options,
            selected = selected,
            label = label,
            description = description,
            onSelect = { option ->
                onDismissRequest()
                if (option != selected) onSelect(option)
            },
            onCloseClick = onDismissRequest,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <T> ChoiceDialogContent(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    description: @Composable (T) -> String?,
    onSelect: (T) -> Unit,
    onCloseClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    ScrollableAlertDialogContent(
        title = { Text(title) },
        confirmButton = {
            TextButton(
                onClick = {
                    haptic.confirm()
                    onCloseClick()
                },
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.action_close))
            }
        },
    ) {
        // Announced together as one choice
        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            options.forEachIndexed { index, option ->
                val supporting = description(option)
                SegmentedListItem(
                    selected = option == selected,
                    onClick = {
                        haptic.confirm()
                        onSelect(option)
                    },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = options.size),
                    colors = SegmentedListDefaults.colors(),
                    modifier = Modifier.fillMaxWidth().clickCursor(),
                    verticalAlignment = Alignment.CenterVertically,
                    leadingContent = {
                        LeadingTrailingContentWrapper {
                            // The item handles the click, the radio button only shows the choice
                            RadioButton(selected = option == selected, onClick = null)
                        }
                    },
                    supportingContent = supporting?.let { { Text(it) } },
                    content = { Text(label(option)) },
                )
            }
        }
    }
}

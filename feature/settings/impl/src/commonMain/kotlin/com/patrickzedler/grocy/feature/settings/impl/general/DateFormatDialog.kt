package com.patrickzedler.grocy.feature.settings.impl.general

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.model.AppDateFormat
import com.patrickzedler.grocy.core.model.text.formatDate
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.behavior_date_order_automatic
import com.patrickzedler.grocy.core.resources.ic_rounded_calendar_month
import com.patrickzedler.grocy.core.resources.settings_date_format
import org.jetbrains.compose.resources.stringResource

/** The item that opens [DateFormatDialog], with the chosen format as an example. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DateFormatItem(
    selected: AppDateFormat,
    onClick: () -> Unit,
    index: Int,
    count: Int,
) {
    val haptic = LocalHapticFeedback.current
    val today = remember { todayEpochDay() }
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { SettingIcon(Res.drawable.ic_rounded_calendar_month) },
        supportingContent = { Text(dateFormatLabel(selected, today)) },
        content = { Text(stringResource(Res.string.settings_date_format)) },
    )
}

/** Single choice of the date format; choosing one closes the dialog. */
@Composable
internal fun DateFormatDialog(
    selected: AppDateFormat,
    onSelect: (AppDateFormat) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        DateFormatContent(
            selected = selected,
            onSelect = { format ->
                onDismissRequest()
                if (format != selected) onSelect(format)
            },
            onCloseClick = onDismissRequest,
        )
    }
}

/** The date formats, each shown with today's date, the system one as the language writes it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DateFormatContent(
    selected: AppDateFormat,
    onSelect: (AppDateFormat) -> Unit,
    onCloseClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val today = remember { todayEpochDay() }
    val formats = AppDateFormat.entries
    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.settings_date_format)) },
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
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            formats.forEachIndexed { index, format ->
                SegmentedListItem(
                    selected = format == selected,
                    onClick = {
                        haptic.confirm()
                        onSelect(format)
                    },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = formats.size),
                    colors = SegmentedListDefaults.colors(),
                    modifier = Modifier.fillMaxWidth().clickCursor(),
                    verticalAlignment = Alignment.CenterVertically,
                    leadingContent = {
                        LeadingTrailingContentWrapper {
                            // The item handles the click, the radio button only shows the choice
                            RadioButton(selected = format == selected, onClick = null)
                        }
                    },
                    content = { Text(dateFormatLabel(format, today)) },
                )
            }
        }
    }
}

/** [today] in [format], the system's format named as such. */
@Composable
private fun dateFormatLabel(format: AppDateFormat, today: Long): String {
    val example = formatDate(today, format)
    return if (format == AppDateFormat.SYSTEM) {
        stringResource(Res.string.behavior_date_order_automatic, example)
    } else {
        example
    }
}

@Preview
@Composable
private fun DateFormatPreview() {
    GrocyTheme {
        DateFormatContent(selected = AppDateFormat.SYSTEM, onSelect = {}, onCloseClick = {})
    }
}

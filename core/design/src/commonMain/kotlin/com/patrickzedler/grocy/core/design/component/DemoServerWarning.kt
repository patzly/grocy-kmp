package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.ic_rounded_dns
import com.patrickzedler.grocy.core.resources.ic_rounded_warning
import com.patrickzedler.grocy.core.resources.settings_server_demo
import com.patrickzedler.grocy.core.resources.settings_server_demo_dialog
import com.patrickzedler.grocy.core.resources.settings_server_demo_open_settings
import com.patrickzedler.grocy.core.resources.settings_server_demo_warning
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The warning that the app is logged in to Grocy's public demo: everything entered there is
 * public until the daily reset. Tapping it opens a dialog that warns in more detail; with
 * [onServerSettingsClick] the dialog leads to the server settings, where the user chooses another
 * demo or logs out. The server settings themselves leave it out.
 */
@Composable
fun DemoServerWarning(
    modifier: Modifier = Modifier,
    onServerSettingsClick: (() -> Unit)? = null,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }

    WarningItem(
        title = stringResource(Res.string.settings_server_demo),
        text = stringResource(Res.string.settings_server_demo_warning),
        modifier = modifier,
        onClick = { showDialog = true },
    )

    if (showDialog) {
        DemoServerDialog(
            onServerSettingsClick = onServerSettingsClick?.let { open ->
                {
                    showDialog = false
                    open()
                }
            },
            onDismissRequest = { showDialog = false },
        )
    }
}

/**
 * The demo's warning in detail. The way to the server settings is a button below the text, an
 * action of the warning; the dialog's own button only closes it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DemoServerDialog(
    onServerSettingsClick: (() -> Unit)?,
    onDismissRequest: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ScrollableAlertDialogContent(
            icon = {
                Icon(painterResource(Res.drawable.ic_rounded_warning), contentDescription = null)
            },
            title = { Text(stringResource(Res.string.settings_server_demo)) },
            // A warning, like the item that opens it
            iconContentColor = MaterialTheme.colorScheme.error,
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.confirm()
                        onDismissRequest()
                    },
                    modifier = Modifier.clickCursor(),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.action_close))
                }
            },
            scrollableContentPadding = PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FormattedText(
                    text = stringResource(Res.string.settings_server_demo_dialog),
                    isDialog = true,
                )
                if (onServerSettingsClick != null) {
                    FilledTonalButton(
                        onClick = {
                            haptic.confirm()
                            onServerSettingsClick()
                        },
                        modifier = Modifier.fillMaxWidth().clickCursor(),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_dns),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(Res.string.settings_server_demo_open_settings))
                    }
                }
            }
        }
    }
}

/**
 * A warning the user must not overlook, e.g. [DemoServerWarning]. A group of its own with its
 * icon and [title] in the error color, so it cannot be taken for a setting; on the item's
 * surface, since an error container stands out too little from the background around it. With
 * [onClick] it leads to where the user deals with it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WarningItem(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val error = MaterialTheme.colorScheme.error
    val shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1)
    val colors = ListItemDefaults.segmentedColors(
        contentColor = error,
        leadingContentColor = error,
    )
    val leading = @Composable {
        LeadingTrailingContentWrapper {
            Icon(painterResource(Res.drawable.ic_rounded_warning), contentDescription = null)
        }
    }
    val supporting = @Composable { Text(text) }
    val titleContent = @Composable {
        Text(text = title, style = MaterialTheme.typography.bodyLargeEmphasized)
    }

    if (onClick != null) {
        val haptic = LocalHapticFeedback.current
        SegmentedListItem(
            onClick = {
                haptic.confirm()
                onClick()
            },
            shapes = shapes,
            colors = colors,
            modifier = modifier.fillMaxWidth().clickCursor(),
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = leading,
            supportingContent = supporting,
            content = titleContent,
        )
    } else {
        ListItem(
            modifier = modifier.fillMaxWidth(),
            leadingContent = leading,
            supportingContent = supporting,
            shapes = shapes,
            colors = colors,
            content = titleContent,
        )
    }
}

package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import com.patrickzedler.grocy.core.resources.ic_rounded_warning
import com.patrickzedler.grocy.core.resources.settings_server_demo
import com.patrickzedler.grocy.core.resources.settings_server_demo_dialog
import com.patrickzedler.grocy.core.resources.settings_server_demo_warning
import com.patrickzedler.grocy.core.resources.settings_server_logout
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The warning that the app is logged in to Grocy's public demo: everything entered there is
 * public until the daily reset. Tapping it opens a dialog that warns in more detail and offers
 * the way out of the demo, [onLogoutClick], to log in to an own server. Nothing of the user's is
 * lost with it, so the dialog is the only question.
 */
@Composable
fun DemoServerWarning(onLogoutClick: () -> Unit, modifier: Modifier = Modifier) {
    var showDialog by rememberSaveable { mutableStateOf(false) }

    WarningItem(
        title = stringResource(Res.string.settings_server_demo),
        text = stringResource(Res.string.settings_server_demo_warning),
        modifier = modifier,
        isFilled = true,
        onClick = { showDialog = true },
    )

    if (showDialog) {
        DemoServerDialog(
            onLogoutClick = {
                showDialog = false
                onLogoutClick()
            },
            onDismissRequest = { showDialog = false },
        )
    }
}

/** The demo's warning in detail in the error color, logging out as its main action. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DemoServerDialog(onLogoutClick: () -> Unit, onDismissRequest: () -> Unit) {
    val haptic = LocalHapticFeedback.current

    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ScrollableAlertDialogContent(
            icon = {
                Icon(painterResource(Res.drawable.ic_rounded_warning), contentDescription = null)
            },
            title = { Text(stringResource(Res.string.settings_server_demo)) },
            // A warning, like the item that opens it
            iconContentColor = MaterialTheme.colorScheme.error,
            // The way out of the demo stands out from closing
            confirmButton = {
                Button(
                    onClick = {
                        haptic.confirm()
                        onLogoutClick()
                    },
                    modifier = Modifier.clickCursor(),
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(Res.string.settings_server_logout))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.confirm()
                        onDismissRequest()
                    },
                    modifier = Modifier.clickCursor(),
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(Res.string.action_close))
                }
            },
            scrollableContentPadding = PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp),
        ) {
            FormattedText(
                text = stringResource(Res.string.settings_server_demo_dialog),
                isDialog = true,
            )
        }
    }
}

/**
 * A warning the user must not overlook, e.g. [DemoServerWarning]. A group of its own with its
 * icon and [title] in the error color, so it cannot be taken for a setting; on the item's
 * surface, since an error container stands out too little from the background around it. With
 * [onClick] it leads to where the user deals with it.
 *
 * @param isFilled the whole item in the error color with its content on it, for the demo, which
 *   has to stand out the most.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WarningItem(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    isFilled: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val error = MaterialTheme.colorScheme.error
    val shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1)
    val colors = if (isFilled) {
        val onError = MaterialTheme.colorScheme.onError
        ListItemDefaults.segmentedColors(
            containerColor = error,
            contentColor = onError,
            leadingContentColor = onError,
            supportingContentColor = onError,
        )
    } else {
        ListItemDefaults.segmentedColors(contentColor = error, leadingContentColor = error)
    }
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

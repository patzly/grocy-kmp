package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_warning
import com.patrickzedler.grocy.core.resources.settings_server_demo
import com.patrickzedler.grocy.core.resources.settings_server_demo_warning
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The warning that the app is logged in to Grocy's public demo: everything entered there is
 * public until the daily reset. With [onClick] it leads somewhere, e.g. the server settings.
 */
@Composable
fun DemoServerWarning(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    WarningItem(
        title = stringResource(Res.string.settings_server_demo),
        text = stringResource(Res.string.settings_server_demo_warning),
        modifier = modifier,
        onClick = onClick,
    )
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

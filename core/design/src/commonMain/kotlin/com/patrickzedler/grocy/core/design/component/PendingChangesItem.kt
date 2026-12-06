package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_sync
import com.patrickzedler.grocy.core.resources.ic_rounded_sync_problem
import com.patrickzedler.grocy.core.resources.pending_not_sent
import com.patrickzedler.grocy.core.resources.pending_sending_failed
import com.patrickzedler.grocy.core.resources.pending_waiting
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The entry to the page of what waits to be sent, shown only while [overview] is not empty:
 * how many changes wait for a connection and how many executions were not sent, the first line
 * and the icon in the error color once sending failed or something was discarded, why below it.
 * A segmented item at [index] of [count].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PendingChangesItem(
    overview: PendingOverview,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val isAlert = overview.hasFailed || overview.discarded.isNotEmpty()
    val waiting = overview.count.takeIf { it > 0 }?.let {
        pluralStringResource(Res.plurals.pending_waiting, it, it)
    }
    val notSent = overview.discarded.size.takeIf { it > 0 }?.let {
        pluralStringResource(Res.plurals.pending_not_sent, it, it)
    }
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = modifier
            .fillMaxWidth()
            .clickCursor()
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painter = painterResource(
                        if (isAlert) {
                            Res.drawable.ic_rounded_sync_problem
                        } else {
                            Res.drawable.ic_rounded_sync
                        },
                    ),
                    contentDescription = null,
                    tint = if (isAlert) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        },
        supportingContent = when {
            waiting != null && notSent != null -> {
                { Text(notSent) }
            }
            overview.hasFailed -> {
                { Text(stringResource(Res.string.pending_sending_failed)) }
            }
            else -> null
        },
        content = {
            Text(
                text = waiting ?: notSent.orEmpty(),
                color = if (isAlert) MaterialTheme.colorScheme.error else Color.Unspecified,
            )
        },
    )
}

package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_reload
import com.patrickzedler.grocy.core.resources.app_name
import com.patrickzedler.grocy.core.resources.ic_rounded_refresh
import com.patrickzedler.grocy.core.resources.ic_rounded_sync
import com.patrickzedler.grocy.core.resources.ic_rounded_sync_problem
import com.patrickzedler.grocy.core.resources.pending_not_sent
import com.patrickzedler.grocy.core.resources.pending_sending_failed
import com.patrickzedler.grocy.core.resources.pending_waiting
import com.patrickzedler.grocy.core.wear.WearHomeSection
import com.patrickzedler.grocy.core.wear.WearHomeState
import com.patrickzedler.grocy.core.wear.WearPendingViewModel
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearSectionStatus
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The start page: what waits to be sent, only while something does, then a button per area of
 * the server with what it counts, in the error colors while something is overdue. The edge
 * button downloads everything again.
 */
@Composable
internal fun WearHomeScreen(
    state: WearHomeState,
    pendingViewModel: WearPendingViewModel,
    isRefreshing: Boolean,
    onSectionClick: (WearSection) -> Unit,
    onPendingClick: () -> Unit,
    onReloadClick: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val pending by pendingViewModel.overview.collectAsStateWithLifecycle()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onReloadClick()
                },
                buttonSize = EdgeButtonSize.Small,
                enabled = !isRefreshing,
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                } else {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_refresh),
                        contentDescription = stringResource(Res.string.action_reload),
                    )
                }
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item(key = "title") {
                ListHeader(
                    modifier = Modifier
                        .transformedHeight(this, spec)
                        .semantics { heading() },
                ) {
                    Text(stringResource(Res.string.app_name))
                }
            }
            if (!pending.isEmpty) {
                item(key = "pending") {
                    PendingCard(
                        overview = pending,
                        onClick = onPendingClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                    )
                }
            }
            items(state.sections, key = { it.section }) { section ->
                SectionButton(
                    section = section,
                    onClick = { onSectionClick(section.section) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                )
            }
        }
    }
}

/**
 * How many changes wait for a connection and how many executions were not sent, in the error
 * colors once sending failed or something was discarded, like the phone's entry to its page.
 */
@Composable
private fun PendingCard(
    overview: PendingOverview,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    val isAlert = overview.hasFailed || overview.discarded.isNotEmpty()
    val waiting = overview.count.takeIf { it > 0 }?.let {
        pluralStringResource(Res.plurals.pending_waiting, it, it)
    }
    val notSent = overview.discarded.size.takeIf { it > 0 }?.let {
        pluralStringResource(Res.plurals.pending_not_sent, it, it)
    }
    val secondary = when {
        waiting != null && notSent != null -> notSent
        overview.hasFailed -> stringResource(Res.string.pending_sending_failed)
        else -> null
    }
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        transformation = transformation,
        colors = if (isAlert) {
            LocalWearStatusColors.current.overdue.buttonColors()
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        icon = {
            Icon(
                painter = painterResource(
                    if (isAlert) {
                        Res.drawable.ic_rounded_sync_problem
                    } else {
                        Res.drawable.ic_rounded_sync
                    },
                ),
                contentDescription = null,
            )
        },
        secondaryLabel = secondary?.let { { Text(it, maxLines = 3) } },
        label = { Text(waiting ?: notSent.orEmpty(), maxLines = 3) },
    )
}

/** An area: its icon and name, what it counts below. */
@Composable
private fun SectionButton(
    section: WearHomeSection,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    val name = stringResource(section.section.title)
    val parts = statusParts(section.status)
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        // TalkBack reads the counts as a sentence, not with the dots between them
        modifier = modifier.semantics {
            contentDescription = (listOf(name) + parts).joinToString(", ")
        },
        transformation = transformation,
        colors = if (section.isAlert) {
            LocalWearStatusColors.current.overdue.buttonColors()
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        icon = {
            Icon(painter = painterResource(section.section.icon), contentDescription = null)
        },
        secondaryLabel = parts.takeIf { it.isNotEmpty() }?.let {
            { Text(it.joinToString(" · "), maxLines = 2) }
        },
        label = { Text(name, maxLines = 2) },
    )
}

/** What [status] tells, each count a part of its own; nothing while it is unknown. */
@Composable
private fun statusParts(status: WearSectionStatus): List<String> = areaStatusParts(
    status = status,
    plural = { text, count -> pluralStringResource(text, count, count) },
    string = { stringResource(it) },
)

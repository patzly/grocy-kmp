package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.PendingChange
import com.patrickzedler.grocy.core.model.sync.PendingChangeKind
import com.patrickzedler.grocy.core.model.sync.PendingGroup
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.dateTimeText
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.chore_skipped
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import com.patrickzedler.grocy.core.resources.ic_rounded_sync
import com.patrickzedler.grocy.core.resources.ic_rounded_sync_problem
import com.patrickzedler.grocy.core.resources.masterdata_batteries
import com.patrickzedler.grocy.core.resources.masterdata_chores
import com.patrickzedler.grocy.core.resources.meal_plan_title
import com.patrickzedler.grocy.core.resources.pending_battery_charged
import com.patrickzedler.grocy.core.resources.pending_battery_undone
import com.patrickzedler.grocy.core.resources.pending_chore_done
import com.patrickzedler.grocy.core.resources.pending_chore_undone
import com.patrickzedler.grocy.core.resources.pending_discard_message
import com.patrickzedler.grocy.core.resources.pending_discard_title
import com.patrickzedler.grocy.core.resources.pending_discarded
import com.patrickzedler.grocy.core.resources.pending_discarded_by
import com.patrickzedler.grocy.core.resources.pending_discarded_title
import com.patrickzedler.grocy.core.resources.pending_dismiss
import com.patrickzedler.grocy.core.resources.pending_empty
import com.patrickzedler.grocy.core.resources.pending_meal_plan_done
import com.patrickzedler.grocy.core.resources.pending_meal_plan_undone
import com.patrickzedler.grocy.core.resources.pending_refused
import com.patrickzedler.grocy.core.resources.pending_send_now
import com.patrickzedler.grocy.core.resources.pending_shopping_list_items
import com.patrickzedler.grocy.core.resources.pending_shopping_list_notes
import com.patrickzedler.grocy.core.resources.pending_task_done
import com.patrickzedler.grocy.core.resources.pending_task_undone
import com.patrickzedler.grocy.core.resources.pending_title
import com.patrickzedler.grocy.core.resources.pending_unknown_name
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.sync_not_sent
import com.patrickzedler.grocy.core.resources.sync_sending
import com.patrickzedler.grocy.core.resources.tasks_title
import com.patrickzedler.grocy.core.wear.WearPendingViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What was done offline and waits to be sent, like the phone's page: every change by area with
 * where it stands, a tap asks whether to discard it; then the executions that were not sent with
 * why, a tap hides one. The edge button sends everything at once.
 */
@Composable
internal fun WearPendingScreen(viewModel: WearPendingViewModel) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val discarding by viewModel.discarding.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current

    // Only what waits can be sent, discarded notices alone have nothing for the edge button
    val list: @Composable (PaddingValues) -> Unit = { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item(key = "title") {
                ListHeader(
                    modifier = Modifier
                        .transformedHeight(this, spec)
                        .semantics { heading() },
                ) {
                    Text(stringResource(Res.string.pending_title))
                }
            }
            if (overview.changes.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.pending_empty),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            overview.groups.forEach { (group, changes) ->
                item(key = group) {
                    ListHeader(
                        modifier = Modifier
                            .animateItem()
                            .transformedHeight(this, spec)
                            .semantics { heading() },
                    ) {
                        Text(stringResource(group.title))
                    }
                }
                items(changes, key = { it.target.toString() }) { change ->
                    ChangeButton(
                        change = change,
                        onClick = { viewModel.askDiscard(change) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                    )
                }
            }
            if (overview.discarded.isNotEmpty()) {
                item(key = "discarded") {
                    ListHeader(
                        modifier = Modifier
                            .animateItem()
                            .transformedHeight(this, spec)
                            .semantics { heading() },
                    ) {
                        Text(stringResource(Res.string.pending_discarded_title))
                    }
                }
                items(overview.discarded, key = { "discarded-${it.id}" }) { discarded ->
                    DiscardedButton(
                        discarded = discarded,
                        onClick = { viewModel.dismiss(discarded.id) },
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
    if (overview.changes.isNotEmpty()) {
        ScreenScaffold(
            scrollState = listState,
            edgeButton = {
                EdgeButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        viewModel.sendNow()
                    },
                    enabled = !isSending,
                ) {
                    if (isSending) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    } else {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_sync),
                            contentDescription = null,
                        )
                    }
                    Text(stringResource(Res.string.pending_send_now))
                }
            },
            content = { list(it) },
        )
    } else {
        ScreenScaffold(scrollState = listState, content = { list(it.withCenteredEnd()) })
    }

    val change = discarding
    AlertDialog(
        visible = change != null,
        onDismissRequest = viewModel::cancelDiscard,
        title = { Text(stringResource(Res.string.pending_discard_title)) },
        text = change?.let {
            { Text(stringResource(Res.string.pending_discard_message, changeName(it))) }
        },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    viewModel.confirmDiscard()
                },
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    viewModel.cancelDiscard()
                },
            )
        },
    )
}

/** A change: whose, what and when, the icon telling whether sending failed. */
@Composable
private fun ChangeButton(
    change: PendingChange,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    val failed = change.sync == SyncState.FAILED
    val state = stringResource(if (failed) Res.string.sync_not_sent else Res.string.sync_sending)
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier,
        transformation = transformation,
        colors = ButtonDefaults.filledTonalButtonColors(
            iconColor = if (failed) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
        icon = {
            Icon(
                painter = painterResource(
                    if (failed) {
                        Res.drawable.ic_rounded_sync_problem
                    } else {
                        Res.drawable.ic_rounded_sync
                    },
                ),
                contentDescription = state,
            )
        },
        secondaryLabel = { Text(changeText(change), maxLines = 2) },
        label = { Text(changeName(change), maxLines = 2) },
    )
}

/** An execution that was not sent, whose and why, in the error colors; a tap hides it. */
@Composable
private fun DiscardedButton(
    discarded: DiscardedExecution,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    val hide = stringResource(Res.string.pending_dismiss)
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier,
        transformation = transformation,
        colors = LocalWearStatusColors.current.overdue.buttonColors(),
        // A tap hides the notice, which the icon shows like the phone's button
        icon = {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_close),
                contentDescription = hide,
            )
        },
        secondaryLabel = { Text(discardedText(discarded), maxLines = 6) },
        label = {
            Text(
                text = discarded.name ?: stringResource(Res.string.pending_unknown_name),
                maxLines = 2,
            )
        },
    )
}

private val PendingGroup.title: StringResource
    get() = when (this) {
        PendingGroup.CHORES -> Res.string.masterdata_chores
        PendingGroup.BATTERIES -> Res.string.masterdata_batteries
        PendingGroup.TASKS -> Res.string.tasks_title
        PendingGroup.MEAL_PLAN -> Res.string.meal_plan_title
        PendingGroup.SHOPPING_LIST -> Res.string.shopping_list_list
    }

@Composable
private fun changeName(change: PendingChange): String =
    change.name ?: stringResource(Res.string.pending_unknown_name)

/** What the change is, with its time where it has one. */
@Composable
private fun changeText(change: PendingChange): String {
    val what = when (change.kind) {
        PendingChangeKind.CHORE_DONE -> stringResource(Res.string.pending_chore_done)
        PendingChangeKind.CHORE_SKIPPED -> stringResource(Res.string.chore_skipped)
        PendingChangeKind.CHORE_UNDONE -> stringResource(Res.string.pending_chore_undone)
        PendingChangeKind.BATTERY_CHARGED -> stringResource(Res.string.pending_battery_charged)
        PendingChangeKind.BATTERY_UNDONE -> stringResource(Res.string.pending_battery_undone)
        PendingChangeKind.TASK_DONE -> stringResource(Res.string.pending_task_done)
        PendingChangeKind.TASK_UNDONE -> stringResource(Res.string.pending_task_undone)
        PendingChangeKind.MEAL_PLAN_DONE -> stringResource(Res.string.pending_meal_plan_done)
        PendingChangeKind.MEAL_PLAN_UNDONE -> stringResource(Res.string.pending_meal_plan_undone)
        PendingChangeKind.SHOPPING_LIST_ITEMS -> pluralStringResource(
            Res.plurals.pending_shopping_list_items,
            change.count,
            change.count,
        )
        PendingChangeKind.SHOPPING_LIST_NOTES ->
            stringResource(Res.string.pending_shopping_list_notes)
    }
    return listOfNotNull(what, change.time?.let(::dateTimeText)).joinToString(" · ")
}

@Composable
private fun discardedText(discarded: DiscardedExecution): String {
    val ownTime = dateTimeText(discarded.trackedTime)
    val lastTracked = discarded.serverLastTracked ?: return listOfNotNull(
        stringResource(Res.string.pending_refused, ownTime),
        discarded.serverMessage,
    ).joinToString("\n")
    val serverTime = dateTimeText(lastTracked)
    return discarded.serverDoneBy?.let {
        stringResource(Res.string.pending_discarded_by, it, serverTime, ownTime)
    } ?: stringResource(Res.string.pending_discarded, serverTime, ownTime)
}

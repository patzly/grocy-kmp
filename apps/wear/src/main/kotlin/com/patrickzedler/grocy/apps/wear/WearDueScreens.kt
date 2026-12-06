package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.dateTimeText
import com.patrickzedler.grocy.core.model.text.relativeDateTimeLabel
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_undo
import com.patrickzedler.grocy.core.resources.batteries_charged_sending
import com.patrickzedler.grocy.core.resources.batteries_last_charged
import com.patrickzedler.grocy.core.resources.batteries_next_charge
import com.patrickzedler.grocy.core.resources.batteries_status_due_soon
import com.patrickzedler.grocy.core.resources.batteries_status_due_today
import com.patrickzedler.grocy.core.resources.batteries_status_overdue
import com.patrickzedler.grocy.core.resources.battery_charge_cycles_count
import com.patrickzedler.grocy.core.resources.chore_last_done_by
import com.patrickzedler.grocy.core.resources.chore_never
import com.patrickzedler.grocy.core.resources.chore_skip
import com.patrickzedler.grocy.core.resources.chore_skipped
import com.patrickzedler.grocy.core.resources.chore_tracked_count
import com.patrickzedler.grocy.core.resources.chores_assigned_to
import com.patrickzedler.grocy.core.resources.chores_assigned_to_me
import com.patrickzedler.grocy.core.resources.chores_done_sending
import com.patrickzedler.grocy.core.resources.chores_last_tracked
import com.patrickzedler.grocy.core.resources.chores_next_tracking
import com.patrickzedler.grocy.core.resources.chores_skipped_sending
import com.patrickzedler.grocy.core.resources.chores_status_due_soon
import com.patrickzedler.grocy.core.resources.chores_status_due_today
import com.patrickzedler.grocy.core.resources.chores_status_overdue
import com.patrickzedler.grocy.core.resources.ic_rounded_battery_charging_full
import com.patrickzedler.grocy.core.resources.ic_rounded_check
import com.patrickzedler.grocy.core.resources.ic_rounded_fast_forward
import com.patrickzedler.grocy.core.resources.ic_rounded_sync
import com.patrickzedler.grocy.core.resources.ic_rounded_sync_problem
import com.patrickzedler.grocy.core.resources.ic_rounded_undo
import com.patrickzedler.grocy.core.resources.masterdata_batteries
import com.patrickzedler.grocy.core.resources.masterdata_chores
import com.patrickzedler.grocy.core.resources.sync_not_sent
import com.patrickzedler.grocy.core.resources.wear_battery_charged
import com.patrickzedler.grocy.core.resources.wear_chore_done
import com.patrickzedler.grocy.core.resources.wear_due_later
import com.patrickzedler.grocy.core.resources.wear_login_failed
import com.patrickzedler.grocy.core.resources.wear_nothing_due
import com.patrickzedler.grocy.core.resources.wear_show_all
import com.patrickzedler.grocy.core.resources.wear_track_failed
import com.patrickzedler.grocy.core.resources.wear_undo_failed
import com.patrickzedler.grocy.core.resources.wear_undone
import com.patrickzedler.grocy.core.wear.WearDueDetail
import com.patrickzedler.grocy.core.wear.WearDueDetailViewModel
import com.patrickzedler.grocy.core.wear.WearDueEvent
import com.patrickzedler.grocy.core.wear.WearDueGroup
import com.patrickzedler.grocy.core.wear.WearDueItem
import com.patrickzedler.grocy.core.wear.WearDueListViewModel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The texts and icons that set chores and batteries apart on their shared pages. */
internal enum class WearDueKind(
    val title: StringResource,
    val overdue: StringResource,
    val dueToday: StringResource,
    val dueSoon: StringResource,
    /** Grocy's main button, short enough for the edge button and its confirmation. */
    val track: StringResource,
    val trackIcon: DrawableResource,
    val sending: StringResource,
    val next: StringResource,
    val last: StringResource,
    val count: StringResource,
) {
    CHORES(
        title = Res.string.masterdata_chores,
        overdue = Res.string.chores_status_overdue,
        dueToday = Res.string.chores_status_due_today,
        dueSoon = Res.string.chores_status_due_soon,
        track = Res.string.wear_chore_done,
        trackIcon = Res.drawable.ic_rounded_check,
        sending = Res.string.chores_done_sending,
        next = Res.string.chores_next_tracking,
        last = Res.string.chores_last_tracked,
        count = Res.string.chore_tracked_count,
    ),
    BATTERIES(
        title = Res.string.masterdata_batteries,
        overdue = Res.string.batteries_status_overdue,
        dueToday = Res.string.batteries_status_due_today,
        dueSoon = Res.string.batteries_status_due_soon,
        track = Res.string.wear_battery_charged,
        trackIcon = Res.drawable.ic_rounded_battery_charging_full,
        sending = Res.string.batteries_charged_sending,
        next = Res.string.batteries_next_charge,
        last = Res.string.batteries_last_charged,
        count = Res.string.battery_charge_cycles_count,
    ),
}

/**
 * The chores or batteries that are due, grouped like Grocy's overview in its status colors, what
 * was tracked offline last; below them "Show all" and Grocy's "Assigned to me". A tap opens the
 * item.
 */
@Composable
internal fun WearDueListScreen(
    kind: WearDueKind,
    viewModel: WearDueListViewModel,
    onItemClick: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val today = remember { todayEpochDay() }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item(key = "title") {
                ListHeader(
                    modifier = Modifier
                        .transformedHeight(this, spec)
                        .semantics { heading() },
                ) {
                    Text(stringResource(kind.title))
                }
            }
            when {
                state.isLoading -> item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                state.sections.isEmpty() -> item(key = "empty") {
                    Text(
                        text = stringResource(
                            if (state.isFailed) {
                                Res.string.wear_login_failed
                            } else {
                                Res.string.wear_nothing_due
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            state.sections.forEach { section ->
                item(key = section.group.name) {
                    ListHeader(
                        modifier = Modifier
                            .animateItem()
                            .transformedHeight(this, spec)
                            .semantics { heading() },
                    ) {
                        Text(groupTitle(kind, section.group))
                    }
                }
                items(section.items, key = { "${section.group}-${it.id}" }) { item ->
                    DueItemButton(
                        kind = kind,
                        item = item,
                        group = section.group,
                        today = today,
                        onClick = { onItemClick(item.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                    )
                }
            }
            if (!state.isLoading) {
                item(key = "show-all") {
                    val count = state.hiddenCount.takeIf { it > 0 }
                    SwitchButton(
                        checked = state.showsAll,
                        onCheckedChange = {
                            haptic.performHapticFeedback(toggleFeedback(it))
                            viewModel.setShowAll(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        secondaryLabel = count?.let { { Text(it.toString()) } },
                        label = { Text(stringResource(Res.string.wear_show_all)) },
                    )
                }
            }
            state.onlyMine?.let { onlyMine ->
                item(key = "only-mine") {
                    SwitchButton(
                        checked = onlyMine,
                        onCheckedChange = {
                            haptic.performHapticFeedback(toggleFeedback(it))
                            viewModel.setOnlyMine(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        label = { Text(stringResource(Res.string.chores_assigned_to_me)) },
                    )
                }
            }
        }
    }
}

internal fun toggleFeedback(on: Boolean) =
    if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff

@Composable
private fun groupTitle(kind: WearDueKind, group: WearDueGroup): String = stringResource(
    when (group) {
        WearDueGroup.OVERDUE -> kind.overdue
        WearDueGroup.DUE_TODAY -> kind.dueToday
        WearDueGroup.DUE_SOON -> kind.dueSoon
        WearDueGroup.LATER -> Res.string.wear_due_later
        WearDueGroup.SENDING -> kind.track
    },
)

/**
 * An item: its name, when it is due next and who it is assigned to, in the status color of its
 * group; what was tracked offline says so with the sync icon instead.
 */
@Composable
private fun DueItemButton(
    kind: WearDueKind,
    item: WearDueItem,
    group: WearDueGroup,
    today: Long,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    val secondary = listOfNotNull(
        item.queued?.let { stringResource(sendingText(kind, it.skipped)) }
            ?: item.next?.let { relativeDateTimeLabel(it, today, item.dateOnly) },
        item.assignedTo,
    ).joinToString(" · ")
    val colors = LocalWearStatusColors.current
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier,
        transformation = transformation,
        colors = when (group) {
            WearDueGroup.OVERDUE -> colors.overdue.buttonColors()
            WearDueGroup.DUE_TODAY -> colors.dueToday.buttonColors()
            WearDueGroup.DUE_SOON -> colors.dueSoon.buttonColors()
            WearDueGroup.LATER,
            WearDueGroup.SENDING,
            -> ButtonDefaults.filledTonalButtonColors()
        },
        icon = item.queued?.let { queued -> { QueuedIcon(queued.sync) } },
        secondaryLabel = secondary.takeIf { it.isNotEmpty() }?.let { { Text(it, maxLines = 2) } },
        label = { Text(item.name, maxLines = 3) },
    )
}

private fun sendingText(kind: WearDueKind, skipped: Boolean): StringResource =
    if (skipped) Res.string.chores_skipped_sending else kind.sending

/** That the booking is not on the server yet; the text beside it says what it was. */
@Composable
private fun QueuedIcon(sync: SyncState) {
    val failed = sync == SyncState.FAILED
    val description = if (failed) stringResource(Res.string.sync_not_sent) else null
    Icon(
        painter = painterResource(
            if (failed) Res.drawable.ic_rounded_sync_problem else Res.drawable.ic_rounded_sync,
        ),
        contentDescription = null,
        modifier = Modifier.semantics { description?.let { contentDescription = it } },
    )
}

/**
 * A chore or battery: when it is due next, when and by whom it was done last, how often; Grocy's
 * main button on the edge, "Skip" for chores above it and "Undo" of what was booked here until
 * the page is left. A confirmation follows every booking.
 */
@Composable
internal fun WearDueDetailScreen(kind: WearDueKind, viewModel: WearDueDetailViewModel) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current

    val current = detail
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        // Tracking again waits until the server has what was tracked offline
        val canTrack = current.item.queued == null && !isBusy
        ScreenScaffold(
            scrollState = listState,
            edgeButton = {
                EdgeButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        viewModel.track(skipped = false)
                    },
                    enabled = canTrack,
                ) {
                    Icon(painter = painterResource(kind.trackIcon), contentDescription = null)
                    Text(stringResource(kind.track))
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
                        Text(current.item.name, maxLines = 3, textAlign = TextAlign.Center)
                    }
                }
                detailFacts(kind, current, spec)
                if (canUndo) {
                    item(key = "undo") {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.undo()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            transformation = SurfaceTransformation(spec),
                            enabled = !isBusy,
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            icon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_undo),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(Res.string.action_undo)) },
                        )
                    }
                } else if (current.canSkip) {
                    item(key = "skip") {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.track(skipped = true)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            transformation = SurfaceTransformation(spec),
                            enabled = canTrack,
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            icon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_fast_forward),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(Res.string.chore_skip)) },
                        )
                    }
                }
            }
        }
    }

    DueEventConfirmation(kind, event, viewModel::onEventShown)
}

/** The facts of the overview card, each a label with its value below. */
private fun TransformingLazyColumnScope.detailFacts(
    kind: WearDueKind,
    detail: WearDueDetail,
    spec: TransformationSpec,
) {
    val item = detail.item
    if (item.queued != null || item.next != null) {
        item(key = "next") {
            Fact(
                label = stringResource(kind.next),
                value = item.queued?.let { stringResource(sendingText(kind, it.skipped)) }
                    ?: dateTimeText(checkNotNull(item.next), item.dateOnly),
                spec = spec,
            )
        }
    }
    item(key = "last") {
        Fact(
            label = stringResource(kind.last),
            value = item.lastTracked?.let { dateTimeText(it, item.dateOnly) }
                ?: stringResource(Res.string.chore_never),
            spec = spec,
        )
    }
    detail.lastDoneBy?.let { name ->
        item(key = "done-by") { Fact(stringResource(Res.string.chore_last_done_by), name, spec) }
    }
    item.assignedTo?.let { name ->
        item(key = "assigned") { Fact(stringResource(Res.string.chores_assigned_to), name, spec) }
    }
    detail.count?.let { count ->
        item(key = "count") { Fact(stringResource(kind.count), count.toString(), spec) }
    }
}

/** A label with its value, read by TalkBack as one. */
@Composable
internal fun TransformingLazyColumnItemScope.Fact(
    label: String,
    value: String,
    spec: TransformationSpec,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

/** The confirmation of a booking: success with its animation, or what failed. */
@Composable
private fun DueEventConfirmation(
    kind: WearDueKind,
    event: WearDueEvent?,
    onShown: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    // The text stays while the dialog fades out after the event was shown
    val lastEvent = remember { mutableStateOf(event) }
    SideEffect { if (event != null) lastEvent.value = event }
    val shown = event ?: lastEvent.value
    val text = when (shown) {
        WearDueEvent.TRACKED -> stringResource(kind.track)
        WearDueEvent.SKIPPED -> stringResource(Res.string.chore_skipped)
        WearDueEvent.UNDONE -> stringResource(Res.string.wear_undone)
        WearDueEvent.TRACK_FAILED -> stringResource(Res.string.wear_track_failed)
        WearDueEvent.UNDO_FAILED -> stringResource(Res.string.wear_undo_failed)
        null -> ""
    }
    val failed = event == WearDueEvent.TRACK_FAILED || event == WearDueEvent.UNDO_FAILED
    LaunchedEffect(failed) {
        if (failed) haptic.performHapticFeedback(HapticFeedbackType.Reject)
    }
    val style = ConfirmationDialogDefaults.curvedTextStyle
    SuccessConfirmationDialog(
        visible = event != null && !failed,
        onDismissRequest = onShown,
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
    FailureConfirmationDialog(
        visible = failed,
        onDismissRequest = onShown,
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
}

package com.patrickzedler.grocy.feature.settings.impl.pending

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.HapticTooltipBox
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.NavigateBackButton
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedListScreen
import com.patrickzedler.grocy.core.design.component.SegmentedTexts
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.smallIconButtonSize
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.PendingChange
import com.patrickzedler.grocy.core.model.sync.PendingChangeKind
import com.patrickzedler.grocy.core.model.sync.PendingGroup
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import com.patrickzedler.grocy.core.model.sync.PendingTarget
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.dateTimeText
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_cancel
import com.patrickzedler.grocy.core.resources.action_discard
import com.patrickzedler.grocy.core.resources.chore_skipped
import com.patrickzedler.grocy.core.resources.data_save_failed_details
import com.patrickzedler.grocy.core.resources.ic_rounded_battery_charging_full
import com.patrickzedler.grocy.core.resources.ic_rounded_checklist
import com.patrickzedler.grocy.core.resources.ic_rounded_cleaning_services
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import com.patrickzedler.grocy.core.resources.ic_rounded_restaurant
import com.patrickzedler.grocy.core.resources.ic_rounded_shopping_cart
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
import com.patrickzedler.grocy.core.resources.pending_dismiss_all
import com.patrickzedler.grocy.core.resources.pending_empty
import com.patrickzedler.grocy.core.resources.pending_explanation
import com.patrickzedler.grocy.core.resources.pending_meal_plan_done
import com.patrickzedler.grocy.core.resources.pending_meal_plan_undone
import com.patrickzedler.grocy.core.resources.pending_refused
import com.patrickzedler.grocy.core.resources.pending_rule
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
import com.patrickzedler.grocy.feature.settings.impl.QuestionDialog
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What was done offline and waits to be sent, like a mail app's outbox: "Send now", every change
 * by area with where it stands and "Discard" after asking, then the executions that were not
 * sent with why, until the user hides them. Beside a list it fills the detail [pane].
 */
@Composable
internal fun PendingScreen(
    viewModel: PendingViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
    hasBackButton: Boolean = true,
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()

    PendingContent(
        overview = overview,
        isSending = viewModel.isSending,
        pane = pane,
        hasBackButton = hasBackButton,
        onBackClick = onBackClick,
        onSendClick = viewModel::sendNow,
        onDiscardClick = viewModel::askDiscard,
        onDismissClick = viewModel::dismiss,
        onDismissAllClick = viewModel::dismissAll,
        modifier = modifier,
    )

    viewModel.discarding?.let { change ->
        QuestionDialog(
            title = stringResource(Res.string.pending_discard_title),
            message = stringResource(Res.string.pending_discard_message, changeName(change)),
            confirmText = stringResource(Res.string.action_discard),
            dismissText = stringResource(Res.string.action_cancel),
            onConfirm = viewModel::confirmDiscard,
            onDismiss = viewModel::cancelDiscard,
        )
    }
}

@Composable
private fun PendingContent(
    overview: PendingOverview,
    isSending: Boolean,
    pane: ScreenPane?,
    hasBackButton: Boolean,
    onBackClick: () -> Unit,
    onSendClick: () -> Unit,
    onDiscardClick: (PendingChange) -> Unit,
    onDismissClick: (Long) -> Unit,
    onDismissAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListScreen(
        title = stringResource(Res.string.pending_title),
        modifier = modifier,
        navigationIcon = { if (hasBackButton) NavigateBackButton(onClick = onBackClick) },
        pane = pane,
    ) {
        pendingGroups(
            overview = overview,
            isSending = isSending,
            onSendClick = onSendClick,
            onDiscardClick = onDiscardClick,
            onDismissClick = onDismissClick,
            onDismissAllClick = onDismissAllClick,
        )
    }
}

private fun LazyListScope.pendingGroups(
    overview: PendingOverview,
    isSending: Boolean,
    onSendClick: () -> Unit,
    onDiscardClick: (PendingChange) -> Unit,
    onDismissClick: (Long) -> Unit,
    onDismissAllClick: () -> Unit,
) {
    segmentedGroup(key = "intro") {
        SegmentedContainer(index = 0, count = 1) {
            if (overview.changes.isEmpty()) {
                SegmentedTexts(
                    headline = stringResource(Res.string.pending_empty),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SegmentedTexts(
                        supporting = stringResource(Res.string.pending_explanation) + " " +
                            stringResource(Res.string.pending_rule),
                    )
                    SendButton(
                        isSending = isSending,
                        onClick = onSendClick,
                        modifier = Modifier.align(Alignment.End),
                    )
                }
            }
        }
    }
    overview.groups.forEach { (group, changes) ->
        segmentedGroup(key = group, title = groupTitle(group)) {
            changes.forEachIndexed { index, change ->
                PendingItem(
                    change = change,
                    index = index,
                    count = changes.size,
                    onDiscardClick = { onDiscardClick(change) },
                )
            }
        }
    }
    if (overview.discarded.isNotEmpty()) {
        segmentedGroup(key = "discarded", title = Res.string.pending_discarded_title) {
            val showsAll = overview.discarded.size > 1
            val count = overview.discarded.size + if (showsAll) 1 else 0
            overview.discarded.forEachIndexed { index, discarded ->
                DiscardedItem(
                    discarded = discarded,
                    index = index,
                    count = count,
                    onDismissClick = { onDismissClick(discarded.id) },
                )
            }
            if (showsAll) {
                DismissAllItem(index = count - 1, count = count, onClick = onDismissAllClick)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SendButton(isSending: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    FilledTonalButton(
        onClick = {
            haptic.confirm()
            onClick()
        },
        enabled = !isSending,
        modifier = modifier.clickCursor(!isSending),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        if (isSending) {
            CircularProgressIndicator(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_sync),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        }
        // Material's buttons leave the space between icon and text to their content
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(Res.string.pending_send_now))
    }
}

/** A change with its area's icon, what it is and when, where it stands and "Discard". */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PendingItem(
    change: PendingChange,
    index: Int,
    count: Int,
    onDiscardClick: () -> Unit,
) {
    val failed = change.sync == SyncState.FAILED
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        leadingContent = { ItemIcon(groupIcon(change.kind.group)) },
        supportingContent = {
            Column {
                Text(changeText(change))
                Text(
                    text = stringResource(
                        if (failed) Res.string.sync_not_sent else Res.string.sync_sending,
                    ),
                    color = if (failed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        },
        trailingContent = {
            CloseButton(
                description = stringResource(Res.string.action_discard),
                onClick = onDiscardClick,
            )
        },
        content = { Text(changeName(change)) },
    )
}

/** An execution that was not sent: whose and when, why, and hiding the notice. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DiscardedItem(
    discarded: DiscardedExecution,
    index: Int,
    count: Int,
    onDismissClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_sync_problem),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        },
        supportingContent = { Text(discardedText(discarded)) },
        trailingContent = {
            CloseButton(
                description = stringResource(Res.string.pending_dismiss),
                onClick = onDismissClick,
            )
        },
        content = {
            Text(discarded.name ?: stringResource(Res.string.pending_unknown_name))
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DismissAllItem(index: Int, count: Int, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { ItemIcon(Res.drawable.ic_rounded_close) },
        content = { Text(stringResource(Res.string.pending_dismiss_all)) },
    )
}

/** The close button of an item: narrow and without a container, like an item's other buttons. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloseButton(description: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    HapticTooltipBox(text = description) {
        IconButton(
            onClick = {
                haptic.confirm()
                onClick()
            },
            modifier = smallIconButtonSize(IconButtonDefaults.IconButtonWidthOption.Narrow)
                .clickCursor(),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_close),
                contentDescription = description,
            )
        }
    }
}

@Composable
private fun ItemIcon(icon: DrawableResource) {
    LeadingTrailingContentWrapper {
        Icon(painter = painterResource(icon), contentDescription = null)
    }
}

private fun groupTitle(group: PendingGroup): StringResource = when (group) {
    PendingGroup.CHORES -> Res.string.masterdata_chores
    PendingGroup.BATTERIES -> Res.string.masterdata_batteries
    PendingGroup.TASKS -> Res.string.tasks_title
    PendingGroup.MEAL_PLAN -> Res.string.meal_plan_title
    PendingGroup.SHOPPING_LIST -> Res.string.shopping_list_list
}

private fun groupIcon(group: PendingGroup): DrawableResource = when (group) {
    PendingGroup.CHORES -> Res.drawable.ic_rounded_cleaning_services
    PendingGroup.BATTERIES -> Res.drawable.ic_rounded_battery_charging_full
    PendingGroup.TASKS -> Res.drawable.ic_rounded_checklist
    PendingGroup.MEAL_PLAN -> Res.drawable.ic_rounded_restaurant
    PendingGroup.SHOPPING_LIST -> Res.drawable.ic_rounded_shopping_cart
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
        PendingChangeKind.SHOPPING_LIST_ITEMS ->
            pluralStringResource(
                Res.plurals.pending_shopping_list_items,
                change.count,
                change.count,
            )
        PendingChangeKind.SHOPPING_LIST_NOTES ->
            stringResource(Res.string.pending_shopping_list_notes)
    }
    val time = change.time?.let { dateTimeText(it, dateOnly = it.length == DATE_LENGTH) }
    return listOfNotNull(what, time).joinToString(" · ")
}

@Composable
private fun discardedText(discarded: DiscardedExecution): String {
    val ownTime = dateTimeText(
        discarded.trackedTime,
        dateOnly = discarded.trackedTime.length == DATE_LENGTH,
    )
    val lastTracked = discarded.serverLastTracked ?: return listOfNotNull(
        stringResource(Res.string.pending_refused, ownTime),
        discarded.serverMessage?.let { stringResource(Res.string.data_save_failed_details, it) },
    ).joinToString("\n")
    val serverTime = dateTimeText(lastTracked, dateOnly = lastTracked.length == DATE_LENGTH)
    return discarded.serverDoneBy?.let {
        stringResource(Res.string.pending_discarded_by, it, serverTime, ownTime)
    } ?: stringResource(Res.string.pending_discarded, serverTime, ownTime)
}

// Track date only chores have their dates alone
private const val DATE_LENGTH = 10

@Preview
@Composable
private fun PendingPreview() {
    GrocyTheme {
        PendingContent(
            overview = PendingOverview(
                changes = listOf(
                    PendingChange(
                        target = PendingTarget.ChoreExecution(1),
                        kind = PendingChangeKind.CHORE_DONE,
                        name = "Vacuum",
                        time = "2026-12-05 10:00:00",
                    ),
                    PendingChange(
                        target = PendingTarget.ShoppingListItems(1),
                        kind = PendingChangeKind.SHOPPING_LIST_ITEMS,
                        name = "Supermarket",
                        count = 3,
                        sync = SyncState.FAILED,
                    ),
                ),
            ),
            isSending = false,
            pane = null,
            hasBackButton = true,
            onBackClick = {},
            onSendClick = {},
            onDiscardClick = {},
            onDismissClick = {},
            onDismissAllClick = {},
        )
    }
}

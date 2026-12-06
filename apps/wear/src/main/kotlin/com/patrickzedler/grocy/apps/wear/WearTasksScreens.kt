package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CheckboxButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SplitCheckboxButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.patrickzedler.grocy.core.model.text.dateTimeText
import com.patrickzedler.grocy.core.model.text.relativeDateTimeLabel
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_undo
import com.patrickzedler.grocy.core.resources.chores_status_due_soon
import com.patrickzedler.grocy.core.resources.chores_status_due_today
import com.patrickzedler.grocy.core.resources.chores_status_overdue
import com.patrickzedler.grocy.core.resources.ic_rounded_check
import com.patrickzedler.grocy.core.resources.ic_rounded_undo
import com.patrickzedler.grocy.core.resources.task_category
import com.patrickzedler.grocy.core.resources.task_complete
import com.patrickzedler.grocy.core.resources.task_done
import com.patrickzedler.grocy.core.resources.task_due
import com.patrickzedler.grocy.core.resources.tasks_title
import com.patrickzedler.grocy.core.resources.wear_due_later
import com.patrickzedler.grocy.core.resources.wear_login_failed
import com.patrickzedler.grocy.core.resources.wear_no_due_date
import com.patrickzedler.grocy.core.resources.wear_nothing_due
import com.patrickzedler.grocy.core.resources.wear_show_all
import com.patrickzedler.grocy.core.resources.wear_show_details
import com.patrickzedler.grocy.core.wear.WearTaskGroup
import com.patrickzedler.grocy.core.wear.WearTaskItem
import com.patrickzedler.grocy.core.wear.WearTaskViewModel
import com.patrickzedler.grocy.core.wear.WearTasksViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The tasks still to do, grouped like Grocy's tasks page in the status colors, those without a
 * date after them and what was checked off here last, crossed out; "Show all" below. The check
 * mark completes a task or undoes it, the rest of the row opens it.
 */
@Composable
internal fun WearTasksScreen(viewModel: WearTasksViewModel, onTaskClick: (Int) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val today = remember { todayEpochDay() }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding.withCenteredEnd(),
        ) {
            item(key = "title") {
                ListHeader(
                    modifier = Modifier
                        .transformedHeight(this, spec)
                        .semantics { heading() },
                ) {
                    Text(stringResource(Res.string.tasks_title))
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
                        Text(groupTitle(section.group))
                    }
                }
                // Keyed by the task, so checking it off moves its row to the end
                items(section.items, key = { it.id }) { task ->
                    TaskButton(
                        task = task,
                        group = section.group,
                        today = today,
                        onDoneChange = { viewModel.setDone(task.id, it) },
                        onClick = { onTaskClick(task.id) },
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
                        secondaryLabel = state.hiddenCount.takeIf { it > 0 }?.let {
                            { Text(it.toString()) }
                        },
                        label = { Text(stringResource(Res.string.wear_show_all)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun groupTitle(group: WearTaskGroup): String = stringResource(
    when (group) {
        WearTaskGroup.OVERDUE -> Res.string.chores_status_overdue
        WearTaskGroup.DUE_TODAY -> Res.string.chores_status_due_today
        WearTaskGroup.DUE_SOON -> Res.string.chores_status_due_soon
        WearTaskGroup.LATER -> Res.string.wear_due_later
        WearTaskGroup.NO_DATE -> Res.string.wear_no_due_date
        WearTaskGroup.DONE -> Res.string.task_done
    },
)

/**
 * A task: its name, due date and category in the status color of its group, with the sync icon
 * while the server does not have its check yet. The check mark is its own touch target.
 */
@Composable
private fun TaskButton(
    task: WearTaskItem,
    group: WearTaskGroup,
    today: Long,
    onDoneChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    val colors = LocalWearStatusColors.current
    val details = listOfNotNull(
        task.dueDate?.let { relativeDateTimeLabel(it, today, dateOnly = true) },
        task.category,
    ).joinToString(" · ")
    SplitCheckboxButton(
        checked = task.done,
        onCheckedChange = {
            haptic.performHapticFeedback(toggleFeedback(it))
            onDoneChange(it)
        },
        toggleContentDescription = stringResource(Res.string.task_complete),
        onContainerClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier,
        colors = when (group) {
            WearTaskGroup.OVERDUE -> colors.overdue.splitCheckboxColors()
            WearTaskGroup.DUE_TODAY -> colors.dueToday.splitCheckboxColors()
            WearTaskGroup.DUE_SOON -> colors.dueSoon.splitCheckboxColors()
            WearTaskGroup.LATER,
            WearTaskGroup.NO_DATE,
            WearTaskGroup.DONE,
            -> CheckboxButtonDefaults.splitCheckboxButtonColors()
        },
        transformation = transformation,
        containerClickLabel = stringResource(Res.string.wear_show_details),
        secondaryLabel = if (details.isNotEmpty() || task.sync != null) {
            {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    task.sync?.let { SyncIcon(it, Modifier.size(16.dp)) }
                    Text(details, maxLines = 2)
                }
            }
        } else {
            null
        },
        label = {
            Text(
                text = task.name,
                maxLines = 3,
                textDecoration = TextDecoration.LineThrough.takeIf { task.done },
            )
        },
    )
}

/**
 * A task: when it is due, its category and description; the edge button checks it off or, once
 * it is done, undoes it.
 */
@Composable
internal fun WearTaskScreen(viewModel: WearTaskViewModel) {
    val task by viewModel.task.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current

    val current = task
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(toggleFeedback(!current.done))
                    viewModel.setDone(!current.done)
                },
            ) {
                val (icon, text) = if (current.done) {
                    Res.drawable.ic_rounded_undo to Res.string.action_undo
                } else {
                    Res.drawable.ic_rounded_check to Res.string.task_done
                }
                Icon(painter = painterResource(icon), contentDescription = null)
                Text(stringResource(text))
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        current.sync?.let { SyncIcon(it) }
                        Text(
                            text = current.name,
                            maxLines = 3,
                            textAlign = TextAlign.Center,
                            textDecoration = TextDecoration.LineThrough.takeIf { current.done },
                        )
                    }
                }
            }
            if (current.dueDate != null || current.category != null) {
                item(key = "facts") {
                    Facts(
                        listOfNotNull(
                            current.dueDate?.let {
                                stringResource(Res.string.task_due) to
                                    dateTimeText(it, dateOnly = true)
                            },
                            current.category?.let {
                                stringResource(Res.string.task_category) to it
                            },
                        ),
                    )
                }
            }
            current.description?.let { description ->
                item(key = "description") {
                    Text(
                        text = description,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

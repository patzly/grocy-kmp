package com.patrickzedler.grocy.feature.settings.impl.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedGroup
import com.patrickzedler.grocy.core.design.component.SegmentedHint
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.withTabularNumbers
import com.patrickzedler.grocy.core.forms.clockTimeText
import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.core.model.notifications.NotificationKindSettings
import com.patrickzedler.grocy.core.model.notifications.NotificationTopic
import com.patrickzedler.grocy.core.model.notifications.ShoppingListNotificationSettings
import com.patrickzedler.grocy.core.model.notifications.ShoppingListNotificationType
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.ic_rounded_schedule
import com.patrickzedler.grocy.core.resources.notifications_daily
import com.patrickzedler.grocy.core.resources.notifications_only_mine
import com.patrickzedler.grocy.core.resources.notifications_shopping_hint
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_added
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_checked_off
import com.patrickzedler.grocy.core.resources.notifications_show_now
import com.patrickzedler.grocy.core.resources.notifications_show_now_hint
import com.patrickzedler.grocy.core.resources.notifications_time
import com.patrickzedler.grocy.core.resources.shopping_list_list
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The daily notification of one feature in groups: whether it comes, then while it does its time;
 * what it tells and whether only what is assigned to the user ([canOnlyMine]); showing it now. Every
 * change counts at once, the dialog only closes.
 */
@Composable
internal fun NotificationKindDialog(
    kind: NotificationKind,
    settings: NotificationKindSettings,
    topics: List<NotificationTopic>,
    canOnlyMine: Boolean,
    isShowingNow: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onTimeClick: () -> Unit,
    onTopicChange: (NotificationTopic, Boolean) -> Unit,
    onOnlyMineChange: (Boolean) -> Unit,
    onShowNow: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        NotificationKindContent(
            kind = kind,
            settings = settings,
            topics = topics,
            canOnlyMine = canOnlyMine,
            isShowingNow = isShowingNow,
            onEnabledChange = onEnabledChange,
            onTimeClick = onTimeClick,
            onTopicChange = onTopicChange,
            onOnlyMineChange = onOnlyMineChange,
            onShowNow = onShowNow,
            onCloseClick = onDismissRequest,
        )
    }
}

@Composable
private fun NotificationKindContent(
    kind: NotificationKind,
    settings: NotificationKindSettings,
    topics: List<NotificationTopic>,
    canOnlyMine: Boolean,
    isShowingNow: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onTimeClick: () -> Unit,
    onTopicChange: (NotificationTopic, Boolean) -> Unit,
    onOnlyMineChange: (Boolean) -> Unit,
    onShowNow: () -> Unit,
    onCloseClick: () -> Unit,
) {
    ScrollableAlertDialogContent(
        title = { Text(stringResource(kind.title)) },
        confirmButton = { CloseButton(onCloseClick) },
    ) {
        val groups = kindGroupSizes(settings.enabled, topics.size, canOnlyMine)
        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.GroupSpacing)) {
            // Whether and when it comes
            SegmentedGroup {
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.notifications_daily),
                    checked = settings.enabled,
                    onCheckedChange = onEnabledChange,
                    index = 0,
                    count = groups[0],
                )
                if (settings.enabled) TimeItem(settings.minuteOfDay, 1, groups[0], onTimeClick)
            }
            if (settings.enabled) {
                // What it tells
                if (groups[1] > 0) {
                    SegmentedGroup {
                        topics.forEachIndexed { index, topic ->
                            SegmentedSwitchItem(
                                headline = stringResource(topic.label),
                                checked = topic in settings.topics,
                                onCheckedChange = { onTopicChange(topic, it) },
                                index = index,
                                count = groups[1],
                            )
                        }
                        if (canOnlyMine) {
                            SegmentedSwitchItem(
                                headline = stringResource(Res.string.notifications_only_mine),
                                checked = settings.onlyMine,
                                onCheckedChange = onOnlyMineChange,
                                index = topics.size,
                                count = groups[1],
                            )
                        }
                    }
                }
                NoticeItem(
                    title = Res.string.notifications_show_now,
                    text = Res.string.notifications_show_now_hint,
                    index = 0,
                    count = 1,
                    icon = false,
                    isLoading = isShowingNow,
                    onClick = onShowNow,
                )
            }
        }
    }
}

/** What others do on the shopping lists; there is nothing that gets due, so no time either. */
@Composable
internal fun ShoppingListNotificationDialog(
    settings: ShoppingListNotificationSettings,
    onChange: (ShoppingListNotificationType, Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ShoppingListNotificationContent(settings, onChange, onCloseClick = onDismissRequest)
    }
}

@Composable
private fun ShoppingListNotificationContent(
    settings: ShoppingListNotificationSettings,
    onChange: (ShoppingListNotificationType, Boolean) -> Unit,
    onCloseClick: () -> Unit,
) {
    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.shopping_list_list)) },
        confirmButton = { CloseButton(onCloseClick) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.GroupSpacing)) {
            SegmentedHint(stringResource(Res.string.notifications_shopping_hint))
            SegmentedGroup {
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.notifications_shopping_when_added),
                    checked = ShoppingListNotificationType.ADDED in settings,
                    onCheckedChange = { onChange(ShoppingListNotificationType.ADDED, it) },
                    index = 0,
                    count = 2,
                )
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.notifications_shopping_when_checked_off),
                    checked = ShoppingListNotificationType.CHECKED_OFF in settings,
                    onCheckedChange = { onChange(ShoppingListNotificationType.CHECKED_OFF, it) },
                    index = 1,
                    count = 2,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloseButton(onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    TextButton(
        onClick = {
            haptic.confirm()
            onClick()
        },
        modifier = Modifier.clickCursor(),
        shapes = ButtonDefaults.shapes(),
    ) {
        Text(stringResource(Res.string.action_close))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TimeItem(minuteOfDay: Int, index: Int, count: Int, onClick: () -> Unit) {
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
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(painterResource(Res.drawable.ic_rounded_schedule), contentDescription = null)
            }
        },
        supportingContent = {
            Text(
                text = minuteOfDayText(minuteOfDay),
                style = MaterialTheme.typography.bodyMedium.withTabularNumbers(),
            )
        },
        content = { Text(stringResource(Res.string.notifications_time)) },
    )
}

/** The time of day [minuteOfDay] in the system's clock format. */
internal fun minuteOfDayText(minuteOfDay: Int): String =
    clockTimeText(minuteOfDay / MINUTES_PER_HOUR, minuteOfDay % MINUTES_PER_HOUR)

/**
 * The items of the dialog's groups: the switch alone while off; then with its time, the
 * [topics] with "only mine" ([canOnlyMine]), and showing now on its own.
 */
internal fun kindGroupSizes(enabled: Boolean, topics: Int, canOnlyMine: Boolean): List<Int> =
    if (enabled) listOf(2, topics + if (canOnlyMine) 1 else 0, 1) else listOf(1)
private const val MINUTES_PER_HOUR = 60

@Preview
@Composable
private fun NotificationKindPreview() {
    GrocyTheme {
        NotificationKindContent(
            kind = NotificationKind.CHORES,
            settings = NotificationKindSettings(
                enabled = true,
                minuteOfDay = 8 * MINUTES_PER_HOUR,
                topics = setOf(NotificationTopic.CHORES_OVERDUE),
            ),
            topics = NotificationKind.CHORES.topics,
            canOnlyMine = true,
            isShowingNow = false,
            onEnabledChange = {},
            onTimeClick = {},
            onTopicChange = { _, _ -> },
            onOnlyMineChange = {},
            onShowNow = {},
            onCloseClick = {},
        )
    }
}

@Preview
@Composable
private fun ShoppingListNotificationPreview() {
    GrocyTheme {
        ShoppingListNotificationContent(
            settings = ShoppingListNotificationSettings(
                enabled = setOf(ShoppingListNotificationType.ADDED),
            ),
            onChange = { _, _ -> },
            onCloseClick = {},
        )
    }
}

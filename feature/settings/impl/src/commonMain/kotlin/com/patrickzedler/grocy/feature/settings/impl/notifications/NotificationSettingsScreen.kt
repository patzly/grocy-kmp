package com.patrickzedler.grocy.feature.settings.impl.notifications

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.notifications.ShowNowResult
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.forms.PickTimeDialog
import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.core.model.notifications.NotificationSettings
import com.patrickzedler.grocy.core.model.notifications.NotificationTopic
import com.patrickzedler.grocy.core.model.notifications.ShoppingListNotificationSettings
import com.patrickzedler.grocy.core.model.notifications.ShoppingListNotificationType
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.chores_status_due_soon
import com.patrickzedler.grocy.core.resources.chores_status_due_today
import com.patrickzedler.grocy.core.resources.chores_status_overdue
import com.patrickzedler.grocy.core.resources.ic_rounded_warning
import com.patrickzedler.grocy.core.resources.masterdata_batteries
import com.patrickzedler.grocy.core.resources.masterdata_chores
import com.patrickzedler.grocy.core.resources.meal_plan_title
import com.patrickzedler.grocy.core.resources.notifications_battery
import com.patrickzedler.grocy.core.resources.notifications_battery_hint
import com.patrickzedler.grocy.core.resources.notifications_blocked
import com.patrickzedler.grocy.core.resources.notifications_blocked_browser
import com.patrickzedler.grocy.core.resources.notifications_blocked_request
import com.patrickzedler.grocy.core.resources.notifications_blocked_settings
import com.patrickzedler.grocy.core.resources.notifications_browser
import com.patrickzedler.grocy.core.resources.notifications_browser_hint
import com.patrickzedler.grocy.core.resources.notifications_category_icons
import com.patrickzedler.grocy.core.resources.notifications_category_icons_hint
import com.patrickzedler.grocy.core.resources.notifications_daily_at
import com.patrickzedler.grocy.core.resources.notifications_exact
import com.patrickzedler.grocy.core.resources.notifications_exact_hint
import com.patrickzedler.grocy.core.resources.notifications_features
import com.patrickzedler.grocy.core.resources.notifications_off
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_added
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_both
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_checked_off
import com.patrickzedler.grocy.core.resources.notifications_show_failed
import com.patrickzedler.grocy.core.resources.product_group_stock
import com.patrickzedler.grocy.core.resources.settings_general
import com.patrickzedler.grocy.core.resources.settings_notifications
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.stock_entry_due_soon
import com.patrickzedler.grocy.core.resources.stock_entry_expired
import com.patrickzedler.grocy.core.resources.stock_entry_overdue
import com.patrickzedler.grocy.core.resources.stock_overview_below_min_stock
import com.patrickzedler.grocy.core.resources.tasks_title
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The daily notifications: what keeps them from coming on time, if anything, then a group per
 * feature of the server. The permission is asked for when the user turns one on.
 */
@Composable
internal fun NotificationSettingsScreen(
    viewModel: NotificationSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val config by viewModel.serverConfig.collectAsStateWithLifecycle()
    val shoppingList by viewModel.shoppingListSettings.collectAsStateWithLifecycle()
    val access = rememberNotificationAccess()
    val snackbarHostState = remember { SnackbarHostState() }

    // Saved: the activity may be recreated while the system's question is open
    var pendingKind by rememberSaveable { mutableStateOf<NotificationKind?>(null) }
    var pendingShowNow by rememberSaveable { mutableStateOf<NotificationKind?>(null) }
    var pendingShoppingList by rememberSaveable {
        mutableStateOf<ShoppingListNotificationType?>(null)
    }
    var timePickerKind by rememberSaveable { mutableStateOf<NotificationKind?>(null) }
    var openKind by rememberSaveable { mutableStateOf<NotificationKind?>(null) }
    var isShoppingListOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(access.permission, pendingKind, pendingShowNow, pendingShoppingList) {
        if (access.permission != NotificationPermission.Granted) return@LaunchedEffect
        pendingShoppingList?.let { viewModel.setShoppingList(it, true) }
        pendingShoppingList = null
        pendingKind?.let { viewModel.setEnabled(it, true) }
        pendingShowNow?.let(viewModel::showNow)
        pendingKind = null
        pendingShowNow = null
    }
    LaunchedEffect(viewModel) {
        viewModel.showNowProblems.collectLatest { problem ->
            if (problem == ShowNowResult.FAILED) {
                snackbarHostState.showNewestSnackbar(
                    getString(Res.string.notifications_show_failed),
                )
            }
        }
    }

    // Asks when it can; where only the settings can change it, the warning above says so
    fun requestAccess() {
        when {
            access.permission == NotificationPermission.Requestable -> access.request()
            access.canOpenSettings -> access.openSettings()
        }
    }

    SettingsScaffold(
        title = stringResource(Res.string.settings_notifications),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
        snackbarHostState = snackbarHostState,
    ) {
        // Empty for the moment until the stored settings are read
        val current = settings
        val currentConfig = config
        if (current != null && currentConfig != null) {
            val shoppingListNotifications = shoppingList ?: ShoppingListNotificationSettings()
            notificationNotices(
                access = access,
                settings = current,
                isShoppingListOn = shoppingListNotifications.appliesTo(currentConfig),
                onRequest = ::requestAccess,
            )
            // What applies to every kind first, below what keeps them from showing at all
            if (access.hasCategoryIcons) {
                segmentedGroup(key = "icons", title = Res.string.settings_general) {
                    SegmentedSwitchItem(
                        headline = stringResource(Res.string.notifications_category_icons),
                        supporting = stringResource(Res.string.notifications_category_icons_hint),
                        checked = current.categoryIcons,
                        onCheckedChange = viewModel::setCategoryIcons,
                        index = 0,
                        count = 1,
                    )
                }
            }
            featureItems(
                kinds = shownNotificationKinds(currentConfig),
                settings = current,
                shoppingList = shoppingListNotifications.takeIf { currentConfig.shoppingList },
                onKindClick = { openKind = it },
                onShoppingListClick = { isShoppingListOpen = true },
            )
        }
    }

    val dialogKind = openKind
    val dialogSettings = settings
    val dialogConfig = config
    if (dialogKind != null && dialogSettings != null && dialogConfig != null) {
        NotificationKindDialog(
            kind = dialogKind,
            settings = dialogSettings[dialogKind],
            topics = shownNotificationTopics(dialogKind, dialogConfig),
            canOnlyMine = canNotifyOnlyMine(dialogKind, dialogConfig),
            isShowingNow = viewModel.showingNow == dialogKind,
            onEnabledChange = { enabled ->
                when {
                    !enabled -> viewModel.setEnabled(dialogKind, false)
                    access.permission == NotificationPermission.Granted ->
                        viewModel.setEnabled(dialogKind, true)
                    else -> {
                        pendingKind = dialogKind
                        requestAccess()
                    }
                }
            },
            onTimeClick = { timePickerKind = dialogKind },
            onTopicChange = viewModel::setTopic,
            onOnlyMineChange = { viewModel.setOnlyMine(dialogKind, it) },
            onShowNow = {
                if (access.permission == NotificationPermission.Granted) {
                    viewModel.showNow(dialogKind)
                } else {
                    pendingShowNow = dialogKind
                    requestAccess()
                }
            },
            onDismissRequest = { openKind = null },
        )
    }
    if (isShoppingListOpen) {
        ShoppingListNotificationDialog(
            settings = shoppingList ?: ShoppingListNotificationSettings(),
            onChange = { type, enabled ->
                if (!enabled || access.permission == NotificationPermission.Granted) {
                    viewModel.setShoppingList(type, enabled)
                } else {
                    pendingShoppingList = type
                    requestAccess()
                }
            },
            onDismissRequest = { isShoppingListOpen = false },
        )
    }

    val pickerKind = timePickerKind
    val minuteOfDay = pickerKind?.let { settings?.get(it)?.minuteOfDay }
    if (pickerKind != null && minuteOfDay != null) {
        PickTimeDialog(
            initial = minuteOfDay / MINUTES_PER_HOUR to minuteOfDay % MINUTES_PER_HOUR,
            onPick = { hour, minute ->
                timePickerKind = null
                viewModel.setTime(pickerKind, hour, minute)
            },
            onDismissRequest = { timePickerKind = null },
        )
    }
}

/** What keeps notifications from coming or from coming on time, only once it matters. */
private fun LazyListScope.notificationNotices(
    access: NotificationAccess,
    settings: NotificationSettings,
    isShoppingListOn: Boolean,
    onRequest: () -> Unit,
) {
    val anyDailyEnabled = settings.enabledKinds.isNotEmpty()
    val anyEnabled = anyDailyEnabled || isShoppingListOn
    val isGranted = access.permission == NotificationPermission.Granted
    if (access.permission == NotificationPermission.Denied || (anyEnabled && !isGranted)) {
        segmentedGroup(key = "blocked") {
            val text = when {
                access.permission == NotificationPermission.Requestable ->
                    Res.string.notifications_blocked_request
                access.canOpenSettings -> Res.string.notifications_blocked_settings
                else -> Res.string.notifications_blocked_browser
            }
            NoticeItem(
                title = Res.string.notifications_blocked,
                text = text,
                index = 0,
                count = 1,
                isError = true,
                onClick = onRequest.takeIf {
                    access.canOpenSettings ||
                        access.permission == NotificationPermission.Requestable
                },
            )
        }
    }
    if (access.onlyWhileOpen) {
        segmentedGroup(key = "browser") {
            NoticeItem(
                title = Res.string.notifications_browser,
                text = Res.string.notifications_browser_hint,
                index = 0,
                count = 1,
            )
        }
    }
    // Only the daily ones have a time to keep
    val showExact = anyDailyEnabled && access.exactAlarmsBlocked
    val showBattery = anyEnabled && access.batteryOptimized
    if (showExact || showBattery) {
        segmentedGroup(key = "on_time") {
            val count = listOf(showExact, showBattery).count { it }
            if (showExact) {
                NoticeItem(
                    title = Res.string.notifications_exact,
                    text = Res.string.notifications_exact_hint,
                    index = 0,
                    count = count,
                    onClick = access::openExactAlarmSettings,
                )
            }
            if (showBattery) {
                NoticeItem(
                    title = Res.string.notifications_battery,
                    text = Res.string.notifications_battery_hint,
                    index = count - 1,
                    count = count,
                    isError = true,
                    onClick = access::openBatterySettings,
                )
            }
        }
    }
}

/**
 * An item per feature, the shopping lists right below the stock like on the start screen; each
 * opens its dialog and tells whether and when its notification comes.
 */
private fun LazyListScope.featureItems(
    kinds: List<NotificationKind>,
    settings: NotificationSettings,
    shoppingList: ShoppingListNotificationSettings?,
    onKindClick: (NotificationKind) -> Unit,
    onShoppingListClick: () -> Unit,
) {
    val entries = featureEntries(kinds, hasShoppingList = shoppingList != null)
    segmentedGroup(key = "features", title = Res.string.notifications_features) {
        entries.forEachIndexed { index, entry ->
            if (entry == null) {
                FeatureItem(
                    title = Res.string.shopping_list_list,
                    summary = stringResource(
                        shoppingListSummary(shoppingList ?: ShoppingListNotificationSettings()),
                    ),
                    index = index,
                    count = entries.size,
                    onClick = onShoppingListClick,
                )
            } else {
                val current = settings[entry]
                FeatureItem(
                    title = entry.title,
                    summary = if (current.enabled) {
                        stringResource(
                            Res.string.notifications_daily_at,
                            minuteOfDayText(current.minuteOfDay),
                        )
                    } else {
                        stringResource(Res.string.notifications_off)
                    },
                    index = index,
                    count = entries.size,
                    onClick = { onKindClick(entry) },
                )
            }
        }
    }
}

/** The [kinds] in their order with null for the shopping lists, right below the stock. */
internal fun featureEntries(
    kinds: List<NotificationKind>,
    hasShoppingList: Boolean,
): List<NotificationKind?> = kinds.flatMap { kind ->
    if (kind == NotificationKind.STOCK && hasShoppingList) listOf(kind, null) else listOf(kind)
}

/** What the shopping lists' item tells about their notifications. */
internal fun shoppingListSummary(settings: ShoppingListNotificationSettings): StringResource {
    val added = ShoppingListNotificationType.ADDED in settings
    val checkedOff = ShoppingListNotificationType.CHECKED_OFF in settings
    return when {
        added && checkedOff -> Res.string.notifications_shopping_when_both
        added -> Res.string.notifications_shopping_when_added
        checkedOff -> Res.string.notifications_shopping_when_checked_off
        else -> Res.string.notifications_off
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeatureItem(
    title: StringResource,
    summary: String,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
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
        supportingContent = { Text(summary) },
        content = { Text(stringResource(title)) },
    )
}

/** A note or, with [onClick], something to do about it; [isError] in the error colors. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NoticeItem(
    title: StringResource,
    text: StringResource,
    index: Int,
    count: Int,
    isError: Boolean = false,
    icon: Boolean = isError,
    isLoading: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val leading: (@Composable () -> Unit)? = if (icon) {
        {
            LeadingTrailingContentWrapper {
                Icon(painterResource(Res.drawable.ic_rounded_warning), contentDescription = null)
            }
        }
    } else {
        null
    }
    val supporting = @Composable {
        // Comes up after the user's answer to the system's question
        Text(
            text = stringResource(text),
            modifier = Modifier.semantics {
                if (isError) liveRegion = LiveRegionMode.Polite
            },
        )
    }
    // The message in the error color on the item's surface, an error container stands out too
    // little from the background around it
    val colors = if (isError) {
        val error = MaterialTheme.colorScheme.error
        ListItemDefaults.segmentedColors(
            leadingContentColor = error,
            supportingContentColor = error,
        )
    } else {
        SegmentedListDefaults.colors()
    }
    if (onClick != null) {
        SegmentedListItem(
            onClick = {
                haptic.confirm()
                onClick()
            },
            shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
            colors = colors,
            modifier = Modifier.fillMaxWidth().clickCursor(),
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = leading,
            trailingContent = if (isLoading) {
                { LoadingIndicator(modifier = Modifier.size(40.dp)) }
            } else {
                null
            },
            supportingContent = supporting,
            content = { Text(stringResource(title)) },
        )
    } else {
        ListItem(
            modifier = Modifier.fillMaxWidth(),
            leadingContent = leading,
            supportingContent = supporting,
            shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
            colors = colors,
            content = { Text(stringResource(title)) },
        )
    }
}

internal val NotificationKind.title: StringResource
    get() = when (this) {
        NotificationKind.STOCK -> Res.string.product_group_stock
        NotificationKind.CHORES -> Res.string.masterdata_chores
        NotificationKind.TASKS -> Res.string.tasks_title
        NotificationKind.BATTERIES -> Res.string.masterdata_batteries
        NotificationKind.MEAL_PLAN -> Res.string.meal_plan_title
    }

internal val NotificationTopic.label: StringResource
    get() = when (this) {
        NotificationTopic.STOCK_DUE_SOON -> Res.string.stock_entry_due_soon
        NotificationTopic.STOCK_OVERDUE -> Res.string.stock_entry_overdue
        NotificationTopic.STOCK_EXPIRED -> Res.string.stock_entry_expired
        NotificationTopic.STOCK_BELOW_MIN -> Res.string.stock_overview_below_min_stock
        NotificationTopic.CHORES_OVERDUE,
        NotificationTopic.TASKS_OVERDUE,
        NotificationTopic.BATTERIES_OVERDUE,
        -> Res.string.chores_status_overdue
        NotificationTopic.CHORES_DUE_TODAY,
        NotificationTopic.TASKS_DUE_TODAY,
        NotificationTopic.BATTERIES_DUE_TODAY,
        -> Res.string.chores_status_due_today
        NotificationTopic.CHORES_DUE_SOON,
        NotificationTopic.TASKS_DUE_SOON,
        NotificationTopic.BATTERIES_DUE_SOON,
        -> Res.string.chores_status_due_soon
        NotificationTopic.MEAL_PLAN_TODAY -> Res.string.meal_plan_title
    }

private const val MINUTES_PER_HOUR = 60

package com.patrickzedler.grocy.feature.start.impl

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.AppBarLogo
import com.patrickzedler.grocy.core.design.component.AppBarMenuItem
import com.patrickzedler.grocy.core.design.component.DemoServerWarning
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.PendingChangesItem
import com.patrickzedler.grocy.core.design.component.ScreenFab
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedListScreen
import com.patrickzedler.grocy.core.design.component.SupportingBulletList
import com.patrickzedler.grocy.core.design.component.WarningItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.design.component.StayAtTopEffect
import com.patrickzedler.grocy.core.model.GrocyVersions
import com.patrickzedler.grocy.core.model.batteries.BatteriesSummary
import com.patrickzedler.grocy.core.model.chores.ChoresSummary
import com.patrickzedler.grocy.core.model.nextSession
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListSummary
import com.patrickzedler.grocy.core.model.start.StartLayout
import com.patrickzedler.grocy.core.model.start.StartSection
import com.patrickzedler.grocy.core.model.stock.StockSummary
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import com.patrickzedler.grocy.core.model.tasks.TasksSummary
import com.patrickzedler.grocy.core.model.text.formatCurrency
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.app_name
import com.patrickzedler.grocy.core.resources.calendar_events_today
import com.patrickzedler.grocy.core.resources.calendar_nothing_today
import com.patrickzedler.grocy.core.resources.certificates_client_missing
import com.patrickzedler.grocy.core.resources.certificates_client_missing_description
import com.patrickzedler.grocy.core.resources.equipment_count
import com.patrickzedler.grocy.core.resources.grocy_unsupported
import com.patrickzedler.grocy.core.resources.ic_rounded_barcode_scanner
import com.patrickzedler.grocy.core.resources.ic_rounded_dataset
import com.patrickzedler.grocy.core.resources.login_error_unsupported_version
import com.patrickzedler.grocy.core.resources.masterdata_batteries_count
import com.patrickzedler.grocy.core.resources.masterdata_chores_count
import com.patrickzedler.grocy.core.resources.objects_empty
import com.patrickzedler.grocy.core.resources.recipes_empty
import com.patrickzedler.grocy.core.resources.shopping_list_list_with_count
import com.patrickzedler.grocy.core.resources.start_batteries_due_soon
import com.patrickzedler.grocy.core.resources.start_batteries_due_today
import com.patrickzedler.grocy.core.resources.start_batteries_overdue
import com.patrickzedler.grocy.core.resources.start_chores_assigned_to_me
import com.patrickzedler.grocy.core.resources.start_chores_due_soon
import com.patrickzedler.grocy.core.resources.start_chores_due_today
import com.patrickzedler.grocy.core.resources.start_chores_overdue
import com.patrickzedler.grocy.core.resources.start_list_join
import com.patrickzedler.grocy.core.resources.start_meal_plan_nothing
import com.patrickzedler.grocy.core.resources.start_meal_plan_today
import com.patrickzedler.grocy.core.resources.start_recipes_count
import com.patrickzedler.grocy.core.resources.start_recipes_enough
import com.patrickzedler.grocy.core.resources.start_recipes_not_enough
import com.patrickzedler.grocy.core.resources.start_recipes_on_list
import com.patrickzedler.grocy.core.resources.start_scan_consume
import com.patrickzedler.grocy.core.resources.start_shopping_list_nothing
import com.patrickzedler.grocy.core.resources.start_shopping_list_undone
import com.patrickzedler.grocy.core.resources.start_stock_all_on_lists
import com.patrickzedler.grocy.core.resources.start_stock_below_min
import com.patrickzedler.grocy.core.resources.start_stock_due_soon
import com.patrickzedler.grocy.core.resources.start_stock_expired
import com.patrickzedler.grocy.core.resources.start_stock_in_stock
import com.patrickzedler.grocy.core.resources.start_stock_in_stock_value
import com.patrickzedler.grocy.core.resources.start_stock_one_on_list
import com.patrickzedler.grocy.core.resources.start_stock_overdue
import com.patrickzedler.grocy.core.resources.start_stock_some_on_lists
import com.patrickzedler.grocy.core.resources.start_stock_within_days
import com.patrickzedler.grocy.core.resources.start_summary_intro_list
import com.patrickzedler.grocy.core.resources.start_tasks_due_soon
import com.patrickzedler.grocy.core.resources.start_tasks_due_today
import com.patrickzedler.grocy.core.resources.start_tasks_overdue
import com.patrickzedler.grocy.core.resources.stock_overview_empty
import com.patrickzedler.grocy.core.resources.tasks_count
import com.patrickzedler.grocy.core.ui.AppMenuDialogs
import com.patrickzedler.grocy.core.ui.RefreshErrorEffect
import com.patrickzedler.grocy.core.ui.icon
import com.patrickzedler.grocy.core.ui.rememberAppMenu
import com.patrickzedler.grocy.core.ui.sessions.SessionsDialog
import com.patrickzedler.grocy.core.ui.sessions.SessionsViewModel
import com.patrickzedler.grocy.core.ui.sessions.message
import com.patrickzedler.grocy.core.ui.title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The sections [config] allows, all of them until the configuration is read. */
internal fun availableSections(config: ServerConfig?): List<StartSection> =
    StartSection.entries.filter { config == null || it.isAvailable(config) }

/**
 * The first screen after login; grows with the app's sections (stock overview, shopping list,
 * recipes, chores and master data so far), the settings are the first item of its app menu. On
 * Grocy's public demo ([isDemoServer]) its warning comes first and opens the server settings, as
 * does the one of a client certificate missing on this device ([isClientCertificateMissing]) and
 * the one of a server older than the app supports ([outdatedGrocyVersion]).
 * Beside the sections' pages ([isBesideDetail]) it is the start [ScreenPane.List] of the layout and
 * its sections a single choice marking the [shownSection]; the settings, the shopping list and the
 * recipes (list-detail scenes of their own) open as screens of their own.
 */
@Composable
internal fun StartScreen(
    viewModel: StartViewModel,
    sessionsViewModel: SessionsViewModel,
    onSessionSwitched: () -> Unit,
    isDemoServer: Boolean,
    isClientCertificateMissing: Boolean,
    outdatedGrocyVersion: String?,
    isBesideDetail: Boolean,
    showsScanButton: Boolean,
    shownSection: StartSection?,
    onSectionClick: (StartSection) -> Unit,
    onSettingsClick: () -> Unit,
    onWarningClick: () -> Unit,
    onStockActionClick: (StockAction) -> Unit,
    onScanClick: () -> Unit,
    onShoppingListAddClick: (listId: Int?) -> Unit,
    onShoppingModeClick: () -> Unit,
    onChoreTrackingClick: () -> Unit,
    onTaskCreateClick: () -> Unit,
    onBatteryTrackingClick: () -> Unit,
    onUserentityClick: (name: String) -> Unit,
    onAboutClick: () -> Unit,
    onPendingClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refresh by viewModel.refresh.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val config by viewModel.serverConfig.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val appMenu = rememberAppMenu(onSettingsClick = onSettingsClick, onAboutClick = onAboutClick)
    AppMenuDialogs(appMenu)
    val sessions by sessionsViewModel.sessions.collectAsStateWithLifecycle()
    var isSessionsDialogOpen by rememberSaveable { mutableStateOf(false) }

    // A swipe has no dialog to tell why it did not work
    LaunchedEffect(sessionsViewModel.error, isSessionsDialogOpen) {
        val error = sessionsViewModel.error ?: return@LaunchedEffect
        if (isSessionsDialogOpen) return@LaunchedEffect
        snackbarHostState.showNewestSnackbar(getString(error.message))
        sessionsViewModel.onErrorShown()
    }

    if (isSessionsDialogOpen) {
        SessionsDialog(
            sessions = sessions,
            current = sessions.firstOrNull(),
            switching = sessionsViewModel.switching,
            error = sessionsViewModel.error,
            onSessionClick = { session ->
                sessionsViewModel.switchTo(session) {
                    isSessionsDialogOpen = false
                    onSessionSwitched()
                }
            },
            onRemoveSession = sessionsViewModel::remove,
            onDismissRequest = {
                isSessionsDialogOpen = false
                sessionsViewModel.onErrorShown()
            },
            onLogoutClick = {
                isSessionsDialogOpen = false
                sessionsViewModel.logout()
            },
        )
    }

    RefreshErrorEffect(
        error = refresh.error,
        hasData = true,
        snackbarHostState = snackbarHostState,
        onErrorShown = viewModel::onErrorShown,
    )

    DiscardedExecutionsEffect(
        discarded = pending.discarded,
        snackbarHostState = snackbarHostState,
        onShowClick = onPendingClick,
    )

    StartContent(
        // Nothing for the moment until the arrangement is read, instead of the default jumping
        groups = layout?.groups(config).orEmpty(),
        stockActions = StockAction.entries.filter { config?.let(it.isAvailable) != false },
        isDemoServer = isDemoServer,
        isClientCertificateMissing = isClientCertificateMissing,
        outdatedGrocyVersion = outdatedGrocyVersion,
        pending = pending,
        onPendingClick = onPendingClick,
        state = state,
        isRefreshing = refresh.isRefreshing,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::refresh,
        isBesideDetail = isBesideDetail,
        showsScanButton = showsScanButton,
        shownSection = shownSection,
        onSectionClick = onSectionClick,
        onWarningClick = onWarningClick,
        onDemoLogoutClick = sessionsViewModel::logout,
        onStockActionClick = onStockActionClick,
        onScanClick = onScanClick,
        onShoppingListAddClick = { onShoppingListAddClick(viewModel.quickAddListId()) },
        onShoppingModeClick = onShoppingModeClick,
        onChoreTrackingClick = onChoreTrackingClick,
        onTaskCreateClick = onTaskCreateClick,
        onBatteryTrackingClick = onBatteryTrackingClick,
        onUserentityClick = onUserentityClick,
        menuItems = appMenu.items,
        modifier = modifier,
        logo = {
            // The session being opened already, so a further swipe goes on from it
            val shown = sessionsViewModel.switching ?: sessions.firstOrNull()
            SessionLogoButton(
                session = shown,
                next = nextSession(sessions, from = shown),
                isDialogOpen = isSessionsDialogOpen,
                onClick = { isSessionsDialogOpen = true },
                onSwipeTo = { session ->
                    sessionsViewModel.switchTo(session, onSwitched = onSessionSwitched)
                },
            )
        },
    )
}

@Composable
private fun StartContent(
    groups: List<List<StartSection>>,
    stockActions: List<StockAction>,
    isDemoServer: Boolean,
    isClientCertificateMissing: Boolean,
    outdatedGrocyVersion: String?,
    pending: PendingOverview,
    onPendingClick: () -> Unit,
    state: StartUiState?,
    isRefreshing: Boolean,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    isBesideDetail: Boolean,
    showsScanButton: Boolean,
    shownSection: StartSection?,
    onSectionClick: (StartSection) -> Unit,
    onWarningClick: () -> Unit,
    onDemoLogoutClick: () -> Unit,
    onStockActionClick: (StockAction) -> Unit,
    onScanClick: () -> Unit,
    onShoppingListAddClick: () -> Unit,
    onShoppingModeClick: () -> Unit,
    onChoreTrackingClick: () -> Unit,
    onTaskCreateClick: () -> Unit,
    onBatteryTrackingClick: () -> Unit,
    onUserentityClick: (name: String) -> Unit,
    menuItems: List<AppBarMenuItem>,
    modifier: Modifier = Modifier,
    logo: @Composable () -> Unit = { AppBarLogo() },
) {
    val listState = rememberLazyListState()
    // What is above the sections, some of it read from the database after the first frame
    StayAtTopEffect(
        listState = listState,
        leadingItems = listOf(
            isDemoServer,
            isClientCertificateMissing,
            outdatedGrocyVersion != null,
            !pending.isEmpty,
        ),
    )
    SegmentedListScreen(
        title = stringResource(Res.string.app_name),
        modifier = modifier,
        listState = listState,
        // No back button on the first screen, its place shows the logo
        navigationIcon = logo,
        menuItems = menuItems,
        pane = ScreenPane.List.takeIf { isBesideDetail },
        snackbarHostState = snackbarHostState,
        floatingToolbar = if (showsScanButton) {
            { scrollBehavior, fabModifier ->
                ScreenFab(
                    scrollBehavior = scrollBehavior,
                    painter = painterResource(Res.drawable.ic_rounded_barcode_scanner),
                    text = stringResource(Res.string.start_scan_consume),
                    onClick = onScanClick,
                    modifier = fabModifier,
                )
            }
        } else {
            null
        },
        // Wide enough to cover the items' buttons
        floatingToolbarHides = true,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
    ) {
        // Above everything, its dialog warns in detail and logs out of the demo
        if (isDemoServer) {
            segmentedGroup(key = "demo") {
                DemoServerWarning(onLogoutClick = onDemoLogoutClick)
            }
        }
        // The server refuses the requests without it, so this comes first too
        if (isClientCertificateMissing) {
            segmentedGroup(key = "client_certificate") {
                WarningItem(
                    title = stringResource(Res.string.certificates_client_missing),
                    text = stringResource(Res.string.certificates_client_missing_description),
                    onClick = onWarningClick,
                )
            }
        }
        // Logged in before the app needed a newer Grocy: still usable, but not supported
        if (outdatedGrocyVersion != null) {
            segmentedGroup(key = "grocy_version") {
                WarningItem(
                    title = stringResource(Res.string.grocy_unsupported),
                    text = stringResource(
                        Res.string.login_error_unsupported_version,
                        outdatedGrocyVersion,
                        GrocyVersions.MINIMUM,
                    ),
                    onClick = onWarningClick,
                )
            }
        }
        // Only while something waits to be sent or was not sent, like a mail app's outbox
        if (!pending.isEmpty) {
            segmentedGroup(key = "pending") {
                PendingChangesItem(
                    overview = pending,
                    index = 0,
                    count = 1,
                    onClick = onPendingClick,
                )
            }
        }
        // Like Grocy's sidebar: the user's own entities right above the master data
        val userentities = state?.sidebarUserentities.orEmpty()
        val userentitiesPlace = groups.indexOfFirst { StartSection.MASTER_DATA in it }
            .takeIf { it >= 0 } ?: groups.size
        fun LazyListScope.userentityGroup() {
            if (userentities.isEmpty()) return
            segmentedGroup(key = "userentities") {
                userentities.forEachIndexed { index, userentity ->
                    PageItem(
                        icon = Res.drawable.ic_rounded_dataset,
                        title = userentity.caption,
                        summary = userentity.description?.ifBlank { null }
                            ?.let { SectionSummary(intro = it, bullets = emptyList()) },
                        index = index,
                        count = userentities.size,
                        onClick = { onUserentityClick(userentity.name) },
                        selected = false.takeIf { isBesideDetail },
                    )
                }
            }
        }
        groups.forEachIndexed { groupIndex, groupSections ->
            if (groupIndex == userentitiesPlace) userentityGroup()
            // By its first section, so the list keeps its place when the arrangement changes
            segmentedGroup(key = groupSections.first().name) {
                groupSections.forEachIndexed { index, section ->
                    SectionItem(
                        section = section,
                        summary = sectionSummary(section, state),
                        index = index,
                        count = groupSections.size,
                        onClick = { onSectionClick(section) },
                        selected = if (isBesideDetail) shownSection == section else null,
                        below = when (section) {
                            StartSection.STOCK_OVERVIEW -> SectionButtons(0.dp) {
                                StockActionButtons(stockActions, onStockActionClick)
                            }
                            StartSection.SHOPPING_LIST -> SectionButtons(0.dp) {
                                ShoppingListButtons(
                                    onAddClick = onShoppingListAddClick,
                                    onShoppingModeClick = onShoppingModeClick,
                                )
                            }
                            StartSection.CHORES -> SectionButtons(0.dp) {
                                ChoreTrackingButton(onClick = onChoreTrackingClick)
                            }
                            StartSection.TASKS -> SectionButtons(0.dp) {
                                TaskCreateButton(onClick = onTaskCreateClick)
                            }
                            StartSection.BATTERIES -> SectionButtons(0.dp) {
                                BatteryTrackingButton(onClick = onBatteryTrackingClick)
                            }
                            StartSection.RECIPES,
                            StartSection.MEAL_PLAN,
                            StartSection.EQUIPMENT,
                            StartSection.CALENDAR,
                            StartSection.MASTER_DATA,
                            -> null
                        },
                    )
                }
            }
        }
        if (userentitiesPlace == groups.size) userentityGroup()
    }
}

/**
 * Buttons below a section's summary; [room] is the space they keep below their visible
 * containers for touch targets, which counts towards the item's bottom padding.
 */
private class SectionButtons(val room: Dp, val content: @Composable () -> Unit)

/**
 * Whether an item's content starts at its top like Material's three line items: with a list of
 * [bullets] or buttons below; a single summary line is a centered two line item.
 */
internal fun startsAtTop(bullets: List<String>, hasButtons: Boolean): Boolean =
    bullets.isNotEmpty() || hasButtons

/** What a section tells about its data: an introduction and a list, both optional. */
private class SectionSummary(val intro: String?, val bullets: List<String>)

/** The text of [section], its [placeholderOf] while its data is not there, e.g. after a switch. */
@Composable
private fun sectionSummary(section: StartSection, state: StartUiState?): SectionSummary =
    state?.let { knownSectionSummary(section, it) }
        ?: SectionSummary(stringResource(placeholderOf(section)), emptyList())

/** What a section without data says, so its buttons never move up to its title. */
internal fun placeholderOf(section: StartSection): StringResource = when (section) {
    StartSection.STOCK_OVERVIEW -> Res.string.stock_overview_empty
    StartSection.SHOPPING_LIST -> Res.string.start_shopping_list_nothing
    StartSection.RECIPES -> Res.string.recipes_empty
    StartSection.MEAL_PLAN -> Res.string.start_meal_plan_nothing
    StartSection.CALENDAR -> Res.string.calendar_nothing_today
    StartSection.CHORES,
    StartSection.TASKS,
    StartSection.BATTERIES,
    StartSection.EQUIPMENT,
    StartSection.MASTER_DATA,
    -> Res.string.objects_empty
}

@Composable
private fun knownSectionSummary(section: StartSection, state: StartUiState): SectionSummary? =
    when (section) {
        StartSection.STOCK_OVERVIEW -> state.stock?.let { stockSummary(it, state) }
        StartSection.SHOPPING_LIST -> state.shoppingLists?.let { shoppingListSummary(it) }
        StartSection.RECIPES -> state.recipes?.let { recipesSummary(it, state.checksRecipeStock) }
        StartSection.MEAL_PLAN -> state.mealPlanToday?.let { mealPlanSummary(it) }
        StartSection.CHORES -> state.chores?.let { choresSummary(it, state.choresDueSoonDays) }
        StartSection.TASKS -> state.tasks?.let { tasksSummary(it, state.tasksDueSoonDays) }
        StartSection.BATTERIES ->
            state.batteries?.let { batteriesSummary(it, state.batteriesDueSoonDays) }
        StartSection.EQUIPMENT -> state.equipmentCount?.let { equipmentSummary(it) }
        StartSection.CALENDAR -> SectionSummary(
            intro = if (state.calendarEventsToday == 0) {
                stringResource(Res.string.calendar_nothing_today)
            } else {
                pluralStringResource(
                    Res.plurals.calendar_events_today,
                    state.calendarEventsToday,
                    state.calendarEventsToday,
                )
            },
            bullets = emptyList(),
        )
        StartSection.MASTER_DATA -> state.masterDataCounts
            .map { (count, number) -> pluralStringResource(count.text, number, number) }
            .takeIf { it.isNotEmpty() }
            ?.let { SectionSummary(intro = joinedList(it), bullets = emptyList()) }
    }

/** [items] as one line of text, joined like the app language joins a list. */
@Composable
private fun joinedList(items: List<String>): String =
    items.reduce { joined, next -> stringResource(Res.string.start_list_join, joined, next) }

/**
 * What is in stock and worth, then like Grocy's messages above its stock overview what is due,
 * overdue, expired and below the min. stock amount; numbers of 0 are left out.
 */
@Composable
private fun stockSummary(summary: StockSummary, state: StartUiState): SectionSummary {
    val count = summary.productCount
    val value = summary.totalValue?.takeIf { count > 0 }
        ?.let { formatCurrency(it, state.currency, state.priceDecimals) }
    val inStock = if (count == 0) {
        stringResource(Res.string.stock_overview_empty)
    } else if (value != null) {
        pluralStringResource(Res.plurals.start_stock_in_stock_value, count, count, value)
    } else {
        pluralStringResource(Res.plurals.start_stock_in_stock, count, count)
    }
    val bullets = buildList {
        if (summary.dueSoonCount > 0) {
            val within = pluralStringResource(
                Res.plurals.start_stock_within_days,
                state.dueSoonDays,
                state.dueSoonDays,
            )
            add(
                pluralStringResource(
                    Res.plurals.start_stock_due_soon,
                    summary.dueSoonCount,
                    summary.dueSoonCount,
                    within,
                ),
            )
        }
        if (summary.overdueCount > 0) {
            add(
                pluralStringResource(
                    Res.plurals.start_stock_overdue,
                    summary.overdueCount,
                    summary.overdueCount,
                ),
            )
        }
        if (summary.expiredCount > 0) {
            add(
                pluralStringResource(
                    Res.plurals.start_stock_expired,
                    summary.expiredCount,
                    summary.expiredCount,
                ),
            )
        }
        if (summary.belowMinStockCount > 0) add(belowMinStock(summary))
    }
    val intro = if (bullets.isEmpty()) {
        inStock
    } else {
        stringResource(Res.string.start_summary_intro_list, inStock)
    }
    return SectionSummary(intro, bullets)
}

/**
 * The items still to buy, with several lists holding some of them per list like Grocy's list
 * chooser ("Name (count)"); lists without such items are left out.
 */
@Composable
private fun shoppingListSummary(summary: ShoppingListSummary): SectionSummary {
    val count = summary.undoneCount
    if (count == 0) {
        return SectionSummary(
            intro = stringResource(Res.string.start_shopping_list_nothing),
            bullets = emptyList(),
        )
    }
    val text = pluralStringResource(Res.plurals.start_shopping_list_undone, count, count)
    val lists = summary.lists.filter { it.undoneCount > 0 }
    if (lists.size < 2) {
        return SectionSummary(
            intro = text,
            bullets = emptyList(),
        )
    }
    return SectionSummary(
        intro = stringResource(Res.string.start_summary_intro_list, text),
        bullets = lists.map {
            stringResource(Res.string.shopping_list_list_with_count, it.name, it.undoneCount)
        },
    )
}

/**
 * How many recipes there are and, with the stock feature, how many of them the stock covers,
 * like the counts of Grocy's status filter; numbers of 0 are left out.
 */
@Composable
private fun recipesSummary(summary: RecipesSummary, checksStock: Boolean): SectionSummary {
    val count = summary.count
    val text = if (count == 0) {
        stringResource(Res.string.recipes_empty)
    } else {
        pluralStringResource(Res.plurals.start_recipes_count, count, count)
    }
    val bullets = if (checksStock) {
        listOfNotNull(
            summary.enoughInStock.takeIf { it > 0 }?.let {
                pluralStringResource(Res.plurals.start_recipes_enough, it, it)
            },
            summary.onShoppingList.takeIf { it > 0 }?.let {
                pluralStringResource(Res.plurals.start_recipes_on_list, it, it)
            },
            summary.notEnoughInStock.takeIf { it > 0 }?.let {
                pluralStringResource(Res.plurals.start_recipes_not_enough, it, it)
            },
        )
    } else {
        emptyList()
    }
    val intro = if (bullets.isEmpty()) {
        text
    } else {
        stringResource(Res.string.start_summary_intro_list, text)
    }
    return SectionSummary(intro, bullets)
}

/** What the meal plan has planned for today, as list like Grocy's day. */
@Composable
private fun mealPlanSummary(today: List<String>): SectionSummary =
    if (today.isEmpty()) {
        SectionSummary(
            stringResource(Res.string.start_meal_plan_nothing),
            emptyList(),
        )
    } else {
        SectionSummary(
            stringResource(
                Res.string.start_summary_intro_list,
                stringResource(Res.string.start_meal_plan_today),
            ),
            today,
        )
    }

/**
 * How many tasks are still to do, then like Grocy's messages above its tasks what is overdue and
 * due; numbers of 0 are left out.
 */
@Composable
private fun tasksSummary(summary: TasksSummary, dueSoonDays: Int): SectionSummary {
    val text = if (summary.count == 0) {
        stringResource(Res.string.objects_empty)
    } else {
        pluralStringResource(Res.plurals.tasks_count, summary.count, summary.count)
    }
    val bullets = listOfNotNull(
        summary.overdue.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.start_tasks_overdue, it, it)
        },
        summary.dueToday.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.start_tasks_due_today, it, it)
        },
        summary.dueSoon.takeIf { it > 0 && dueSoonDays > 0 }?.let {
            val within = pluralStringResource(
                Res.plurals.start_stock_within_days,
                dueSoonDays,
                dueSoonDays,
            )
            pluralStringResource(Res.plurals.start_tasks_due_soon, it, it, within)
        },
    )
    val intro = if (bullets.isEmpty()) {
        text
    } else {
        stringResource(Res.string.start_summary_intro_list, text)
    }
    return SectionSummary(intro, bullets)
}

/**
 * How many batteries there are, then like Grocy's messages above its batteries overview what is
 * overdue and due; numbers of 0 are left out.
 */
@Composable
private fun batteriesSummary(summary: BatteriesSummary, dueSoonDays: Int): SectionSummary {
    val text = if (summary.count == 0) {
        stringResource(Res.string.objects_empty)
    } else {
        pluralStringResource(
            Res.plurals.masterdata_batteries_count,
            summary.count,
            summary.count,
        )
    }
    val bullets = listOfNotNull(
        summary.overdue.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.start_batteries_overdue, it, it)
        },
        summary.dueToday.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.start_batteries_due_today, it, it)
        },
        summary.dueSoon.takeIf { it > 0 && dueSoonDays > 0 }?.let {
            val within = pluralStringResource(
                Res.plurals.start_stock_within_days,
                dueSoonDays,
                dueSoonDays,
            )
            pluralStringResource(Res.plurals.start_batteries_due_soon, it, it, within)
        },
    )
    val intro = if (bullets.isEmpty()) {
        text
    } else {
        stringResource(Res.string.start_summary_intro_list, text)
    }
    return SectionSummary(intro, bullets)
}

/** How many pieces of equipment there are. */
@Composable
private fun equipmentSummary(count: Int): SectionSummary = SectionSummary(
    intro = if (count == 0) {
        stringResource(Res.string.objects_empty)
    } else {
        pluralStringResource(Res.plurals.equipment_count, count, count)
    },
    bullets = emptyList(),
)

/**
 * How many chores there are, then like Grocy's messages above its chores overview what is
 * overdue, due and assigned to the user; numbers of 0 are left out.
 */
@Composable
private fun choresSummary(summary: ChoresSummary, dueSoonDays: Int): SectionSummary {
    val text = if (summary.count == 0) {
        stringResource(Res.string.objects_empty)
    } else {
        pluralStringResource(
            Res.plurals.masterdata_chores_count,
            summary.count,
            summary.count,
        )
    }
    val bullets = listOfNotNull(
        summary.overdue.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.start_chores_overdue, it, it)
        },
        summary.dueToday.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.start_chores_due_today, it, it)
        },
        summary.dueSoon.takeIf { it > 0 && dueSoonDays > 0 }?.let {
            val within = pluralStringResource(
                Res.plurals.start_stock_within_days,
                dueSoonDays,
                dueSoonDays,
            )
            pluralStringResource(Res.plurals.start_chores_due_soon, it, it, within)
        },
        summary.assignedToMe.takeIf { it > 0 }?.let {
            pluralStringResource(Res.plurals.start_chores_assigned_to_me, it, it)
        },
    )
    val intro = if (bullets.isEmpty()) {
        text
    } else {
        stringResource(Res.string.start_summary_intro_list, text)
    }
    return SectionSummary(intro, bullets)
}

/** The products below their min. stock amount and how many of them are on shopping lists. */
@Composable
private fun belowMinStock(summary: StockSummary): String {
    val below = summary.belowMinStockCount
    val onLists = summary.belowMinStockOnShoppingListCount
    val text = pluralStringResource(Res.plurals.start_stock_below_min, below, below)
    val listText = when {
        onLists == 0 -> null
        onLists < below ->
            pluralStringResource(Res.plurals.start_stock_some_on_lists, onLists, onLists)
        below == 1 -> stringResource(Res.string.start_stock_one_on_list)
        else -> stringResource(Res.string.start_stock_all_on_lists)
    }
    return listOfNotNull(text, listText).joinToString(" ")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionItem(
    section: StartSection,
    summary: SectionSummary?,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    selected: Boolean?,
    below: SectionButtons? = null,
) {
    PageItem(
        icon = section.icon,
        title = stringResource(section.title),
        summary = summary,
        index = index,
        count = count,
        onClick = onClick,
        selected = selected,
        below = below,
    )
}

@Composable
private fun PageItem(
    icon: DrawableResource,
    title: String,
    summary: SectionSummary?,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    selected: Boolean?,
    below: SectionButtons? = null,
) {
    val haptic = LocalHapticFeedback.current
    val click = {
        haptic.confirm()
        onClick()
    }
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    val colors = SegmentedListDefaults.colors()
    val modifier = Modifier.fillMaxWidth().clickCursor()
    val leading = @Composable {
        LeadingTrailingContentWrapper {
            Icon(painterResource(icon), contentDescription = null)
        }
    }
    val titleContent = @Composable {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLargeEmphasized,
        )
    }
    val supporting: (@Composable () -> Unit)? = if (summary != null || below != null) {
        {
            Column {
                summary?.let { SupportingBulletList(intro = it.intro, bullets = it.bullets) }
                below?.let {
                    if (summary != null) Spacer(Modifier.height(BelowSummarySpacing))
                    it.content()
                }
            }
        }
    } else {
        null
    }
    // A list or buttons below keep the icon at the top like Material's three line items, a single
    // line of summary is a two line item with everything centered
    val alignment = if (startsAtTop(summary?.bullets.orEmpty(), below != null)) {
        Alignment.Top
    } else {
        Alignment.CenterVertically
    }
    val contentPadding = below?.let { buttonsContentPadding(it.room) }
        ?: ListItemDefaults.ContentPadding

    // Beside a page a single choice marking it, without page a plain item (no radio semantics)
    if (selected != null) {
        SegmentedListItem(
            selected = selected,
            onClick = click,
            shapes = shapes,
            colors = colors,
            modifier = modifier,
            verticalAlignment = alignment,
            leadingContent = leading,
            supportingContent = supporting,
            contentPadding = contentPadding,
            content = titleContent,
        )
    } else {
        SegmentedListItem(
            onClick = click,
            shapes = shapes,
            colors = colors,
            modifier = modifier,
            verticalAlignment = alignment,
            leadingContent = leading,
            supportingContent = supporting,
            contentPadding = contentPadding,
            content = titleContent,
        )
    }
}

/**
 * Material's padding with [ButtonsBottomSpacing] below buttons that keep [room] below their
 * containers: the item's own bottom padding is too tight below a button group.
 */
@Composable
private fun buttonsContentPadding(room: Dp): PaddingValues {
    val direction = LocalLayoutDirection.current
    val default = ListItemDefaults.ContentPadding
    return PaddingValues(
        start = default.calculateStartPadding(direction),
        top = default.calculateTopPadding(),
        end = default.calculateEndPadding(direction),
        bottom = (ButtonsBottomSpacing - room).coerceAtLeast(0.dp),
    )
}

// Between a section's summary and its buttons
private val BelowSummarySpacing = 12.dp

// Between the visible buttons of a section and the item's bottom edge
private val ButtonsBottomSpacing = 16.dp

@Preview
@Composable
private fun StartScreenPreview() {
    GrocyTheme {
        StartContent(
            groups = StartLayout.Default.groups(null),
            stockActions = StockAction.entries,
            isDemoServer = true,
            isClientCertificateMissing = true,
            outdatedGrocyVersion = "3.3.2",
            pending = PendingOverview(),
            onPendingClick = {},
            state = null,
            isRefreshing = false,
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            isBesideDetail = false,
            showsScanButton = true,
            shownSection = null,
            onSectionClick = {},
            onWarningClick = {},
            onDemoLogoutClick = {},
            onStockActionClick = {},
            onScanClick = {},
            onShoppingListAddClick = {},
            onShoppingModeClick = {},
            onChoreTrackingClick = {},
            onTaskCreateClick = {},
            onBatteryTrackingClick = {},
            onUserentityClick = {},
            menuItems = emptyList(),
        )
    }
}

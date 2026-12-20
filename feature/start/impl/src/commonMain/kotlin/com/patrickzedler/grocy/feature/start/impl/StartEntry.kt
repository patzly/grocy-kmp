package com.patrickzedler.grocy.feature.start.impl

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.design.component.DetailPlaceholder
import com.patrickzedler.grocy.core.model.BehaviorSettings
import com.patrickzedler.grocy.core.model.calendar.CalendarView
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.start.StartSection
import com.patrickzedler.grocy.core.navigation.DetailRoute
import com.patrickzedler.grocy.core.navigation.Navigator
import com.patrickzedler.grocy.core.navigation.Route
import com.patrickzedler.grocy.core.navigation.listPaneMetadata
import com.patrickzedler.grocy.core.navigation.showsDetailBesideList
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_home
import com.patrickzedler.grocy.core.resources.start_select_hint
import com.patrickzedler.grocy.core.ui.sessions.SessionsViewModel
import com.patrickzedler.grocy.feature.about.api.AboutRoute
import com.patrickzedler.grocy.feature.batteries.api.BatteriesOverviewRoute
import com.patrickzedler.grocy.feature.batteries.api.BatteryTrackingRoute
import com.patrickzedler.grocy.feature.calendar.api.CalendarRoute
import com.patrickzedler.grocy.feature.calendar.api.fillsWindow
import com.patrickzedler.grocy.feature.chores.api.ChoreTrackingRoute
import com.patrickzedler.grocy.feature.chores.api.ChoresOverviewRoute
import com.patrickzedler.grocy.feature.equipment.api.EquipmentRoute
import com.patrickzedler.grocy.feature.masterdata.api.MasterDataRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserobjectsRoute
import com.patrickzedler.grocy.feature.recipes.api.MealPlanRoute
import com.patrickzedler.grocy.feature.recipes.api.RecipesRoute
import com.patrickzedler.grocy.feature.settings.api.PendingRoute
import com.patrickzedler.grocy.feature.settings.api.ServerSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.SettingsRoute
import com.patrickzedler.grocy.feature.shoppinglist.api.ShoppingListItemRoute
import com.patrickzedler.grocy.feature.shoppinglist.api.ShoppingListRoute
import com.patrickzedler.grocy.feature.shoppinglist.api.ShoppingModeRoute
import com.patrickzedler.grocy.feature.start.api.StartRoute
import com.patrickzedler.grocy.feature.stock.api.BookingRoute
import com.patrickzedler.grocy.feature.stock.api.ConsumeRoute
import com.patrickzedler.grocy.feature.stock.api.InventoryRoute
import com.patrickzedler.grocy.feature.stock.api.PurchaseRoute
import com.patrickzedler.grocy.feature.stock.api.StockOverviewRoute
import com.patrickzedler.grocy.feature.stock.api.TransferRoute
import com.patrickzedler.grocy.feature.tasks.api.TaskRoute
import com.patrickzedler.grocy.feature.tasks.api.TasksRoute
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

fun EntryProviderScope<NavKey>.startEntry(
    dependencies: StartDependencies,
    navigator: Navigator,
) {
    entry<StartRoute>(
        metadata = listPaneMetadata(StartRoute) {
            DetailPlaceholder(
                icon = painterResource(Res.drawable.ic_rounded_home),
                text = stringResource(Res.string.start_select_hint),
            )
        },
    ) {
        val server by dependencies.server.collectAsStateWithLifecycle()
        val certificateCheck = dependencies.clientCertificateCheck
        val isClientCertificateMissing by certificateCheck.missing.collectAsStateWithLifecycle()
        // Also back from choosing the certificate anew, the same alias stores no change
        LifecycleResumeEffect(certificateCheck) {
            certificateCheck.recheck()
            onPauseOrDispose {}
        }
        val isBesideDetail = showsDetailBesideList()
        val behavior by dependencies.behaviorSettings.settings.collectAsStateWithLifecycle()
        val config by dependencies.serverConfig.collectAsStateWithLifecycle()
        StartScreen(
            viewModel = viewModel {
                StartViewModel(
                    repository = dependencies.masterDataRepository,
                    stock = dependencies.stockRepository,
                    shoppingLists = dependencies.shoppingListRepository,
                    recipes = dependencies.recipesRepository,
                    mealPlan = dependencies.mealPlanRepository,
                    chores = dependencies.choresRepository,
                    tasks = dependencies.tasksRepository,
                    batteries = dependencies.batteriesRepository,
                    equipment = dependencies.equipmentRepository,
                    serverConfig = dependencies.serverConfig,
                    layout = dependencies.startLayoutRepository.layout,
                    calendarEvents = dependencies.calendarRepository.events,
                    connection = dependencies.server.map { it?.connection },
                    pending = dependencies.pendingRepository.overview,
                )
            },
            sessionsViewModel = viewModel { SessionsViewModel(dependencies.authRepository) },
            // What is open beside the start screen belongs to the former session
            onSessionSwitched = { navigator.replaceAll(StartRoute) },
            isDemoServer = server?.isDemo == true,
            isClientCertificateMissing = isClientCertificateMissing,
            outdatedGrocyVersion = server?.outdatedGrocyVersion,
            isBesideDetail = isBesideDetail,
            showsScanButton = showsScanButton(config, behavior),
            // Also while a page opened from it lies on top, e.g. the stock overview's pages
            shownSection = navigator.routeAfter(StartRoute)?.let(::startSectionOf),
            // The shopping list, the recipes and the chores are list-detail scenes of their
            // own, the meal plan needs the whole window
            onSectionClick = { section ->
                val route = section.route(dependencies.calendarOptions.view.value)
                if (section.opensBesideStart(route)) {
                    navigator.openDetail(route as DetailRoute)
                } else {
                    navigator.navigate(route)
                }
            },
            onSettingsClick = { navigator.navigate(SettingsRoute) },
            // Beside the start screen like its sections, in place of the one shown there
            onStockActionClick = { action -> navigator.openDetail(action.route) },
            onScanClick = { navigator.openDetail(scanToConsumeRoute()) },
            // In wide windows beside the shopping list, else a quick add of its own
            onShoppingListAddClick = { listId ->
                navigator.navigateAll(shoppingListAddRoutes(listId, isBesideDetail))
            },
            onShoppingModeClick = { navigator.navigate(ShoppingModeRoute()) },
            // In wide windows beside the chores overview, else a screen of its own
            onChoreTrackingClick = {
                navigator.navigateAll(choreTrackingRoutes(isBesideDetail))
            },
            // In wide windows beside the tasks, else a screen of its own
            onTaskCreateClick = { navigator.navigateAll(taskCreateRoutes(isBesideDetail)) },
            // In wide windows beside the batteries overview, else a screen of its own
            onBatteryTrackingClick = {
                navigator.navigateAll(batteryTrackingRoutes(isBesideDetail))
            },
            // Grocy's sidebar entry of a userentity, a scene of its own like the other lists
            onUserentityClick = { name -> navigator.navigate(UserobjectsRoute(name)) },
            // The client certificate is chosen there as well
            onWarningClick = {
                navigator.navigateAll(listOf(SettingsRoute, ServerSettingsRoute))
            },
            onAboutClick = { navigator.navigate(AboutRoute) },
            onPendingClick = { navigator.navigate(PendingRoute) },
        )
    }
}

/**
 * The page a section opens; the calendar in the view the user chose last ([calendarView]),
 * which decides whether it lies beside the start screen.
 */
internal fun StartSection.route(calendarView: CalendarView? = null): Route = when (this) {
    StartSection.STOCK_OVERVIEW -> StockOverviewRoute
    StartSection.SHOPPING_LIST -> ShoppingListRoute()
    StartSection.RECIPES -> RecipesRoute()
    StartSection.MEAL_PLAN -> MealPlanRoute()
    StartSection.CHORES -> ChoresOverviewRoute
    StartSection.TASKS -> TasksRoute
    StartSection.BATTERIES -> BatteriesOverviewRoute
    StartSection.EQUIPMENT -> EquipmentRoute
    StartSection.CALENDAR -> CalendarRoute(view = calendarView)
    StartSection.MASTER_DATA -> MasterDataRoute
}

/**
 * Whether the section's [route] lies beside the start screen in place of the one shown there; the
 * lists are scenes of their own, the meal plan and the calendar but its list fill the window.
 */
internal fun StartSection.opensBesideStart(route: Route): Boolean =
    route is DetailRoute && (route !is CalendarRoute || !route.fillsWindow)

/**
 * Whether the screen offers scanning to consume: unless the user turned it off in [behavior] (null
 * until it is read) or the server has no stock.
 */
internal fun showsScanButton(config: ServerConfig?, behavior: BehaviorSettings?): Boolean =
    behavior?.startScanButton == true && config?.stock != false

/** Consume with the camera open, one tap from the start screen (issue 14). */
internal fun scanToConsumeRoute() = ConsumeRoute(opensScanner = true)

/** The stock page of the start screen's button [this], beside the start screen. */
internal val StockAction.route: BookingRoute
    get() = when (this) {
        StockAction.PURCHASE -> PurchaseRoute()
        StockAction.CONSUME -> ConsumeRoute()
        StockAction.TRANSFER -> TransferRoute()
        StockAction.INVENTORY -> InventoryRoute()
    }

/**
 * What "Add item" of the start screen's shopping list [listId] opens: where details show
 * beside their list ([isBesideDetail]) the shopping list with the new item beside it, else
 * the item form alone, beside the start screen once the window grows.
 */
internal fun shoppingListAddRoutes(listId: Int?, isBesideDetail: Boolean): List<Route> =
    if (isBesideDetail) {
        listOf(ShoppingListRoute(listId), ShoppingListItemRoute(listId = listId))
    } else {
        listOf(ShoppingListItemRoute(listId = listId))
    }

/**
 * What the start screen's "Chore tracking" opens: where details show beside their list
 * ([isBesideDetail]) the chores overview with the tracking beside it, else the tracking alone,
 * beside the start screen once the window grows.
 */
internal fun choreTrackingRoutes(isBesideDetail: Boolean): List<Route> =
    if (isBesideDetail) {
        listOf(ChoresOverviewRoute, ChoreTrackingRoute())
    } else {
        listOf(ChoreTrackingRoute())
    }

/**
 * What the start screen's "Create task" opens: where details show beside their list
 * ([isBesideDetail]) the tasks with the form beside them, else the form alone, beside the
 * start screen once the window grows.
 */
internal fun taskCreateRoutes(isBesideDetail: Boolean): List<Route> =
    if (isBesideDetail) {
        listOf(TasksRoute, TaskRoute())
    } else {
        listOf(TaskRoute())
    }

/**
 * What the start screen's "Battery tracking" opens: where details show beside their list
 * ([isBesideDetail]) the batteries overview with the tracking beside it, else the tracking alone,
 * beside the start screen once the window grows.
 */
internal fun batteryTrackingRoutes(isBesideDetail: Boolean): List<Route> =
    if (isBesideDetail) {
        listOf(BatteriesOverviewRoute, BatteryTrackingRoute())
    } else {
        listOf(BatteryTrackingRoute())
    }

/** The section whose page [route] is, null for other routes. */
internal fun startSectionOf(route: NavKey): StartSection? =
    if (route is CalendarRoute) {
        StartSection.CALENDAR
    } else {
        StartSection.entries.firstOrNull { it.route() == route }
    }

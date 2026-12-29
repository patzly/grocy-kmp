package com.patrickzedler.grocy.apps.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onKeyEvent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.auth.AuthState
import com.patrickzedler.grocy.core.data.update.UpdateRepository
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.LocalPointerKind
import com.patrickzedler.grocy.core.design.component.LocalShortcutRegistry
import com.patrickzedler.grocy.core.design.component.LocalSplitLayout
import com.patrickzedler.grocy.core.design.component.ShortcutHelpTexts
import com.patrickzedler.grocy.core.design.component.ShortcutRegistry
import com.patrickzedler.grocy.core.design.component.SplitLayout
import com.patrickzedler.grocy.core.design.rememberPointerKindState
import com.patrickzedler.grocy.core.design.rememberResourcesReady
import com.patrickzedler.grocy.core.design.trackPointerKind
import com.patrickzedler.grocy.core.forms.DateInputSettings
import com.patrickzedler.grocy.core.forms.LocalCentsPrices
import com.patrickzedler.grocy.core.forms.LocalDateInput
import com.patrickzedler.grocy.core.forms.LocalDueDateUnlockOffer
import com.patrickzedler.grocy.core.forms.LocalEverythingDownloaded
import com.patrickzedler.grocy.core.forms.LocalTimeInput
import com.patrickzedler.grocy.core.forms.TimeInputChoice
import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.core.model.text.languageDateOrder
import com.patrickzedler.grocy.core.navigation.GrocyNavDisplay
import com.patrickzedler.grocy.core.navigation.LocalWindowOpener
import com.patrickzedler.grocy.core.navigation.Navigator
import com.patrickzedler.grocy.core.navigation.PaneLayout
import com.patrickzedler.grocy.core.navigation.Route
import com.patrickzedler.grocy.core.navigation.rememberNavigator
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_back
import com.patrickzedler.grocy.core.resources.app_name
import com.patrickzedler.grocy.core.resources.shortcut_next_pane
import com.patrickzedler.grocy.core.resources.shortcuts_group_general
import com.patrickzedler.grocy.core.resources.shortcuts_title
import com.patrickzedler.grocy.core.scanner.BarcodeDecoderFactory
import com.patrickzedler.grocy.core.scanner.HardwareScannerEffect
import com.patrickzedler.grocy.core.scanner.LocalBarcodeDecoderFactory
import com.patrickzedler.grocy.core.scanner.LocalExternalScanner
import com.patrickzedler.grocy.core.scanner.LocalScannerBehavior
import com.patrickzedler.grocy.core.scanner.LocalScannerCameraChoice
import com.patrickzedler.grocy.core.scanner.LocalTextRecognizerFactory
import com.patrickzedler.grocy.core.ui.AppMenuLinks
import com.patrickzedler.grocy.core.ui.LocalAppMenuLinks
import com.patrickzedler.grocy.core.ui.LocalBrowserLoginNetwork
import com.patrickzedler.grocy.core.ui.LocalUnlockState
import com.patrickzedler.grocy.core.ui.dialog.KeyboardShortcutsDialog
import com.patrickzedler.grocy.core.ui.dialog.UpdateAvailableDialog
import com.patrickzedler.grocy.feature.about.api.aboutRouteSerializers
import com.patrickzedler.grocy.feature.about.impl.aboutEntries
import com.patrickzedler.grocy.feature.batteries.api.BatteriesOverviewRoute
import com.patrickzedler.grocy.feature.batteries.api.batteriesRouteSerializers
import com.patrickzedler.grocy.feature.batteries.impl.batteriesEntries
import com.patrickzedler.grocy.feature.calendar.api.calendarRouteSerializers
import com.patrickzedler.grocy.feature.calendar.impl.calendarEntries
import com.patrickzedler.grocy.feature.chores.api.ChoresOverviewRoute
import com.patrickzedler.grocy.feature.chores.api.choresRouteSerializers
import com.patrickzedler.grocy.feature.chores.impl.choresEntries
import com.patrickzedler.grocy.feature.equipment.api.equipmentRouteSerializers
import com.patrickzedler.grocy.feature.equipment.impl.equipmentEntries
import com.patrickzedler.grocy.feature.login.api.LoginChoiceRoute
import com.patrickzedler.grocy.feature.login.api.loginRouteSerializers
import com.patrickzedler.grocy.feature.login.impl.loginEntries
import com.patrickzedler.grocy.feature.masterdata.api.masterDataRouteSerializers
import com.patrickzedler.grocy.feature.masterdata.impl.masterDataEntries
import com.patrickzedler.grocy.feature.recipes.api.MealPlanRoute
import com.patrickzedler.grocy.feature.recipes.api.recipesRouteSerializers
import com.patrickzedler.grocy.feature.recipes.impl.recipesEntries
import com.patrickzedler.grocy.feature.settings.api.SettingsRoute
import com.patrickzedler.grocy.feature.settings.api.settingsRouteSerializers
import com.patrickzedler.grocy.feature.settings.impl.settingsEntries
import com.patrickzedler.grocy.feature.shoppinglist.api.shoppingListRouteSerializers
import com.patrickzedler.grocy.feature.shoppinglist.impl.shoppingListEntries
import com.patrickzedler.grocy.feature.start.api.StartRoute
import com.patrickzedler.grocy.feature.start.api.startRouteSerializers
import com.patrickzedler.grocy.feature.start.impl.startEntry
import com.patrickzedler.grocy.feature.stock.api.StockOverviewRoute
import com.patrickzedler.grocy.feature.stock.api.bookingRoute
import com.patrickzedler.grocy.feature.stock.api.stockRouteSerializers
import com.patrickzedler.grocy.feature.stock.impl.scan.UnclaimedScanHost
import com.patrickzedler.grocy.feature.stock.impl.stockEntries
import com.patrickzedler.grocy.feature.tasks.api.TasksRoute
import com.patrickzedler.grocy.feature.tasks.api.tasksRouteSerializers
import com.patrickzedler.grocy.feature.tasks.impl.tasksEntries
import kotlinx.coroutines.launch
import kotlinx.serialization.modules.plus
import org.jetbrains.compose.resources.stringResource

internal val routeSerializers =
    startRouteSerializers + loginRouteSerializers + aboutRouteSerializers +
        settingsRouteSerializers + masterDataRouteSerializers + stockRouteSerializers +
        shoppingListRouteSerializers + recipesRouteSerializers + choresRouteSerializers +
        tasksRouteSerializers + batteriesRouteSerializers + equipmentRouteSerializers +
        calendarRouteSerializers

/**
 * Shared entry point of the Android and web apps.
 *
 * [onContentReady] is called once the first real screen is shown, platforms use it to remove
 * their splash screen. [shortcuts] are the keyboard shortcuts of this window, which also gets
 * the keys that reach no focused element; [onShowShortcuts] opens the platform's list of
 * them, null for the app's own dialog. [requests] are the pages this window was asked to show;
 * [openWindow] opens a `grocy://` link in a new window, null where the window has no others.
 */
@Composable
fun GrocyApp(
    graph: AppGraph,
    requests: WindowRequests,
    onContentReady: () -> Unit = {},
    openWindow: ((link: String) -> Unit)? = null,
    shortcuts: ShortcutRegistry = remember { ShortcutRegistry() },
    onShowShortcuts: (() -> Unit)? = null,
) {
    // Nothing until the stored appearance is read, the splash or loading screen covers it
    val appearance = graph.appearanceRepository.appearance.collectAsStateWithLifecycle().value
        ?: return

    GrocyTheme(appearance = appearance) {
        val authState by graph.authRepository.authState
            .collectAsStateWithLifecycle(initialValue = null)
        val resourcesReady = rememberResourcesReady()
        val barcodeDecoderFactory by graph.barcodeDecoderFactory
            .collectAsStateWithLifecycle(initialValue = BarcodeDecoderFactory.Zxing)
        val scansDueDates by graph.scansDueDates.collectAsStateWithLifecycle()
        val offersDueDateUnlock by graph.offersDueDateUnlock.collectAsStateWithLifecycle()
        val scannerOptions by graph.scannerOptions.collectAsStateWithLifecycle()

        val pointerKind = rememberPointerKindState()
        val unlockState by graph.unlockRepository.unlockState.collectAsStateWithLifecycle()
        val behavior by graph.behaviorSettingsRepository.settings.collectAsStateWithLifecycle()
        val languageOrder = remember { languageDateOrder() }
        val scope = rememberCoroutineScope()
        val timeInput = remember(behavior?.timeInput) {
            TimeInputChoice(isInput = behavior?.timeInput == true) { isInput ->
                // In the app's scope: the time picker closes right after
                scope.launch {
                    graph.behaviorSettingsRepository.update { it.copy(timeInput = isInput) }
                }
            }
        }
        var showsShortcuts by rememberSaveable { mutableStateOf(false) }
        ShortcutHelpEffect(shortcuts, onShowShortcuts ?: { showsShortcuts = true })
        val isEverythingDownloaded by graph.serverRepository.isEverythingDownloaded
            .collectAsStateWithLifecycle()
        val windowOpener = remember(openWindow) { openWindow?.let(::linkWindowOpener) }

        CompositionLocalProvider(
            LocalBarcodeDecoderFactory provides barcodeDecoderFactory,
            LocalScannerBehavior provides scannerBehaviorOf(scannerOptions),
            LocalScannerCameraChoice provides graph::chooseScannerCamera,
            LocalExternalScanner provides graph.externalScanner
                .takeIf { scannerOptions?.hardwareScanner == true },
            LocalBrowserLoginNetwork provides graph::browserLoginNetwork,
            LocalTextRecognizerFactory provides graph.textRecognizer.takeIf { scansDueDates },
            LocalDueDateUnlockOffer provides offersDueDateUnlock,
            LocalEverythingDownloaded provides isEverythingDownloaded,
            LocalPointerKind provides pointerKind,
            LocalShortcutRegistry provides shortcuts,
            LocalUnlockState provides unlockState,
            LocalWindowOpener provides windowOpener,
            LocalDateInput provides DateInputSettings(
                keyboard = behavior?.dateKeyboard == true,
                order = behavior?.dateInputOrder?.fixed ?: languageOrder,
            ),
            LocalTimeInput provides timeInput,
            LocalCentsPrices provides (behavior?.centsPrices == true),
        ) {
            // Screen transitions fade, this keeps the window or page behind them out of sight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .trackPointerKind(pointerKind)
                    // Keys no focused element took, text fields keep Ctrl+Z, C, V and A
                    .onKeyEvent(shortcuts::handle)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                // Null only for the moment until the stored login has been read
                authState?.let {
                    HardwareScannerEffect(
                        config = hardwareScannerConfigOf(scannerOptions),
                        scanner = graph.externalScanner,
                    )
                    GrocyNavigation(graph, requests, it)
                    LaunchedEffect(resourcesReady) {
                        if (resourcesReady) onContentReady()
                    }
                    UpdateOffer(graph.updateRepository)
                }
                // Also before the login, whose first request may go into the local network
                graph.localNetworkGate?.let { LocalNetworkPrompt(it) }
                graph.certificateGate?.let { CertificatePrompt(it) }
                if (showsShortcuts) {
                    KeyboardShortcutsDialog(
                        groups = shortcuts.groups(),
                        onDismissRequest = { showsShortcuts = false },
                        isApple = isApplePlatform(),
                    )
                }
            }
        }
    }
}

@Composable
private fun GrocyNavigation(
    graph: AppGraph,
    requests: WindowRequests,
    authState: AuthState,
) {
    val isLoggedIn = authState is AuthState.LoggedIn
    val navigator = rememberNavigator(
        startRoute = if (isLoggedIn) StartRoute else LoginChoiceRoute,
        routeSerializers = routeSerializers,
    )

    // Reacts only to real login and logout, not to a restored back stack after process death
    var shownLoggedIn by rememberSaveable { mutableStateOf(isLoggedIn) }
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn != shownLoggedIn) {
            navigator.replaceAll(if (isLoggedIn) StartRoute else LoginChoiceRoute)
            shownLoggedIn = isLoggedIn
        }
    }

    val openedNotification by requests.openedNotification.collectAsStateWithLifecycle()
    LaunchedEffect(openedNotification, isLoggedIn) {
        val kind = openedNotification ?: return@LaunchedEffect
        if (isLoggedIn) navigator.showFeatureOf(kind)
        requests.notificationOpened()
    }

    // A widget's or a link's page, on top of what the user was doing, so back returns to it
    val openedRoute by requests.openedRoute.collectAsStateWithLifecycle()
    LaunchedEffect(openedRoute, isLoggedIn) {
        val route = openedRoute ?: return@LaunchedEffect
        if (isLoggedIn && navigator.currentRoute != route) {
            navigator.navigateAll(openedRoutesOf(route))
        }
        requests.routeOpened()
    }

    // What another device continues, logged out nothing
    val connection = (authState as? AuthState.LoggedIn)?.connection
    LaunchedEffect(navigator, connection) {
        snapshotFlow { navigator.currentRoute }.collect { route ->
            requests.shownPage = connection?.let { connection ->
                DeepLinks.handoffLinkOf(route)?.let { ShownPage(it, connection.serverUrl) }
            }
        }
    }

    // The app menu of the features' screens leads to the settings
    val appMenuLinks = remember(navigator) {
        AppMenuLinks(onSettingsClick = { navigator.navigate(SettingsRoute) })
    }
    // Read at app start like the login, so the panes open at their kept width in the first frame
    val listPaneWidth = graph.paneLayoutRepository.listPaneWidth
        .collectAsStateWithLifecycle().value ?: return
    // Only the first width: the panes' own state follows the handle from there
    val paneLayout = remember {
        PaneLayout(listPercent = listPaneWidth, onListPercentChange = graph::saveListPaneWidth)
    }
    // The current width: every screen with two lists side by side starts at the last one chosen
    val splitColumnsWidth = graph.paneLayoutRepository.splitColumnsWidth
        .collectAsStateWithLifecycle().value ?: return
    val splitLayout = remember(splitColumnsWidth) {
        SplitLayout(
            firstPercent = splitColumnsWidth,
            onFirstPercentChange = graph::saveSplitColumnsWidth,
        )
    }
    CompositionLocalProvider(
        LocalAppMenuLinks provides appMenuLinks,
        LocalSplitLayout provides splitLayout,
    ) {
        GrocyNavDisplay(navigator, paneLayout = paneLayout) {
            loginEntries(graph.loginDependencies, navigator)
            startEntry(graph.startDependencies, navigator)
            aboutEntries(graph.aboutDependencies, navigator)
            settingsEntries(graph.settingsDependencies, navigator)
            masterDataEntries(graph.masterDataDependencies, navigator)
            stockEntries(graph.stockDependencies, navigator)
            shoppingListEntries(graph.shoppingListDependencies, navigator)
            recipesEntries(graph.recipesDependencies, navigator)
            choresEntries(graph.choresDependencies, navigator)
            tasksEntries(graph.tasksDependencies, navigator)
            batteriesEntries(graph.batteriesDependencies, navigator)
            equipmentEntries(graph.equipmentDependencies, navigator)
            calendarEntries(graph.calendarDependencies, navigator)
        }
        if (authState is AuthState.LoggedIn) {
            ProxyLoginPrompt(graph.proxyLoginRenewal, authState.connection)
        }
        if (isLoggedIn) {
            // A hardware scanner's code no scanner field took, e.g. scanned on the start screen
            val serverConfig by graph.serverRepository.serverConfig.collectAsStateWithLifecycle()
            UnclaimedScanHost(serverConfig) { kind, code ->
                navigator.navigate(bookingRoute(kind, barcode = code))
            }
        }
    }
}

/** Shows the feature of a notification on top, so back returns to what the user was doing. */
private fun Navigator.showFeatureOf(kind: NotificationKind) {
    val route = notificationRouteOf(kind)
    if (currentRoute != route) navigate(route)
}

/** The page a notification of [kind] opens. */
internal fun notificationRouteOf(kind: NotificationKind): Route = when (kind) {
    NotificationKind.STOCK -> StockOverviewRoute
    NotificationKind.CHORES -> ChoresOverviewRoute
    NotificationKind.TASKS -> TasksRoute
    NotificationKind.BATTERIES -> BatteriesOverviewRoute
    NotificationKind.MEAL_PLAN -> MealPlanRoute()
}

/**
 * Automatic update checks where the platform allows them (the web app) and the dialog for an
 * update they find, over whatever screen is open. Elsewhere updates are only checked in About.
 */
@Composable
private fun UpdateOffer(updateRepository: UpdateRepository) {
    LaunchedEffect(updateRepository) {
        updateRepository.runAutomaticChecks()
    }
    val pendingUpdate by updateRepository.pendingUpdate.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    pendingUpdate?.let { update ->
        UpdateAvailableDialog(
            update = update,
            onUpdate = { scope.launch { updateRepository.install() } },
            onLater = { updateRepository.postpone(update) },
        )
    }
}

/** Gives [shortcuts] the texts of their list and how to [show] it while this window is shown. */
@Composable
private fun ShortcutHelpEffect(shortcuts: ShortcutRegistry, show: () -> Unit) {
    val texts = ShortcutHelpTexts(
        appGroup = stringResource(Res.string.app_name),
        generalGroup = stringResource(Res.string.shortcuts_group_general),
        back = stringResource(Res.string.action_back),
        nextPane = stringResource(Res.string.shortcut_next_pane),
        shortcuts = stringResource(Res.string.shortcuts_title),
    )
    val currentShow by rememberUpdatedState(show)
    SideEffect { shortcuts.helpTexts = texts }
    DisposableEffect(shortcuts) {
        shortcuts.onShowShortcuts = { currentShow() }
        onDispose { shortcuts.onShowShortcuts = null }
    }
}

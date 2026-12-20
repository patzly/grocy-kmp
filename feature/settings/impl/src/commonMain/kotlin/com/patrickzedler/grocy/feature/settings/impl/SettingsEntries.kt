package com.patrickzedler.grocy.feature.settings.impl

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.data.settings.SettingsBackup
import com.patrickzedler.grocy.core.design.component.DetailPlaceholder
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.navigation.DetailRoute
import com.patrickzedler.grocy.core.navigation.Navigator
import com.patrickzedler.grocy.core.navigation.detailPaneMetadata
import com.patrickzedler.grocy.core.navigation.hasBackButton
import com.patrickzedler.grocy.core.navigation.listPaneMetadata
import com.patrickzedler.grocy.core.navigation.showsDetailBesideList
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_settings
import com.patrickzedler.grocy.core.resources.settings_select_hint
import com.patrickzedler.grocy.feature.masterdata.api.UserRoute
import com.patrickzedler.grocy.feature.masterdata.api.UsersRoute
import com.patrickzedler.grocy.feature.settings.api.BackupSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.BehaviorSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.CertificateSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.GeneralSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.GrocySettingsPageRoute
import com.patrickzedler.grocy.feature.settings.api.GrocySettingsRoute
import com.patrickzedler.grocy.feature.settings.api.LogRoute
import com.patrickzedler.grocy.feature.settings.api.NetworkSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.NotificationSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.PendingRoute
import com.patrickzedler.grocy.feature.settings.api.ScannerSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.ServerSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.SettingsRoute
import com.patrickzedler.grocy.feature.settings.api.ShoppingModeSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.StockSettingsRoute
import com.patrickzedler.grocy.feature.settings.api.UserSettingsRoute
import com.patrickzedler.grocy.feature.settings.impl.backup.BackupSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.backup.BackupSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.behavior.BehaviorSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.behavior.BehaviorSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.certificates.CertificatesScreen
import com.patrickzedler.grocy.feature.settings.impl.certificates.CertificatesViewModel
import com.patrickzedler.grocy.feature.settings.impl.general.GeneralSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.general.GeneralSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.grocy.GrocySettingsLinks
import com.patrickzedler.grocy.feature.settings.impl.grocy.GrocySettingsPageScreen
import com.patrickzedler.grocy.feature.settings.impl.grocy.GrocySettingsPageViewModel
import com.patrickzedler.grocy.feature.settings.impl.grocy.GrocySettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.grocy.GrocySettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.log.LogScreen
import com.patrickzedler.grocy.feature.settings.impl.log.LogViewModel
import com.patrickzedler.grocy.feature.settings.impl.network.NetworkSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.network.NetworkSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.notifications.NotificationSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.notifications.NotificationSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.pending.PendingScreen
import com.patrickzedler.grocy.feature.settings.impl.pending.PendingViewModel
import com.patrickzedler.grocy.feature.settings.impl.reset.ResetSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.scanner.ScannerSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.scanner.ScannerSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.server.ServerSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.server.ServerSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.shoppingmode.ShoppingModeSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.shoppingmode.ShoppingModeSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.stock.StockSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.stock.StockSettingsViewModel
import com.patrickzedler.grocy.feature.settings.impl.user.UserSettingsScreen
import com.patrickzedler.grocy.feature.settings.impl.user.UserSettingsViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

fun EntryProviderScope<NavKey>.settingsEntries(
    dependencies: SettingsDependencies,
    navigator: Navigator,
) {
    val menuActions = SettingsMenuActions(
        onLogClick = { navigator.navigate(LogRoute) },
        logSource = dependencies.logReader.source,
    )

    entry<SettingsRoute>(
        metadata = listPaneMetadata(SettingsRoute) {
            DetailPlaceholder(
                icon = painterResource(Res.drawable.ic_rounded_settings),
                text = stringResource(Res.string.settings_select_hint),
            )
        },
    ) { route ->
        SettingsScreen(
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            isBesideDetail = showsDetailBesideList(),
            shownCategory = settingsCategoryOf(navigator.currentRoute),
            isBackupShown = navigator.currentRoute is BackupSettingsRoute,
            onBackClick = { navigator.goBack(from = route) },
            onCategoryClick = { category -> navigator.openDetail(category.route) },
            onBackupClick = { navigator.openDetail(BackupSettingsRoute()) },
            resetViewModel = viewModel {
                ResetSettingsViewModel(
                    reset = {
                        settingsBackup(dependencies).reset()
                        dependencies.notificationRepository.reset()
                        dependencies.shoppingListNotifications.reset()
                    },
                    restartRequired = { isNetworkRestartRequired(dependencies) },
                )
            },
            onRestart = dependencies::restartApp,
        )
    }

    entry<GeneralSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        GeneralSettingsScreen(
            viewModel = viewModel {
                GeneralSettingsViewModel(
                    appearanceRepository = dependencies.appearanceRepository,
                    languageStore = dependencies.appLanguageStore,
                    server = dependencies.serverRepository.server,
                    demoServerSwitcher = dependencies.demoServerSwitcher(),
                    startLayoutRepository = dependencies.startLayoutRepository,
                    behaviorRepository = dependencies.behaviorSettings,
                    serverConfig = dependencies.serverRepository.serverConfig,
                )
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<ServerSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        ServerSettingsScreen(
            viewModel = viewModel {
                ServerSettingsViewModel(
                    serverRepository = dependencies.serverRepository,
                    authRepository = dependencies.authRepository,
                    demoServerSwitcher = dependencies.demoServerSwitcher(),
                    pending = dependencies.pendingRepository.overview,
                )
            },
            certificatesViewModel = certificatesViewModel(dependencies),
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            onGrocySettingsClick = { navigator.navigate(GrocySettingsRoute) },
            onPendingClick = { navigator.navigate(PendingRoute) },
            onRestart = dependencies::restartApp,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<GrocySettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        GrocySettingsScreen(
            viewModel = viewModel {
                GrocySettingsViewModel(
                    serverConfig = dependencies.serverRepository.serverConfig,
                    repository = dependencies.masterDataRepository,
                )
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            // The pages take this page's place beside the categories, back returns to it
            links = GrocySettingsLinks(
                onStockSettingsClick = {
                    navigator.navigate(StockSettingsRoute(inSettings = true))
                },
                onPageClick = { navigator.navigate(GrocySettingsPageRoute(it)) },
                onUserSettingsClick = { navigator.navigate(UserSettingsRoute) },
                onManageUsersClick = { navigator.navigate(UsersRoute) },
                onChangePasswordClick = {
                    navigator.navigate(UserRoute(it, changePassword = true))
                },
            ),
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<GrocySettingsPageRoute>(metadata = detailPaneMetadata(SettingsRoute)) { route ->
        GrocySettingsPageScreen(
            viewModel = viewModel {
                GrocySettingsPageViewModel(dependencies.masterDataRepository, route.page)
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<UserSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        UserSettingsScreen(
            viewModel = viewModel {
                UserSettingsViewModel(
                    dependencies.masterDataRepository,
                    dependencies.serverRepository.server,
                )
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    // Beside the categories when opened from Grocy's settings, or from the products in wide
    // windows together with both; from the products in narrow ones beside their list
    entry<StockSettingsRoute>(
        metadata = { route ->
            if (route.inSettings) {
                detailPaneMetadata(SettingsRoute, backLeavesScene = route.backLeavesSettings)
            } else {
                emptyMap()
            }
        },
    ) { route ->
        StockSettingsScreen(
            viewModel = viewModel { StockSettingsViewModel(dependencies.masterDataRepository) },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = {
                if (route.backLeavesSettings) {
                    navigator.goBack(from = SettingsRoute)
                } else {
                    navigator.goBack()
                }
            },
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<NetworkSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        NetworkSettingsScreen(
            viewModel = viewModel { NetworkSettingsViewModel(dependencies.networkSettings) },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            onRestart = dependencies::restartApp,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<CertificateSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        CertificatesScreen(
            viewModel = certificatesViewModel(dependencies),
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<BehaviorSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        BehaviorSettingsScreen(
            viewModel = viewModel {
                BehaviorSettingsViewModel(
                    repository = dependencies.behaviorSettings,
                    serverConfig = dependencies.serverRepository.serverConfig,
                    maxShortcuts = dependencies.maxLauncherShortcuts,
                )
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<ScannerSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        ScannerSettingsScreen(
            viewModel = viewModel {
                ScannerSettingsViewModel(
                    scannerRepository = dependencies.scannerRepository,
                    unlockRepository = dependencies.unlockRepository,
                )
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    // Beside the categories, or from the shopping mode beside its list
    entry<ShoppingModeSettingsRoute>(
        metadata = { route ->
            if (route.inSettings) detailPaneMetadata(SettingsRoute) else emptyMap()
        },
    ) { route ->
        ShoppingModeSettingsScreen(
            viewModel = viewModel {
                ShoppingModeSettingsViewModel(dependencies.shoppingModeSettings)
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            inSettings = route.inSettings,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
            hasBackButton = hasBackButton(),
        )
    }

    entry<NotificationSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) {
        NotificationSettingsScreen(
            viewModel = viewModel {
                NotificationSettingsViewModel(
                    repository = dependencies.notificationRepository,
                    serverConfig = dependencies.serverRepository.serverConfig,
                    shoppingListSettings = dependencies.shoppingListNotifications.settings,
                    enableShoppingList = dependencies.shoppingListNotifications::setEnabled,
                )
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<BackupSettingsRoute>(metadata = detailPaneMetadata(SettingsRoute)) { route ->
        BackupSettingsScreen(
            viewModel = viewModel {
                BackupSettingsViewModel(
                    backup = settingsBackup(dependencies),
                    restartRequired = { isNetworkRestartRequired(dependencies) },
                    openedFile = route.openedFile?.let(dependencies.openedFiles::take),
                )
            },
            menuViewModel = settingsMenuViewModel(dependencies),
            menuActions = menuActions,
            onBackClick = navigator::goBack,
            onRestart = dependencies::restartApp,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }

    entry<PendingRoute> {
        PendingScreen(
            viewModel = viewModel { PendingViewModel(dependencies.pendingRepository) },
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
            hasBackButton = hasBackButton(),
        )
    }

    entry<LogRoute> {
        LogScreen(
            viewModel = viewModel { LogViewModel(dependencies.logReader) },
            menuViewModel = settingsMenuViewModel(dependencies),
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
            hasBackButton = hasBackButton(),
        )
    }
}

/** The page a category opens. */
internal val SettingsCategory.route: DetailRoute
    get() = when (this) {
        SettingsCategory.GENERAL -> GeneralSettingsRoute
        SettingsCategory.SERVER -> ServerSettingsRoute
        SettingsCategory.NETWORK -> NetworkSettingsRoute
        SettingsCategory.BEHAVIOR -> BehaviorSettingsRoute
        SettingsCategory.SCANNER -> ScannerSettingsRoute
        SettingsCategory.NOTIFICATIONS -> NotificationSettingsRoute
        SettingsCategory.SHOPPING_LIST -> ShoppingModeSettingsRoute()
    }

/** The category whose page [route] is or was opened from, null for other routes. */
internal fun settingsCategoryOf(route: NavKey): SettingsCategory? = when {
    route is StockSettingsRoute && route.inSettings -> SettingsCategory.SERVER
    route is GrocySettingsPageRoute -> SettingsCategory.SERVER
    route == GrocySettingsRoute || route == UserSettingsRoute -> SettingsCategory.SERVER
    route == CertificateSettingsRoute -> SettingsCategory.SERVER
    else -> SettingsCategory.entries.firstOrNull { it.route == route }
}

@Composable
private fun settingsMenuViewModel(dependencies: SettingsDependencies): SettingsMenuViewModel =
    viewModel { SettingsMenuViewModel(dependencies.unlockRepository) }

@Composable
private fun certificatesViewModel(dependencies: SettingsDependencies): CertificatesViewModel =
    viewModel {
        CertificatesViewModel(
            repository = dependencies.certificateRepository,
            server = dependencies.serverRepository.server,
            authRepository = dependencies.authRepository,
        )
    }

private fun SettingsDependencies.demoServerSwitcher() =
    DemoServerSwitcher(authRepository, serverRepository)

/** Whether the stored network settings differ from those this process started with. */
private fun isNetworkRestartRequired(dependencies: SettingsDependencies): Boolean =
    dependencies.networkSettings.settings.value
        ?.let(dependencies.networkSettings::restartRequired) == true

private fun settingsBackup(dependencies: SettingsDependencies) =
    SettingsBackup(dependencies.settingsStore, dependencies.appLanguageStore)

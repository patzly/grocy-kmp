package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.assistant.AssistantActions
import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.data.auth.ProxyLoginRenewal
import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.calendar.CalendarRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.credentials.CredentialStore
import com.patrickzedler.grocy.core.data.equipment.EquipmentRepository
import com.patrickzedler.grocy.core.data.language.AppLanguageStore
import com.patrickzedler.grocy.core.data.log.LogReader
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.notifications.NotificationRepository
import com.patrickzedler.grocy.core.data.notifications.RepositoryNotificationDataSource
import com.patrickzedler.grocy.core.data.notifications.ShoppingListNotificationRepository
import com.patrickzedler.grocy.core.data.productfacts.ProductFactsRepository
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.data.scanner.ScannerRepository
import com.patrickzedler.grocy.core.data.server.GROCY_GITHUB_REPOSITORY
import com.patrickzedler.grocy.core.data.server.ServerRepository
import com.patrickzedler.grocy.core.data.server.ServerState
import com.patrickzedler.grocy.core.data.settings.AppearanceRepository
import com.patrickzedler.grocy.core.data.settings.BatteriesJournalOptionsRepository
import com.patrickzedler.grocy.core.data.settings.BatteriesOverviewOptionsRepository
import com.patrickzedler.grocy.core.data.settings.BehaviorSettingsRepository
import com.patrickzedler.grocy.core.data.settings.CalendarOptionsRepository
import com.patrickzedler.grocy.core.data.settings.CertificateRepository
import com.patrickzedler.grocy.core.data.settings.CertificateTrustGate
import com.patrickzedler.grocy.core.data.settings.ChoresJournalOptionsRepository
import com.patrickzedler.grocy.core.data.settings.ChoresOverviewOptionsRepository
import com.patrickzedler.grocy.core.data.settings.ClientCertificateCheck
import com.patrickzedler.grocy.core.data.settings.EquipmentOptionsRepository
import com.patrickzedler.grocy.core.data.settings.NetworkSettingsRepository
import com.patrickzedler.grocy.core.data.settings.OpenedFiles
import com.patrickzedler.grocy.core.data.settings.RecipesOptionsRepository
import com.patrickzedler.grocy.core.data.settings.ScannerFormsRepository
import com.patrickzedler.grocy.core.data.settings.SettingsStore
import com.patrickzedler.grocy.core.data.settings.ShoppingListOptionsRepository
import com.patrickzedler.grocy.core.data.settings.ShoppingModeSettingsRepository
import com.patrickzedler.grocy.core.data.settings.PaneLayoutRepository
import com.patrickzedler.grocy.core.data.settings.StartLayoutRepository
import com.patrickzedler.grocy.core.data.settings.StockOverviewOptionsRepository
import com.patrickzedler.grocy.core.data.settings.TasksOverviewOptionsRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.sync.DiscardedExecutionsRepository
import com.patrickzedler.grocy.core.data.sync.PendingRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.data.unlock.UnlockRepository
import com.patrickzedler.grocy.core.data.update.UpdateRepository
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.data.widget.WidgetDataRefresher
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.network.CertificateSettings
import com.patrickzedler.grocy.core.model.network.NetworkProxy
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.network.GitHubReleases
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.LocalNetworkGate
import com.patrickzedler.grocy.core.network.ProductFactsApi
import com.patrickzedler.grocy.core.network.ProxyLoginRequests
import com.patrickzedler.grocy.core.network.RecipeImportApi
import com.patrickzedler.grocy.core.network.TlsOptions
import com.patrickzedler.grocy.core.network.areCertificatesSupported
import com.patrickzedler.grocy.core.network.createGrocyHttpClient
import com.patrickzedler.grocy.core.network.isRecipeImportSupported
import com.patrickzedler.grocy.core.scanner.BarcodeDecoderFactory
import com.patrickzedler.grocy.core.scanner.ExternalScanner
import com.patrickzedler.grocy.core.scanner.TextRecognizerFactory
import com.patrickzedler.grocy.core.scanner.supportsHardwareScanners
import com.patrickzedler.grocy.core.ui.BrowserLoginNetwork
import com.patrickzedler.grocy.feature.about.impl.AboutDependencies
import com.patrickzedler.grocy.feature.batteries.impl.BatteriesDependencies
import com.patrickzedler.grocy.feature.calendar.impl.CalendarDependencies
import com.patrickzedler.grocy.feature.chores.impl.ChoresDependencies
import com.patrickzedler.grocy.feature.equipment.impl.EquipmentDependencies
import com.patrickzedler.grocy.feature.login.impl.LoginDependencies
import com.patrickzedler.grocy.feature.masterdata.impl.MasterDataDependencies
import com.patrickzedler.grocy.feature.recipes.impl.RecipesDependencies
import com.patrickzedler.grocy.feature.settings.impl.SettingsDependencies
import com.patrickzedler.grocy.feature.shoppinglist.impl.ShoppingListDependencies
import com.patrickzedler.grocy.feature.start.impl.StartDependencies
import com.patrickzedler.grocy.feature.stock.impl.StockDependencies
import com.patrickzedler.grocy.feature.tasks.impl.TasksDependencies
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Manual dependency injection: creates every shared object once and hands it to the features.
 *
 * Created once per process, on Android in the Application class, on the web in main().
 * Only the constructor is public, everything else is wired inside this module.
 */
class AppGraph(
    private val platform: PlatformDependencies,
) {
    // Lives as long as the process, for state the whole app shares
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Tor and the HTTP proxy, read right at app start; every request waits for them. */
    private val networkSettingsRepository =
        NetworkSettingsRepository(platform.settingsStore, appScope)

    /** Holds requests into the local network while the user is asked to allow them. */
    internal val localNetworkGate: LocalNetworkGate? =
        platform.localNetworkPermission?.let(::LocalNetworkGate)

    /** The client certificate and the trusted servers, only where the app may decide them. */
    private val certificateRepository = CertificateRepository(platform.settingsStore, appScope)

    /** Whether the chosen client certificate is missing here, e.g. after moving to a new phone. */
    private val clientCertificateCheck =
        ClientCertificateCheck(certificateRepository, platform.isClientKeyAvailable, appScope)

    /** How the user arranged the start screen, read at app start for its first frame. */
    private val startLayoutRepository = StartLayoutRepository(platform.settingsStore, appScope)

    /** How lists and their details share the window, kept across starts. */
    internal val paneLayoutRepository = PaneLayoutRepository(platform.settingsStore, appScope)

    internal fun saveListPaneWidth(percent: Int) {
        appScope.launch { paneLayoutRepository.saveListPaneWidth(percent) }
    }

    internal fun saveSplitColumnsWidth(percent: Int) {
        appScope.launch { paneLayoutRepository.saveSplitColumnsWidth(percent) }
    }

    /** How connections differ from the system's, for the Play app, which tells a watch. */
    val certificateSettings: Flow<CertificateSettings>
        get() = certificateRepository.settings.filterNotNull()

    /** Asks about a server's certificate during a login, see [CertificatePrompt]. */
    internal val certificateGate: CertificateTrustGate? =
        CertificateTrustGate(certificateRepository).takeIf { areCertificatesSupported }

    private val tlsOptions = TlsOptions(
        clientKeys = platform.clientKeys,
        settings = { certificateRepository.settings.value },
        awaitSettings = { certificateRepository.awaitSettings() },
    )

    private val httpClient by lazy {
        val client = createGrocyHttpClient(
            localNetwork = localNetworkGate,
            tls = tlsOptions,
            proxy = { networkSettingsRepository.proxy() },
            loadingTimeoutMillis = { networkSettingsRepository.loadingTimeoutMillis },
        )
        appScope.launch {
            certificateRepository.settings.filterNotNull().drop(1).collect {
                tlsOptions.notifyChanged()
            }
        }
        client
    }

    // Told by every request when the proxy of a browser login asks for a new one
    private val proxyLoginRequests = ProxyLoginRequests()

    private val grocyApi by lazy { GrocyApi(httpClient, proxyLogins = proxyLoginRequests) }

    /** A new browser login when the proxy's last one expired, asked for over every screen. */
    internal val proxyLoginRenewal by lazy {
        ProxyLoginRenewal(authRepository, proxyLoginRequests)
    }

    /** How the browser of a login on a proxy reaches the server like the app's requests. */
    internal fun browserLoginNetwork(): BrowserLoginNetwork = BrowserLoginNetwork(
        proxy = networkSettingsRepository.proxyInProcess,
        trusted = certificateRepository.settings.value?.trusted.orEmpty(),
        clientAlias = certificateRepository.settings.value?.clientAlias,
    )

    /** The server logged in to, for the Play app, which hands it to a paired watch. */
    val connection: Flow<ServerConnection?>
        get() = platform.credentialStore.connection

    /** Where the login is kept, for the Play app, which carries it to a new device. */
    val credentialStore: CredentialStore
        get() = platform.credentialStore

    internal val authRepository by lazy {
        AuthRepository(
            credentialStore = platform.credentialStore,
            grocyApi = grocyApi,
            certificateGate = certificateGate,
        ) { masterDataRepository.clear() }
    }

    /** Whether the server changed since a download, for every repository. */
    private val serverChanges by lazy { ServerChanges(grocyApi, platform.database) }

    private val masterDataRepository by lazy {
        MasterDataRepository(
            api = grocyApi,
            database = platform.database,
            connection = { platform.credentialStore.connection.first() },
            changes = serverChanges,
        )
    }

    private val stockRepository by lazy {
        StockRepository(
            api = grocyApi,
            database = platform.database,
            connection = { platform.credentialStore.connection.first() },
            changes = serverChanges,
            withShoppingLists = { masterDataRepository.serverConfig.first().shoppingList },
        )
    }

    /** Shopping lists, whose items can be checked off offline. */
    internal val shoppingListRepository by lazy {
        ShoppingListRepository(
            api = grocyApi,
            database = platform.database,
            scope = appScope,
            connection = { platform.credentialStore.connection.first() },
            networkAvailable = platform.networkAvailable,
            changes = serverChanges,
        )
    }

    /** Recipes and what the server computes for them. */
    private val recipesRepository by lazy {
        RecipesRepository(
            api = grocyApi,
            database = platform.database,
            connection = { platform.credentialStore.connection.first() },
            changes = serverChanges,
        )
    }

    /** Grocy's meal plan, its sections and what the server computes for it. */
    private val mealPlanRepository by lazy {
        MealPlanRepository(
            api = grocyApi,
            database = platform.database,
            scope = appScope,
            connection = { platform.credentialStore.connection.first() },
            recipes = recipesRepository,
            networkAvailable = platform.networkAvailable,
            changes = serverChanges,
        )
    }

    /** Grocy's batteries, what the server computes for them and their journal. */
    private val batteriesRepository by lazy {
        BatteriesRepository(
            api = grocyApi,
            database = platform.database,
            scope = appScope,
            connection = { platform.credentialStore.connection.first() },
            networkAvailable = platform.networkAvailable,
            changes = serverChanges,
        )
    }

    /**
     * What assistants like Gemini can do through the Play app's AppFunctions, with the units
     * named in [language].
     */
    fun assistantActions(language: () -> String): AssistantActions = AssistantActions(
        masterData = masterDataRepository,
        stock = stockRepository,
        shopping = shoppingListRepository,
        chores = choresRepository,
        tasks = tasksRepository,
        batteries = batteriesRepository,
        isLoggedIn = { platform.credentialStore.connection.first() != null },
        language = language,
    )

    /** Executions tracked offline that someone else tracked meanwhile, until the user saw it. */
    internal val discardedExecutionsRepository by lazy {
        DiscardedExecutionsRepository(platform.database)
    }

    /** Grocy's equipment; its files are downloaded when shown. */
    private val equipmentRepository by lazy {
        EquipmentRepository(
            api = grocyApi,
            database = platform.database,
            connection = { platform.credentialStore.connection.first() },
            changes = serverChanges,
        )
    }

    /** Grocy's calendar, made of what the other repositories stored. */
    private val calendarRepository by lazy {
        CalendarRepository(
            api = grocyApi,
            connection = { platform.credentialStore.connection.first() },
            masterData = masterDataRepository,
            stock = stockRepository,
            chores = choresRepository,
            tasks = tasksRepository,
            batteries = batteriesRepository,
            recipes = recipesRepository,
            mealPlan = mealPlanRepository,
        )
    }

    /** Grocy's tasks, also the done ones. */
    private val tasksRepository by lazy {
        TasksRepository(
            api = grocyApi,
            database = platform.database,
            scope = appScope,
            connection = { platform.credentialStore.connection.first() },
            networkAvailable = platform.networkAvailable,
            changes = serverChanges,
        )
    }

    /** Grocy's chores, what the server computes for them and their journal. */
    private val choresRepository by lazy {
        ChoresRepository(
            api = grocyApi,
            database = platform.database,
            scope = appScope,
            connection = { platform.credentialStore.connection.first() },
            networkAvailable = platform.networkAvailable,
            changes = serverChanges,
        )
    }

    /** The logged in server and its version, read right at app start. */
    internal val serverRepository = ServerRepository(
        connection = platform.credentialStore.connection,
        masterDataRepository = masterDataRepository,
        grocyReleases = GitHubReleases(httpClient, GROCY_GITHUB_REPOSITORY),
        scope = appScope,
        sessions = platform.credentialStore.sessions,
    )

    internal val unlockRepository by lazy {
        UnlockRepository(platform.unlockChecker, platform.settingsStore, appScope)
    }

    private val scannerRepository by lazy {
        ScannerRepository(
            settingsStore = platform.settingsStore,
            unlockRepository = unlockRepository,
            availableEngines = platform.barcodeDecoders.keys,
            scope = appScope,
            canReadText = platform.textRecognizer != null,
            supportsHardwareScanners = supportsHardwareScanners,
        )
    }

    private val gitHubReleases by lazy { GitHubReleases(httpClient, GITHUB_REPOSITORY) }

    internal val updateRepository by lazy {
        UpdateRepository(platform.createAppUpdater(gitHubReleases))
    }

    /** The language of the app, which the Android activity applies before Android 13. */
    internal val appLanguageStore: AppLanguageStore
        get() = platform.appLanguageStore

    /** How the app looks, from the general settings; read right at app start. */
    internal val appearanceRepository = AppearanceRepository(platform.settingsStore, appScope)

    private val stockOverviewOptionsRepository =
        StockOverviewOptionsRepository(platform.settingsStore, appScope)

    private val shoppingListOptionsRepository =
        ShoppingListOptionsRepository(platform.settingsStore, appScope)

    private val shoppingModeSettingsRepository =
        ShoppingModeSettingsRepository(platform.settingsStore, appScope)

    /** Product databases and date input; read right at app start, date fields show it. */
    internal val behaviorSettingsRepository =
        BehaviorSettingsRepository(platform.settingsStore, appScope)

    // Names the app to the product databases and recipe sites it asks
    private val externalUserAgent: String
        get() = "GrocyKMP/${platform.versionName} (https://github.com/$GITHUB_REPOSITORY)"

    private val productFactsRepository by lazy {
        ProductFactsRepository(
            api = ProductFactsApi(
                httpClient = httpClient,
                userAgent = externalUserAgent,
            ),
            brandInName = {
                behaviorSettingsRepository.settings.value?.brandInProductName == true
            },
            enabledSources = {
                behaviorSettingsRepository.settings.value?.productFactsSources.orEmpty()
            },
        )
    }

    private val scannerFormsRepository = ScannerFormsRepository(platform.settingsStore, appScope)

    private val recipesOptionsRepository =
        RecipesOptionsRepository(platform.settingsStore, appScope)

    private val batteriesOverviewOptionsRepository =
        BatteriesOverviewOptionsRepository(platform.settingsStore, appScope)

    private val batteriesJournalOptionsRepository =
        BatteriesJournalOptionsRepository(platform.settingsStore, appScope)

    private val calendarOptionsRepository =
        CalendarOptionsRepository(platform.settingsStore, appScope)

    private val equipmentOptionsRepository =
        EquipmentOptionsRepository(platform.settingsStore, appScope)

    private val tasksOverviewOptionsRepository =
        TasksOverviewOptionsRepository(platform.settingsStore, appScope)

    private val choresOverviewOptionsRepository =
        ChoresOverviewOptionsRepository(platform.settingsStore, appScope)

    private val choresJournalOptionsRepository =
        ChoresJournalOptionsRepository(platform.settingsStore, appScope)

    /** The daily notifications; the alarm and the app starting check what is due. */
    private val notificationRepository: NotificationRepository by lazy {
        NotificationRepository(
            settingsStore = platform.settingsStore,
            connection = platform.credentialStore.connection,
            serverConfig = masterDataRepository.serverConfig,
            dataSource = RepositoryNotificationDataSource(
                masterData = masterDataRepository,
                stock = stockRepository,
                chores = choresRepository,
                tasks = tasksRepository,
                batteries = batteriesRepository,
                recipes = recipesRepository,
                mealPlan = mealPlanRepository,
                timeout = NOTIFICATION_REFRESH_TIMEOUT,
            ),
            notifier = platform.notifier,
            alarm = platform.createNotificationAlarm(appScope) {
                notificationRepository.check()
            },
            scope = appScope,
        )
    }

    /** What others do on the shopping lists; WorkManager or the open page asks it to look. */
    private val shoppingListNotifications: ShoppingListNotificationRepository by lazy {
        ShoppingListNotificationRepository(
            settingsStore = platform.settingsStore,
            connection = platform.credentialStore.connection,
            serverConfig = masterDataRepository.serverConfig,
            api = grocyApi,
            shopping = shoppingListRepository,
            masterData = masterDataRepository,
            notifier = platform.notifier,
            poller = platform.createShoppingListPoller(appScope) {
                shoppingListNotifications.check()
            },
            scope = appScope,
        )
    }

    /** Looks whether others changed a shopping list, see [ShoppingListNotificationRepository]. */
    internal suspend fun checkShoppingListChanges() = shoppingListNotifications.check()

    /** What the alarm of the system runs; [onFinished] once the app may go back to sleep. */
    internal fun checkNotifications(onFinished: () -> Unit) {
        appScope.launch {
            try {
                notificationRepository.check()
            } finally {
                onFinished()
            }
        }
    }

    /** Decoders of the engine that scans right now, provided to every scanner by GrocyApp. */
    internal val barcodeDecoderFactory: Flow<BarcodeDecoderFactory> by lazy {
        scannerRepository.activeEngine.filterNotNull().map {
            platform.barcodeDecoders[it] ?: BarcodeDecoderFactory.Zxing
        }
    }

    /** Whether due date fields offer their scanner, read at app start. */
    internal val scansDueDates: StateFlow<Boolean> by lazy { scannerRepository.scansDueDates }

    internal val scannerOptions: StateFlow<ScannerOptions?> by lazy { scannerRepository.options }

    /** Keeps the kind of camera switched to in a scanner for the next scanner. */
    internal fun chooseScannerCamera(camera: CameraLens) {
        appScope.launch { scannerRepository.updateOptions { it.withCamera(camera) } }
    }

    /** Codes of a hardware scanner, provided to every scanner field by GrocyApp. */
    internal val externalScanner: ExternalScanner by lazy { ExternalScanner() }

    /** Whether due date fields offer the unlock app instead, read at app start. */
    internal val offersDueDateUnlock: StateFlow<Boolean> by lazy {
        scannerRepository.offersDueDateUnlock
    }

    /** Reads due dates where [scansDueDates], provided to every date scanner by GrocyApp. */
    internal val textRecognizer: TextRecognizerFactory? = platform.textRecognizer

    internal val loginDependencies: LoginDependencies = object : LoginDependencies {
        override val authRepository: AuthRepository
            get() = this@AppGraph.authRepository
    }

    /** Everything done offline that waits to be sent, for its page and the entries to it. */
    internal val pendingRepository by lazy {
        PendingRepository(
            scope = appScope,
            shoppingLists = shoppingListRepository,
            tasks = tasksRepository,
            mealPlan = mealPlanRepository,
            recipes = recipesRepository,
            chores = choresRepository,
            batteries = batteriesRepository,
            masterData = masterDataRepository,
            discardedExecutions = discardedExecutionsRepository,
        )
    }

    /** Backups another app opened with this one, until the window's backup page takes them. */
    internal val openedFiles = OpenedFiles()

    internal val settingsDependencies: SettingsDependencies = object : SettingsDependencies {
        override val openedFiles: OpenedFiles
            get() = this@AppGraph.openedFiles
        override val pendingRepository: PendingRepository
            get() = this@AppGraph.pendingRepository
        override val startLayoutRepository: StartLayoutRepository
            get() = this@AppGraph.startLayoutRepository
        override val settingsStore: SettingsStore
            get() = platform.settingsStore
        override val appearanceRepository: AppearanceRepository
            get() = this@AppGraph.appearanceRepository
        override val appLanguageStore: AppLanguageStore
            get() = platform.appLanguageStore
        override val unlockRepository: UnlockRepository
            get() = this@AppGraph.unlockRepository
        override val scannerRepository: ScannerRepository
            get() = this@AppGraph.scannerRepository
        override val logReader: LogReader
            get() = platform.logReader
        override val serverRepository: ServerRepository
            get() = this@AppGraph.serverRepository
        override val certificateRepository: CertificateRepository
            get() = this@AppGraph.certificateRepository
        override val authRepository: AuthRepository
            get() = this@AppGraph.authRepository
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val behaviorSettings: BehaviorSettingsRepository
            get() = behaviorSettingsRepository
        override val maxLauncherShortcuts: Int
            get() = platform.maxLauncherShortcuts

        override val shoppingModeSettings: ShoppingModeSettingsRepository
            get() = shoppingModeSettingsRepository
        override val notificationRepository: NotificationRepository
            get() = this@AppGraph.notificationRepository
        override val shoppingListNotifications: ShoppingListNotificationRepository
            get() = this@AppGraph.shoppingListNotifications

        override fun restartApp() = platform.restartApp()

        override val networkSettings: NetworkSettingsRepository
            get() = this@AppGraph.networkSettingsRepository
    }

    internal val startDependencies: StartDependencies = object : StartDependencies {
        override val behaviorSettings: BehaviorSettingsRepository
            get() = behaviorSettingsRepository
        override val pendingRepository: PendingRepository
            get() = this@AppGraph.pendingRepository
        override val startLayoutRepository: StartLayoutRepository
            get() = this@AppGraph.startLayoutRepository
        override val authRepository: AuthRepository
            get() = this@AppGraph.authRepository
        override val calendarRepository: CalendarRepository
            get() = this@AppGraph.calendarRepository
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val recipesRepository: RecipesRepository
            get() = this@AppGraph.recipesRepository
        override val mealPlanRepository: MealPlanRepository
            get() = this@AppGraph.mealPlanRepository
        override val choresRepository: ChoresRepository
            get() = this@AppGraph.choresRepository
        override val tasksRepository: TasksRepository
            get() = this@AppGraph.tasksRepository
        override val batteriesRepository: BatteriesRepository
            get() = this@AppGraph.batteriesRepository
        override val equipmentRepository: EquipmentRepository
            get() = this@AppGraph.equipmentRepository
        override val stockRepository: StockRepository
            get() = this@AppGraph.stockRepository
        override val shoppingListRepository: ShoppingListRepository
            get() = this@AppGraph.shoppingListRepository
        override val serverConfig: StateFlow<ServerConfig?>
            get() = serverRepository.serverConfig
        override val server: StateFlow<ServerState?>
            get() = serverRepository.server
        override val calendarOptions: CalendarOptionsRepository
            get() = calendarOptionsRepository
        override val clientCertificateCheck: ClientCertificateCheck
            get() = this@AppGraph.clientCertificateCheck
    }

    internal val masterDataDependencies: MasterDataDependencies = object : MasterDataDependencies {
        override val productFactsRepository: ProductFactsRepository
            get() = this@AppGraph.productFactsRepository

        override val scannerForms: ScannerFormsRepository
            get() = scannerFormsRepository
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val stockRepository: StockRepository
            get() = this@AppGraph.stockRepository
        override val serverConfig: StateFlow<ServerConfig?>
            get() = serverRepository.serverConfig
        override val shoppingListRepository: ShoppingListRepository
            get() = this@AppGraph.shoppingListRepository
    }

    internal val shoppingListDependencies: ShoppingListDependencies =
        object : ShoppingListDependencies {
            override val scannerForms: ScannerFormsRepository
                get() = scannerFormsRepository
            override val masterDataRepository: MasterDataRepository
                get() = this@AppGraph.masterDataRepository
            override val stockRepository: StockRepository
                get() = this@AppGraph.stockRepository
            override val shoppingListRepository: ShoppingListRepository
                get() = this@AppGraph.shoppingListRepository
            override val shoppingListOptions: ShoppingListOptionsRepository
                get() = shoppingListOptionsRepository
            override val shoppingModeSettings: ShoppingModeSettingsRepository
                get() = shoppingModeSettingsRepository
        }

    internal val stockDependencies: StockDependencies = object : StockDependencies {
        override val behaviorSettings: BehaviorSettingsRepository
            get() = behaviorSettingsRepository

        override val scannerForms: ScannerFormsRepository
            get() = scannerFormsRepository
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val stockRepository: StockRepository
            get() = this@AppGraph.stockRepository
        override val stockOverviewOptions: StockOverviewOptionsRepository
            get() = stockOverviewOptionsRepository
        override val shoppingListRepository: ShoppingListRepository
            get() = this@AppGraph.shoppingListRepository
    }

    internal val recipesDependencies: RecipesDependencies = object : RecipesDependencies {
        override val recipeImport: RecipeImportApi? by lazy {
            RecipeImportApi(httpClient, externalUserAgent).takeIf { isRecipeImportSupported }
        }
        override val scannerForms: ScannerFormsRepository
            get() = scannerFormsRepository
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val recipesRepository: RecipesRepository
            get() = this@AppGraph.recipesRepository
        override val stockRepository: StockRepository
            get() = this@AppGraph.stockRepository
        override val shoppingListRepository: ShoppingListRepository
            get() = this@AppGraph.shoppingListRepository
        override val recipesOptions: RecipesOptionsRepository
            get() = recipesOptionsRepository
        override val mealPlanRepository: MealPlanRepository
            get() = this@AppGraph.mealPlanRepository
    }

    internal val batteriesDependencies: BatteriesDependencies = object : BatteriesDependencies {
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val batteriesRepository: BatteriesRepository
            get() = this@AppGraph.batteriesRepository
        override val batteriesOverviewOptions: BatteriesOverviewOptionsRepository
            get() = batteriesOverviewOptionsRepository
        override val batteriesJournalOptions: BatteriesJournalOptionsRepository
            get() = batteriesJournalOptionsRepository
        override val scannerForms: ScannerFormsRepository
            get() = scannerFormsRepository
    }

    internal val equipmentDependencies: EquipmentDependencies = object : EquipmentDependencies {
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val equipmentRepository: EquipmentRepository
            get() = this@AppGraph.equipmentRepository
        override val equipmentOptions: EquipmentOptionsRepository
            get() = equipmentOptionsRepository
    }

    internal val calendarDependencies: CalendarDependencies = object : CalendarDependencies {
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val calendarRepository: CalendarRepository
            get() = this@AppGraph.calendarRepository
        override val calendarOptions: CalendarOptionsRepository
            get() = calendarOptionsRepository
        override val stockRepository: StockRepository
            get() = this@AppGraph.stockRepository
        override val shoppingListRepository: ShoppingListRepository
            get() = this@AppGraph.shoppingListRepository
    }

    internal val tasksDependencies: TasksDependencies = object : TasksDependencies {
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val tasksRepository: TasksRepository
            get() = this@AppGraph.tasksRepository
        override val tasksOverviewOptions: TasksOverviewOptionsRepository
            get() = tasksOverviewOptionsRepository
    }

    internal val choresDependencies: ChoresDependencies = object : ChoresDependencies {
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val choresRepository: ChoresRepository
            get() = this@AppGraph.choresRepository
        override val choresOverviewOptions: ChoresOverviewOptionsRepository
            get() = choresOverviewOptionsRepository
        override val choresJournalOptions: ChoresJournalOptionsRepository
            get() = choresJournalOptionsRepository
        override val scannerForms: ScannerFormsRepository
            get() = scannerFormsRepository
    }

    /** What the home screen widgets show and change. */
    internal val widgetDependencies: WidgetDependencies = object : WidgetDependencies {
        override val shoppingListRepository: ShoppingListRepository
            get() = this@AppGraph.shoppingListRepository
        override val widgetDataRefresher: WidgetDataRefresher by lazy {
            WidgetDataRefresher(
                api = grocyApi,
                connection = { platform.credentialStore.connection.first() },
                masterData = masterDataRepository,
                calendar = calendarRepository,
                shoppingLists = this@AppGraph.shoppingListRepository,
            )
        }
        override val connection: Flow<ServerConnection?>
            get() = platform.credentialStore.connection
        override val appearance: Flow<AppearanceSettings>
            get() = platform.settingsStore.appearance
        override val masterDataRepository: MasterDataRepository
            get() = this@AppGraph.masterDataRepository
        override val tasksRepository: TasksRepository
            get() = this@AppGraph.tasksRepository
        override val calendarRepository: CalendarRepository
            get() = this@AppGraph.calendarRepository
    }

    init {
        // What was done offline when the app was last used; creating the repositories also
        // makes them send it whenever the device gets a network
        shoppingListRepository.sendPendingInBackground()
        tasksRepository.sendPendingInBackground()
        mealPlanRepository.sendPendingInBackground()
        choresRepository.sendPendingInBackground()
        batteriesRepository.sendPendingInBackground()
        // Catches up what was missed while the app could not run and keeps the alarm set
        notificationRepository.start()
        shoppingListNotifications.start()
        platform.startWidgetUpdates(widgetDependencies, appScope)
        val shortcuts = combine(
            platform.credentialStore.connection,
            masterDataRepository.serverConfig,
            behaviorSettingsRepository.settings.filterNotNull(),
        ) { connection, config, behavior ->
            launcherShortcutsOf(
                isLoggedIn = connection != null,
                config = config,
                chosen = behavior.launcherShortcuts,
            )
        }
        platform.startLauncherShortcuts(shortcuts.distinctUntilChanged(), appScope)
        // Orbot starts Tor by itself if the user allows it there, else requests fail until then
        appScope.launch {
            if (networkSettingsRepository.proxy() == NetworkProxy.Tor) platform.requestTorStart()
        }
    }

    internal val aboutDependencies: AboutDependencies = object : AboutDependencies {
        override val unlockRepository: UnlockRepository
            get() = this@AppGraph.unlockRepository
        override val updateRepository: UpdateRepository
            get() = this@AppGraph.updateRepository
        override val versionName: String
            get() = platform.versionName
    }
}

/** Android keeps the app running for about this long after an alarm without trouble. */
private val NOTIFICATION_REFRESH_TIMEOUT = 20.seconds

/** Where the app's releases are published, also for update checks outside Google Play. */
private const val GITHUB_REPOSITORY = "patzly/grocy-kmp"

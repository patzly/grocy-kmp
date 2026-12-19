package com.patrickzedler.grocy.apps.wear

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.util.Log
import androidx.glance.wear.GlanceWearWidget
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.data.auth.AuthState
import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.credentials.AndroidCredentialStore
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.data.settings.AndroidSettingsStore
import com.patrickzedler.grocy.core.data.settings.CertificateRepository
import com.patrickzedler.grocy.core.data.settings.CertificateTrustGate
import com.patrickzedler.grocy.core.data.settings.ShoppingListOptionsRepository
import com.patrickzedler.grocy.core.data.settings.ShoppingModeSettingsRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.sync.DiscardedExecutionsRepository
import com.patrickzedler.grocy.core.data.sync.PendingRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.database.createGrocyDatabase
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.LocalNetworkGate
import com.patrickzedler.grocy.core.network.TlsOptions
import com.patrickzedler.grocy.core.network.createGrocyHttpClient
import com.patrickzedler.grocy.core.wear.DataLayerPhoneLink
import com.patrickzedler.grocy.core.wear.PhoneLoginMarker
import com.patrickzedler.grocy.core.wear.WearAreaWidget
import com.patrickzedler.grocy.core.wear.WearAreaWidgets
import com.patrickzedler.grocy.core.wear.WearBatteries
import com.patrickzedler.grocy.core.wear.WearChores
import com.patrickzedler.grocy.core.wear.WearComplication
import com.patrickzedler.grocy.core.wear.WearComplicationState
import com.patrickzedler.grocy.core.wear.WearComplications
import com.patrickzedler.grocy.core.wear.WearConnectionSync
import com.patrickzedler.grocy.core.wear.WearDueProducts
import com.patrickzedler.grocy.core.wear.WearHome
import com.patrickzedler.grocy.core.wear.WearMealPlan
import com.patrickzedler.grocy.core.wear.WearShoppingAdd
import com.patrickzedler.grocy.core.wear.WearShoppingList
import com.patrickzedler.grocy.core.wear.WearTasks
import com.patrickzedler.grocy.core.wear.WearWidgetState
import com.patrickzedler.grocy.core.wear.WearWidgetSummary
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Manual dependency injection of the watch app, created once per process. */
class WearGraph(context: Context) {
    private val appContext = context.applicationContext

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Holds requests into the local network while Android asks the user (Android 17). */
    val localNetworkGate: LocalNetworkGate? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            LocalNetworkGate {
                appContext.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) ==
                    PackageManager.PERMISSION_GRANTED
            }
        } else {
            null
        }

    private val settingsStore = AndroidSettingsStore(appContext)

    /** Only trusted servers: a watch cannot pick client certificates, see docs/features/wear.md. */
    private val certificates = CertificateRepository(settingsStore, scope)

    private val tlsOptions = TlsOptions(
        clientKeys = null,
        settings = { certificates.settings.value },
        awaitSettings = { certificates.awaitSettings() },
    )

    private val api = GrocyApi(createGrocyHttpClient(localNetworkGate, tlsOptions))

    /** Asks about a server's certificate when a login was entered on the watch itself. */
    val certificateGate = CertificateTrustGate(certificates)

    private val credentialStore = AndroidCredentialStore(appContext)

    private val database = createGrocyDatabase(appContext)

    private val connection: suspend () -> ServerConnection? = { credentialStore.connection.first() }

    val masterData = MasterDataRepository(
        api = api,
        database = database,
        connection = connection,
    )

    val shopping = ShoppingListRepository(
        api = api,
        database = database,
        scope = scope,
        connection = connection,
        networkAvailable = networkAvailable(),
    )

    private val choresRepository = ChoresRepository(
        api = api,
        database = database,
        scope = scope,
        connection = connection,
        networkAvailable = networkAvailable(),
    )

    private val tasksRepository = TasksRepository(
        api = api,
        database = database,
        scope = scope,
        connection = connection,
        networkAvailable = networkAvailable(),
    )

    private val batteriesRepository = BatteriesRepository(
        api = api,
        database = database,
        scope = scope,
        connection = connection,
        networkAvailable = networkAvailable(),
    )

    private val recipes = RecipesRepository(api, database, connection)

    private val mealPlan = MealPlanRepository(
        api = api,
        database = database,
        scope = scope,
        connection = connection,
        recipes = recipes,
        networkAvailable = networkAvailable(),
    )

    private val stock = StockRepository(api, database, connection)

    val auth = AuthRepository(
        credentialStore = credentialStore,
        grocyApi = api,
        keepsSessions = false,
        certificateGate = certificateGate,
    ) { masterData.clear() }

    val shoppingList = WearShoppingList(
        shopping = shopping,
        masterData = masterData,
        options = ShoppingListOptionsRepository(settingsStore, scope),
        modeSettings = ShoppingModeSettingsRepository(settingsStore, scope),
        language = Locale.getDefault().language,
    )

    /** Adds what was said or typed to the shown shopping list. */
    val shoppingAdd = WearShoppingAdd(
        shopping = shopping,
        masterData = masterData,
        shoppingList = shoppingList,
        language = Locale.getDefault().language,
    )

    /** The start page with what each area counts. */
    val home = WearHome(
        shoppingList = shoppingList,
        masterData = masterData,
        chores = choresRepository,
        tasks = tasksRepository,
        stock = stock,
        mealPlan = mealPlan,
        batteries = batteriesRepository,
    )

    /** The chores' list and detail pages. */
    val chores = WearChores(choresRepository, masterData)

    /** The tasks' list and detail pages. */
    val tasks = WearTasks(tasksRepository, masterData)

    /** The due products' list and detail pages. */
    val dueProducts = WearDueProducts(
        stock = stock,
        masterData = masterData,
        language = Locale.getDefault().language,
    )

    /** Today's and tomorrow's meal plan with its recipes. */
    val mealPlanPages = WearMealPlan(
        mealPlan = mealPlan,
        recipes = recipes,
        masterData = masterData,
        language = Locale.getDefault().language,
    )

    /** The batteries' list and detail pages. */
    val batteries = WearBatteries(batteriesRepository, masterData)

    /** The widgets of the areas besides the shopping list's. */
    val widgets = WearAreaWidgets(
        home = home,
        chores = chores,
        tasks = tasks,
        batteries = batteries,
        dueProducts = dueProducts,
        mealPlan = mealPlanPages,
    )

    /** What [widget] shows, logged out while nobody is. */
    fun widgetState(widget: WearAreaWidget): Flow<WearWidgetState> =
        combine(auth.authState, widgets.state(widget)) { auth, state ->
            if (auth is AuthState.LoggedIn) state else WearWidgetState.LoggedOut
        }.distinctUntilChanged()

    /** The numbers for the watch face. */
    val complications = WearComplications(home, shoppingList, widgets)

    /** What [complication] shows, logged out while nobody is. */
    fun complicationState(complication: WearComplication): Flow<WearComplicationState> =
        combine(auth.authState, complications.state(complication)) { auth, state ->
            if (auth is AuthState.LoggedIn) state else WearComplicationState.LoggedOut
        }.distinctUntilChanged()

    /** Everything done offline that waits to be sent, like the phone's page of it. */
    val pending = PendingRepository(
        scope = scope,
        shoppingLists = shopping,
        tasks = tasksRepository,
        mealPlan = mealPlan,
        recipes = recipes,
        chores = choresRepository,
        batteries = batteriesRepository,
        masterData = masterData,
        discardedExecutions = DiscardedExecutionsRepository(database),
    )

    /** What the widget shows, null while nobody is logged in. */
    val widgetSummary: Flow<WearWidgetSummary?> =
        combine(auth.authState, shoppingList.widgetSummary) { auth, summary ->
            summary.takeIf { auth is AuthState.LoggedIn }
        }.distinctUntilChanged()

    val sync = WearConnectionSync(
        credentialStore = credentialStore,
        auth = auth,
        marker = SharedPreferencesMarker(appContext),
        setTrusted = certificates::setTrusted,
        setPostQuantum = certificates::setPostQuantum,
    )

    val phone = DataLayerPhoneLink(appContext)

    /** For work that must outlive a service, which ends as soon as its callback returns. */
    val appScope: CoroutineScope
        get() = scope

    // The default network of the watch: its own or the phone's over Bluetooth
    private fun networkAvailable(): Flow<Unit> = callbackFlow {
        val manager = appContext.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(Unit)
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }

    init {
        // What was done offline when the app last ran; afterwards whenever a network comes
        shopping.sendPendingInBackground()
        tasksRepository.sendPendingInBackground()
        mealPlan.sendPendingInBackground()
        choresRepository.sendPendingInBackground()
        batteriesRepository.sendPendingInBackground()
        // Should the process end first, the system sends it once there is a network
        scope.launch {
            pending.overview.map(::needsSend).distinctUntilChanged().collect { waits ->
                if (waits) WearPendingWorker.enqueue(appContext)
            }
        }
        // Connections that exist were made with the former certificates
        scope.launch {
            certificates.settings.filterNotNull().drop(1).collect { tlsOptions.notifyChanged() }
        }
        val listPreferences = appContext.getSharedPreferences("wear_list", Context.MODE_PRIVATE)
        // Kept across processes, so the widget and a new start show the list chosen last
        if (listPreferences.contains(KEY_LIST)) {
            shopping.selectList(listPreferences.getInt(KEY_LIST, 0))
        }
        scope.launch {
            shopping.selectedListId.filterNotNull().collect {
                listPreferences.edit().putInt(KEY_LIST, it).apply()
            }
        }
        // The widgets ask for themselves only rarely, a change should show up right away
        scope.launch {
            val widget = ShoppingListWidget()
            widgetSummary.drop(1).collect { widget.pushUpdate(appContext) }
        }
        WearAreaWidget.entries.forEach { area ->
            scope.launch {
                val widget = area.glanceWidget()
                widgetState(area).drop(1).collect { widget.pushUpdate(appContext) }
            }
        }
        // Watch faces ask only every half hour, a changed number should show up right away
        WearComplication.entries.forEach { complication ->
            scope.launch {
                val requester = ComplicationDataSourceUpdateRequester.create(
                    appContext,
                    ComponentName(appContext, complication.serviceClass()),
                )
                complicationState(complication).drop(1).collect { requester.requestUpdateAll() }
            }
        }
    }

    private class SharedPreferencesMarker(context: Context) : PhoneLoginMarker {
        private val preferences = context.getSharedPreferences("wear_login", Context.MODE_PRIVATE)

        override suspend fun isFromPhone(): Boolean = preferences.getBoolean(KEY, false)

        override suspend fun setFromPhone(fromPhone: Boolean) {
            preferences.edit().putBoolean(KEY, fromPhone).apply()
        }

        private companion object {
            const val KEY = "from_phone"
        }
    }

    private companion object {
        const val KEY_LIST = "list_id"
    }
}

/**
 * Asks the system to show this widget's new content. A failed update leaves the old content until
 * the next change or the system's own request, it must not end the collecting of changes.
 */
private suspend fun GlanceWearWidget.pushUpdate(context: Context) {
    try {
        triggerUpdateAll(context)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("WearGraph", "Widget update failed: ${e.javaClass.simpleName}")
    }
}

package com.patrickzedler.grocy.apps.shared.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.patrickzedler.grocy.apps.shared.AndroidAppLanguageStore
import com.patrickzedler.grocy.apps.shared.AppGraphOwner
import com.patrickzedler.grocy.apps.shared.WidgetDependencies
import com.patrickzedler.grocy.apps.shared.utcMillisOfLocal
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.User
import com.patrickzedler.grocy.core.model.calendar.CalendarEvent
import com.patrickzedler.grocy.core.model.masterdata.TaskCategory
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.model.text.regionalDateLocale
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.network.GrocyApiException
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** State of the widgets the whole process shares. */
internal object WidgetState {
    /** The day the widgets show as today, moved on by [WidgetDayReceiver] at midnight. */
    val today = MutableStateFlow(todayEpochDay())

    /** Whether any widget is on a home screen; nothing runs for them without one. */
    val hasWidgets = MutableStateFlow(false)

    /** How the last download went, stored so a new process still shows a failure. */
    val sync = MutableStateFlow(WidgetSync.OK)

    /** Whether a refresh the user asked for runs. */
    val isRefreshing = MutableStateFlow(false)

    /** Reads [sync] as the last run stored it. */
    fun loadSync(context: Context) {
        sync.value = widgetSyncOf(preferences(context).getString(SYNC, null))
    }

    /** Keeps [result] for the widgets; returns whether it changed what they show. */
    fun storeSync(context: Context, result: WidgetSync): Boolean {
        if (sync.value == result) return false
        preferences(context).edit().putString(SYNC, result.name).apply()
        sync.value = result
        return true
    }
}

private fun preferences(context: Context) =
    context.getSharedPreferences(WIDGET_PREFERENCES, Context.MODE_PRIVATE)

private const val WIDGET_PREFERENCES = "widgets"
private const val SYNC = "sync"

/** What the widgets show, anew whenever any of it changes. */
internal fun widgetDataOf(dependencies: WidgetDependencies): Flow<WidgetData> = combine(
    combine(
        dependencies.connection.map { it != null },
        dependencies.masterDataRepository.serverConfig,
        dependencies.masterDataRepository.userSettings,
        ::Triple,
    ),
    combine(
        dependencies.tasksRepository.tasks,
        dependencies.calendarRepository.events,
        dependencies.masterDataRepository.taskCategories,
        dependencies.masterDataRepository.users,
        ::WidgetTasksAndEvents,
    ),
    combine(
        dependencies.appearance,
        WidgetState.today,
        WidgetState.sync,
        WidgetState.isRefreshing,
        ::WidgetStatus,
    ),
    combine(
        dependencies.shoppingListRepository.lists,
        dependencies.shoppingListRepository.items,
        dependencies.masterDataRepository.products,
        dependencies.masterDataRepository.quantityUnits,
        dependencies.masterDataRepository.resolvedQuantityUnitConversions,
        ::WidgetShopping,
    ),
) { (isLoggedIn, config, settings), tasks, status, shopping ->
    WidgetData(
        isLoggedIn = isLoggedIn,
        config = config,
        settings = settings,
        tasks = tasks.tasks,
        events = tasks.events,
        appearance = status.appearance,
        today = status.today,
        shopping = shopping,
        taskCategories = tasks.categories,
        users = tasks.users,
        sync = status.sync,
        isRefreshing = status.isRefreshing,
    )
}
    .distinctUntilChanged()
    .flowOn(Dispatchers.Default)

private class WidgetStatus(
    val appearance: AppearanceSettings,
    val today: Long,
    val sync: WidgetSync,
    val isRefreshing: Boolean,
)

private class WidgetTasksAndEvents(
    val tasks: List<Task>,
    val events: List<CalendarEvent>,
    val categories: List<TaskCategory>,
    val users: List<User>,
)

/**
 * Keeps the widgets up to date and costs nothing without them: they redraw when what they show
 * changes while the app runs, at midnight (an alarm that does not wake the device, it shows the
 * new day once the screen is on) and after what the server changed, which [WidgetRefreshWorker]
 * checks every half hour while there is a network.
 */
internal object WidgetUpdates {

    private val calendarReceivers = listOf(
        TaskListWidgetReceiver::class.java,
        MonthWidgetReceiver::class.java,
        ScheduleWidgetReceiver::class.java,
    )

    private val receivers = calendarReceivers + ShoppingListWidgetReceiver::class.java

    private val widgets: List<GlanceAppWidget>
        get() = listOf(TaskListWidget(), MonthWidget(), ScheduleWidget(), ShoppingListWidget())

    /** Starts redrawing the widgets on changes while the app runs in [scope]. */
    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    fun start(context: Context, dependencies: WidgetDependencies, scope: CoroutineScope) {
        WidgetState.loadSync(context)
        scope.launch {
            dependencies.appearance.distinctUntilChanged().collect { appearance ->
                publishPreviews(context, appearance)
            }
        }
        scope.launch {
            sync(context)
            redrawAfterLanguageChange(context)
            WidgetState.hasWidgets
                .flatMapLatest { has ->
                    // What they show right now is drawn already
                    if (has) widgetDataOf(dependencies).drop(1) else emptyFlow()
                }
                // Changes come in bursts, e.g. a download that stores several tables
                .debounce(REDRAW_DELAY_MILLIS)
                .collect { updateAll(context) }
        }
    }

    /** Sets up or cancels what keeps them current, by whether any widget is on a home screen. */
    fun sync(context: Context) {
        val has = receivers.any { isPlaced(context, it) }
        WidgetState.hasWidgets.value = has
        val workManager = WorkManager.getInstance(context)
        if (has) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(
                REFRESH_INTERVAL_MINUTES,
                TimeUnit.MINUTES,
            ).setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
            ).build()
            workManager.enqueueUniquePeriodicWork(
                REFRESH_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
            setMidnightAlarm(context)
        } else {
            workManager.cancelUniqueWork(REFRESH_WORK)
            context.getSystemService(AlarmManager::class.java).cancel(midnightIntent(context))
        }
    }

    /**
     * Downloads what the widgets show now, also without news, because the user asked: without a
     * network it fails at once and says so instead of waiting for one.
     */
    fun refreshNow(context: Context) {
        WidgetState.isRefreshing.value = true
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInputData(workDataOf(FORCE to true))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(REFRESH_NOW_WORK, ExistingWorkPolicy.KEEP, request)
    }

    /** Whether a widget that shows tasks or the calendar is on a home screen. */
    fun hasCalendarWidgets(context: Context): Boolean =
        calendarReceivers.any { isPlaced(context, it) }

    /** Whether a shopping list widget is on a home screen. */
    fun hasShoppingListWidgets(context: Context): Boolean =
        isPlaced(context, ShoppingListWidgetReceiver::class.java)

    private fun isPlaced(context: Context, receiver: Class<out GrocyWidgetReceiver>): Boolean =
        AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, receiver))
            .isNotEmpty()

    suspend fun updateAll(context: Context) {
        widgets.forEach { it.updateAll(context) }
    }

    /**
     * A new language or region restarts the app, the widgets keep their texts until they are
     * drawn; the region changes how they write dates.
     */
    private suspend fun redrawAfterLanguageChange(context: Context) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val language = regionalDateLocale().toLanguageTag()
        if (preferences.getString(LANGUAGE, null) == language) return
        preferences.edit().putString(LANGUAGE, language).apply()
        if (WidgetState.hasWidgets.value) updateAll(context)
    }

    /**
     * Android 15's picker shows the widgets themselves with sample data in the app's colors and
     * language. The system limits how often previews may change, so only a new version of the
     * app, language or appearance publishes them again.
     */
    private suspend fun publishPreviews(context: Context, appearance: AppearanceSettings) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        val key = listOf(version, Locale.getDefault().toLanguageTag(), appearance).joinToString()
        if (preferences.getString(PREVIEWS, null) == key) return
        val manager = GlanceAppWidgetManager(context)
        val isPublished = receivers.all { receiver ->
            manager.setWidgetPreviews(receiver.kotlin) ==
                GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
        }
        // Limited, the next start tries again
        if (isPublished) preferences.edit().putString(PREVIEWS, key).apply()
    }

    // Does not wake the device: the new day only matters once someone looks at the screen
    private fun setMidnightAlarm(context: Context) {
        context.getSystemService(AlarmManager::class.java).set(
            AlarmManager.RTC,
            nextMidnightMillis(todayEpochDay(), TimeZone.getDefault()),
            midnightIntent(context),
        )
    }

    private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WidgetDayReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private const val REFRESH_WORK = "widget_refresh"
    private const val REFRESH_NOW_WORK = "widget_refresh_now"
    private const val REFRESH_INTERVAL_MINUTES = 30L
    private const val REDRAW_DELAY_MILLIS = 500L
    private const val PREFERENCES = WIDGET_PREFERENCES
    private const val LANGUAGE = "language"
    private const val PREVIEWS = "previews"
}

/** The instant the day after [today] starts in [zone]. */
internal fun nextMidnightMillis(today: Long, zone: TimeZone): Long =
    utcMillisOfLocal((today + 1) * MILLIS_PER_DAY, zone)

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * Downloads what the widgets show when the server changed something since the last time, so a
 * check without news costs one small request; asked by the user ([FORCE]) in any case. A failure
 * waits for the next run and the widgets say so ([WidgetSync]).
 */
class WidgetRefreshWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val graph = (applicationContext as? AppGraphOwner)?.graph ?: return Result.success()
        val force = inputData.getBoolean(FORCE, false)
        WidgetState.loadSync(applicationContext)
        var redraws = force
        try {
            val result = try {
                val downloaded = graph.widgetDependencies.widgetDataRefresher.refreshIfChanged(
                    today = todayEpochDay(),
                    calendarWidgets = WidgetUpdates.hasCalendarWidgets(applicationContext),
                    shoppingListWidgets = WidgetUpdates.hasShoppingListWidgets(applicationContext),
                    force = force,
                )
                // The app's own redraw may have started after the download stored it
                redraws = redraws || downloaded
                WidgetSync.OK
            } catch (e: GrocyApiException) {
                // The next run tries again, retrying sooner would cost more than it brings
                widgetSyncOf(e)
            }
            if (WidgetState.storeSync(applicationContext, result)) redraws = true
        } catch (e: CancellationException) {
            throw e
        } finally {
            if (force) WidgetState.isRefreshing.value = false
        }
        if (redraws) WidgetUpdates.updateAll(applicationContext)
        return Result.success()
    }
}

/**
 * Moves the widgets to the new day at midnight and sets up what keeps them current again after a
 * restart, an update of the app, a changed time, zone or language of the device.
 */
class WidgetDayReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        AndroidAppLanguageStore.wrap(context)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                WidgetState.today.value = todayEpochDay()
                WidgetUpdates.sync(context)
                if (WidgetState.hasWidgets.value) WidgetUpdates.updateAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/** The base of the widgets' receivers: the first and the last widget start and stop the updates. */
abstract class GrocyWidgetReceiver : GlanceAppWidgetReceiver() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdates.sync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetUpdates.sync(context)
    }
}

/** What a failed download means for the widgets: a rejected login only the app can fix. */
internal fun widgetSyncOf(error: GrocyApiException): WidgetSync = when (error) {
    is GrocyApiException.Unauthorized,
    is GrocyApiException.HomeAssistantTokenRejected,
    is GrocyApiException.HomeAssistantForbidden,
    -> WidgetSync.REJECTED
    else -> WidgetSync.FAILED
}

/** The refresh button of the widgets' title rows and their failure hint. */
class RefreshWidgetsAction : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        WidgetUpdates.refreshNow(context)
    }
}

/** Grocy's "prev" and "next" of the month widget, kept for the rest of the day. */
class MonthStepAction : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val steps = parameters[StepsKey] ?: return
        val today = todayEpochDay()
        updateAppWidgetState(context, glanceId) { state ->
            val offset = shownMonthOffset(state[MonthOffsetKey] ?: 0, state[SteppedOnKey], today)
            state[MonthOffsetKey] = offset + steps
            state[SteppedOnKey] = today
        }
        MonthWidget().update(context, glanceId)
    }
}

internal val StepsKey = ActionParameters.Key<Int>("steps")

/** The input of a [WidgetRefreshWorker] run the user asked for. */
internal const val FORCE = "force"
internal val MonthOffsetKey = intPreferencesKey("month_offset")
internal val SteppedOnKey = longPreferencesKey("stepped_on")

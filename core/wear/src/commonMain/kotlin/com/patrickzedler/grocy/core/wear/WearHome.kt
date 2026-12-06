package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.model.batteries.CurrentBattery
import com.patrickzedler.grocy.core.model.batteries.batteriesSummaryOf
import com.patrickzedler.grocy.core.model.chores.CurrentChore
import com.patrickzedler.grocy.core.model.chores.choresSummaryOf
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.stock.stockSummaryOf
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.model.tasks.tasksSummaryOf
import com.patrickzedler.grocy.core.model.text.grocyDateTimeOf
import com.patrickzedler.grocy.core.model.text.isoDateOf
import com.patrickzedler.grocy.core.model.text.localNowMillis
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/** The areas of the watch app, in the order of its start page. */
enum class WearSection {
    SHOPPING_LIST,
    CHORES,
    TASKS,
    DUE_PRODUCTS,
    MEAL_PLAN,
    BATTERIES,
    ;

    /** The server has the feature, otherwise the area is left out everywhere on the watch. */
    fun isAvailable(config: ServerConfig): Boolean = when (this) {
        SHOPPING_LIST -> config.stock && config.shoppingList
        CHORES -> config.chores
        TASKS -> config.tasks
        DUE_PRODUCTS -> config.stock && config.stockBestBeforeDateTracking
        MEAL_PLAN -> config.recipes && config.recipesMealPlan
        BATTERIES -> config.batteries
    }
}

/** What the button of an area tells about it. */
sealed interface WearSectionStatus {
    /** Nothing was downloaded yet, so a count would claim too much. */
    data object Unknown : WearSectionStatus

    /** The items of the shown shopping list not done yet. */
    data class ToBuy(val count: Int) : WearSectionStatus

    /** Chores, tasks or batteries; [dueSoon] without the ones due today. */
    data class Due(val overdue: Int, val dueToday: Int, val dueSoon: Int) : WearSectionStatus

    /** Products like Grocy's stock overview counts them, by their kind of due date. */
    data class DueProducts(
        val expired: Int,
        val overdue: Int,
        val dueSoon: Int,
    ) : WearSectionStatus

    /** Today's meal plan: what is planned and how much of it is done. */
    data class Planned(val count: Int, val done: Int) : WearSectionStatus
}

/** One button of the start page. */
data class WearHomeSection(val section: WearSection, val status: WearSectionStatus) {
    /** Something is overdue or expired: the button takes the error colors. */
    val isAlert: Boolean
        get() = when (status) {
            is WearSectionStatus.Due -> status.overdue > 0
            is WearSectionStatus.DueProducts -> status.expired > 0 || status.overdue > 0
            else -> false
        }
}

/** The start page: the areas the server has, in their order, with what they tell. */
data class WearHomeState(val sections: List<WearHomeSection> = emptyList()) {
    /** Only the shopping list is left, so the app opens it directly like before. */
    val isOnlyShoppingList: Boolean
        get() = sections.singleOrNull()?.section == WearSection.SHOPPING_LIST
}

/** Everything the start page is counted from, as the database has it. */
internal data class WearHomeData(
    val config: ServerConfig = ServerConfig(),
    val settings: UserSettings = UserSettings(),
    val shoppingList: WearTileSummary? = null,
    val chores: List<CurrentChore> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val products: List<Product> = emptyList(),
    val stock: List<StockAmount> = emptyList(),
    val mealPlan: List<MealPlanEntry> = emptyList(),
    val batteries: List<CurrentBattery> = emptyList(),
    /** The areas downloaded in this process, which count also when they are empty. */
    val downloaded: Set<WearSection> = emptySet(),
)

/**
 * The start page of the watch: an area per feature the server has, counted from the database
 * with the user's "due soon" days like the phone's start screen and its notifications, so it
 * works offline; [refresh] downloads only what the counts need.
 */
class WearHome(
    private val shoppingList: WearShoppingList,
    private val masterData: MasterDataRepository,
    private val chores: ChoresRepository,
    private val tasks: TasksRepository,
    private val stock: StockRepository,
    private val mealPlan: MealPlanRepository,
    private val batteries: BatteriesRepository,
    private val today: () -> Long = ::todayEpochDay,
    private val now: () -> String = { grocyDateTimeOf(localNowMillis()) },
) {
    private val downloaded = MutableStateFlow(emptySet<WearSection>())

    private val household = combine(
        chores.currentNotQueued,
        tasks.tasks,
        mealPlan.entries,
        batteries.currentNotQueued,
    ) { chores, tasks, mealPlan, batteries ->
        WearHomeData(chores = chores, tasks = tasks, mealPlan = mealPlan, batteries = batteries)
    }

    private val stockData = combine(masterData.products, masterData.stock, ::Pair)

    private val server = combine(masterData.serverConfig, masterData.userSettings, ::Pair)

    /** What the start page shows; tracked offline counts as done, like the phone. */
    val state: Flow<WearHomeState> = combine(
        server,
        shoppingList.tileSummary,
        household,
        stockData,
        downloaded,
    ) { (config, settings), summary, household, (products, amounts), downloaded ->
        wearHomeState(
            household.copy(
                config = config,
                settings = settings,
                shoppingList = summary,
                products = products,
                stock = amounts,
                downloaded = downloaded,
            ),
            today = today(),
            now = now(),
        )
    }.distinctUntilChanged()

    /**
     * Sends what is queued and downloads what the areas the server has count, each on its own,
     * so one that fails keeps the others.
     *
     * @throws GrocyApiException the first failure, e.g. when offline; what is stored stays.
     */
    suspend fun refresh() {
        val config = masterData.serverConfig.first()
        val failures = coroutineScope {
            // The shopping list always: it brings the configuration and the products along
            WearSection.entries
                .filter { it == WearSection.SHOPPING_LIST || it.isAvailable(config) }
                .map { section -> async { attempt(section) } }
                .awaitAll()
                .filterNotNull()
        }
        failures.firstOrNull()?.let { throw it }
    }

    private suspend fun attempt(section: WearSection): GrocyApiException? = try {
        when (section) {
            WearSection.SHOPPING_LIST -> shoppingList.refresh()
            WearSection.CHORES -> chores.refresh()
            WearSection.TASKS -> tasks.refresh()
            WearSection.DUE_PRODUCTS -> stock.refreshAmounts()
            WearSection.MEAL_PLAN -> mealPlan.refresh()
            WearSection.BATTERIES -> batteries.refresh()
        }
        downloaded.value += section
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: GrocyApiException) {
        e
    }
}

/** The start page of [data] on the day [today] at [now] ("YYYY-MM-DD HH:MM:SS"). */
internal fun wearHomeState(data: WearHomeData, today: Long, now: String): WearHomeState {
    val settings = data.settings
    val sections = WearSection.entries.filter { it.isAvailable(data.config) }.map { section ->
        // Stored data counts, an empty table only once this process downloaded it
        fun known(hasData: Boolean) = hasData || section in data.downloaded
        val status = when (section) {
            WearSection.SHOPPING_LIST -> data.shoppingList
                ?.takeIf { known(it.listName.isNotEmpty()) }
                ?.let { WearSectionStatus.ToBuy(it.left) }
            WearSection.CHORES -> data.chores.takeIf { known(it.isNotEmpty()) }?.let {
                val summary = choresSummaryOf(it, now, settings.choresDueSoonDays, userId = null)
                WearSectionStatus.Due(
                    overdue = summary.overdue,
                    dueToday = summary.dueToday,
                    dueSoon = summary.dueSoon - summary.dueToday,
                )
            }
            WearSection.TASKS -> data.tasks.takeIf { known(it.isNotEmpty()) }?.let {
                val summary = tasksSummaryOf(it, today, settings.tasksDueSoonDays)
                WearSectionStatus.Due(
                    overdue = summary.overdue,
                    dueToday = summary.dueToday,
                    dueSoon = summary.dueSoon - summary.dueToday,
                )
            }
            WearSection.DUE_PRODUCTS -> data.stock
                .takeIf { known(it.isNotEmpty()) && data.products.isNotEmpty() }
                ?.let {
                    val summary = stockSummaryOf(
                        products = data.products,
                        stock = it,
                        info = emptyList(),
                        config = data.config,
                        dueSoonDays = settings.stockDueSoonDays,
                        today = today,
                    )
                    WearSectionStatus.DueProducts(
                        expired = summary.expiredCount,
                        overdue = summary.overdueCount,
                        dueSoon = summary.dueSoonCount,
                    )
                }
            WearSection.MEAL_PLAN -> data.mealPlan.takeIf { known(it.isNotEmpty()) }?.let {
                val day = isoDateOf(today)
                val planned = it.filter { entry -> entry.day == day }
                WearSectionStatus.Planned(planned.size, planned.count { entry -> entry.done })
            }
            WearSection.BATTERIES -> data.batteries.takeIf { known(it.isNotEmpty()) }?.let {
                val summary = batteriesSummaryOf(it, now, settings.batteriesDueSoonDays)
                WearSectionStatus.Due(
                    overdue = summary.overdue,
                    dueToday = summary.dueToday,
                    dueSoon = summary.dueSoon - summary.dueToday,
                )
            }
        }
        WearHomeSection(section, status ?: WearSectionStatus.Unknown)
    }
    return WearHomeState(sections)
}

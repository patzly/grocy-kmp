package com.patrickzedler.grocy.feature.start.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.equipment.EquipmentRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.data.util.RefreshController
import com.patrickzedler.grocy.core.data.util.RefreshState
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.batteries.BatteriesSummary
import com.patrickzedler.grocy.core.model.batteries.batteriesSummaryOf
import com.patrickzedler.grocy.core.model.calendar.CalendarEvent
import com.patrickzedler.grocy.core.model.chores.ChoresSummary
import com.patrickzedler.grocy.core.model.chores.choresSummaryOf
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.masterdata.Userentity
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntryType
import com.patrickzedler.grocy.core.model.recipes.MealPlanSection
import com.patrickzedler.grocy.core.model.recipes.Recipe
import com.patrickzedler.grocy.core.model.recipes.RecipeFulfillment
import com.patrickzedler.grocy.core.model.recipes.RecipeStatus
import com.patrickzedler.grocy.core.model.recipes.mealPlanNamesOf
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListSummary
import com.patrickzedler.grocy.core.model.start.StartLayout
import com.patrickzedler.grocy.core.model.stock.ProductStockInfo
import com.patrickzedler.grocy.core.model.stock.StockSummary
import com.patrickzedler.grocy.core.model.stock.stockSummaryOf
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import com.patrickzedler.grocy.core.model.tasks.TasksSummary
import com.patrickzedler.grocy.core.model.tasks.tasksSummaryOf
import com.patrickzedler.grocy.core.model.text.grocyDateTimeOf
import com.patrickzedler.grocy.core.model.text.isoDateOf
import com.patrickzedler.grocy.core.model.text.localNowMillis
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.masterdata_batteries_count
import com.patrickzedler.grocy.core.resources.masterdata_chores_count
import com.patrickzedler.grocy.core.resources.masterdata_locations_count
import com.patrickzedler.grocy.core.resources.masterdata_product_groups_count
import com.patrickzedler.grocy.core.resources.masterdata_products_count
import com.patrickzedler.grocy.core.resources.masterdata_quantity_units_count
import com.patrickzedler.grocy.core.resources.masterdata_stores_count
import com.patrickzedler.grocy.core.resources.masterdata_task_categories_count
import com.patrickzedler.grocy.core.resources.masterdata_userentities_count
import com.patrickzedler.grocy.core.resources.masterdata_userfields_count
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.PluralStringResource

/**
 * The objects the master data item counts, in the order of Grocy's "Manage master data" menu
 * and hidden like its entries when the server turned the feature off.
 */
internal enum class MasterDataCount(
    val text: PluralStringResource,
    val isAvailable: (ServerConfig) -> Boolean = { true },
) {
    PRODUCTS(Res.plurals.masterdata_products_count),
    LOCATIONS(
        Res.plurals.masterdata_locations_count,
        { it.stock && it.stockLocationTracking },
    ),
    STORES(Res.plurals.masterdata_stores_count, { it.stock && it.stockPriceTracking }),
    QUANTITY_UNITS(Res.plurals.masterdata_quantity_units_count),
    PRODUCT_GROUPS(Res.plurals.masterdata_product_groups_count),
    CHORES(Res.plurals.masterdata_chores_count, { it.chores }),
    BATTERIES(Res.plurals.masterdata_batteries_count, { it.batteries }),
    TASK_CATEGORIES(Res.plurals.masterdata_task_categories_count, { it.tasks }),
    USERFIELDS(Res.plurals.masterdata_userfields_count),
    USERENTITIES(Res.plurals.masterdata_userentities_count),
}

/** The recipes and how many of them the stock covers, like Grocy's status filter counts. */
internal data class RecipesSummary(
    val count: Int,
    val enoughInStock: Int,
    val onShoppingList: Int,
    val notEnoughInStock: Int,
)

/** [recipes] counted by what the server computed for them; unknown ones count only as recipes. */
internal fun recipesSummaryOf(
    recipes: List<Recipe>,
    fulfillment: List<RecipeFulfillment>,
): RecipesSummary {
    val ids = recipes.map { it.id }.toSet()
    val statuses = fulfillment.filter { it.recipeId in ids }.groupingBy { it.status }.eachCount()
    return RecipesSummary(
        count = recipes.size,
        enoughInStock = statuses[RecipeStatus.ENOUGH_IN_STOCK] ?: 0,
        onShoppingList = statuses[RecipeStatus.ON_SHOPPING_LIST] ?: 0,
        notEnoughInStock = statuses[RecipeStatus.NOT_ENOUGH_IN_STOCK] ?: 0,
    )
}

/**
 * What the meal plan has planned for [today]: the names of its recipes and products and its
 * notes, in the order of their sections like Grocy's day, then as planned. Entries of deleted
 * recipes or products are left out like Grocy does.
 */
internal fun mealPlanTodayOf(
    entries: List<MealPlanEntry>,
    sections: List<MealPlanSection>,
    recipes: List<Recipe>,
    products: List<Product>,
    today: Long,
): List<String> = mealPlanNamesOf(entries, sections, recipes, products, today)

private val emptyStockSummary = StockSummary(
    productCount = 0,
    totalValue = null,
    dueSoonCount = 0,
    overdueCount = 0,
    expiredCount = 0,
    belowMinStockCount = 0,
    belowMinStockOnShoppingListCount = 0,
)

/** What the start screen's sections tell about the stored data. */
internal data class StartUiState(
    /** Null without the stock feature or before the first download finished. */
    val stock: StockSummary?,
    val currency: String,
    val priceDecimals: Int,
    val dueSoonDays: Int,
    /** Null without the shopping list feature or before the first download. */
    val shoppingLists: ShoppingListSummary?,
    /** The objects of each available category, those without any left out. */
    val masterDataCounts: List<Pair<MasterDataCount, Int>>,
    /** Null without the recipes feature or before the first download stored any recipe. */
    val recipes: RecipesSummary? = null,
    /** The recipes' stock status needs the stock feature. */
    val checksRecipeStock: Boolean = true,
    /** What is planned for today ([mealPlanTodayOf]), null without the meal plan feature. */
    val mealPlanToday: List<String>? = null,
    /** Null without the chores feature or before the first download stored any chore. */
    val chores: ChoresSummary? = null,
    val choresDueSoonDays: Int = 0,
    /** Null without the tasks feature or before the first download stored any task to do. */
    val tasks: TasksSummary? = null,
    val tasksDueSoonDays: Int = 0,
    /** Null without the batteries feature or before the first download stored any battery. */
    val batteries: BatteriesSummary? = null,
    val batteriesDueSoonDays: Int = 0,
    /** Null without the equipment feature or before the first download stored any piece. */
    val equipmentCount: Int? = null,
    /** Events of Grocy's calendar on today. */
    val calendarEventsToday: Int = 0,
    /** The userentities Grocy shows in its sidebar. */
    val sidebarUserentities: List<Userentity> = emptyList(),
)

/**
 * The start screen: what its sections tell about the stock and the master data, from the
 * database, downloaded again when it opens and by pull to refresh. [serverConfig] (read at app
 * start, null until then) hides the sections of features the server turned off.
 */
internal class StartViewModel(
    private val repository: MasterDataRepository,
    private val stock: StockRepository,
    private val shoppingLists: ShoppingListRepository,
    private val recipes: RecipesRepository,
    private val mealPlan: MealPlanRepository,
    private val chores: ChoresRepository,
    private val tasks: TasksRepository,
    private val batteries: BatteriesRepository,
    private val equipment: EquipmentRepository,
    val serverConfig: StateFlow<ServerConfig?>,
    /** How the user arranged the screen, null for the moment until it is read. */
    val layout: StateFlow<StartLayout?> = MutableStateFlow(StartLayout.Default),
    calendarEvents: Flow<List<CalendarEvent>> = flowOf(emptyList()),
    private val today: () -> Long = ::todayEpochDay,
    private val now: () -> String = { grocyDateTimeOf(localNowMillis()) },
    /** The logged in server, whose change makes everything shown the former server's. */
    connection: Flow<ServerConnection?> = emptyFlow(),
    /** What was done offline and waits to be sent, read at app start. */
    val pending: StateFlow<PendingOverview> = MutableStateFlow(PendingOverview()),
) : ViewModel() {

    private val refreshController = RefreshController(viewModelScope) {
        val config = serverConfig.filterNotNull().first()
        coroutineScope {
            launch { repository.refresh() }
            if (config.stock) launch { stock.refreshOverview(config.shoppingList) }
            if (config.stock && config.shoppingList) launch { shoppingLists.refresh() }
            if (config.recipes) launch { recipes.refresh() }
            if (config.recipes && config.recipesMealPlan) launch { mealPlan.refresh() }
            if (config.chores) launch { chores.refresh() }
            if (config.tasks) launch { tasks.refresh() }
            if (config.batteries) launch { batteries.refresh() }
            if (config.equipment) launch { equipment.refresh() }
        }
        repository.markEverythingDownloaded()
    }
    val refresh: StateFlow<RefreshState> = refreshController.state

    private val counts: Flow<Map<MasterDataCount, Int>> = combine(
        MasterDataCount.entries.map { count ->
            repository.objectsOf(count).map { count to it.size }
        },
    ) { it.toMap() }

    private val stockData = combine(
        repository.products,
        repository.stock,
        stock.productStockInfo,
        shoppingLists.summary,
    ) { products, amounts, info, lists -> StockData(products, amounts, info, lists) }

    private val recipesSummary = combine(
        combine(recipes.recipes, recipes.fulfillment, ::recipesSummaryOf),
        combine(mealPlan.entries, mealPlan.sections, recipes.recipes, repository.products) {
                entries, sections, recipeList, products ->
            mealPlanTodayOf(entries, sections, recipeList, products, today())
        },
        ::Pair,
    )

    // Tracked offline counts as done, also before the server has it
    private val choresPart = combine(
        chores.currentNotQueued,
        chores.currentUserId,
        tasks.tasks,
        ::Triple,
    )

    private val batteriesPart = combine(
        batteries.currentNotQueued,
        equipment.equipment,
        ::Pair,
    )

    private val householdPart = combine(choresPart, batteriesPart, ::Pair)

    val state: StateFlow<StartUiState?> = combine(
        combine(serverConfig.filterNotNull(), repository.userSettings, ::Pair),
        stockData,
        counts,
        recipesSummary,
        householdPart,
    ) { (config, settings), stockData, counts, (recipes, mealPlanToday), household ->
        val (choresPart, batteriesPart) = household
        val (current, userId, allTasks) = choresPart
        val (currentBatteries, allEquipment) = batteriesPart
        stateOf(config, settings, stockData, counts).copy(
            recipes = recipes.takeIf { config.recipes && it.count > 0 },
            checksRecipeStock = config.stock,
            mealPlanToday = mealPlanToday.takeIf { config.recipes && config.recipesMealPlan },
            chores = choresSummaryOf(
                chores = current,
                now = now(),
                dueSoonDays = settings.choresDueSoonDays,
                userId = userId.takeIf { config.choresAssignments },
            ).takeIf { config.chores && it.count > 0 },
            choresDueSoonDays = settings.choresDueSoonDays,
            tasks = tasksSummaryOf(allTasks, today(), settings.tasksDueSoonDays)
                .takeIf { config.tasks && it.count > 0 },
            tasksDueSoonDays = settings.tasksDueSoonDays,
            batteries = batteriesSummaryOf(currentBatteries, now(), settings.batteriesDueSoonDays)
                .takeIf { config.batteries && it.count > 0 },
            batteriesDueSoonDays = settings.batteriesDueSoonDays,
            equipmentCount = allEquipment.size.takeIf { config.equipment && it > 0 },
        )
    }.combine(repository.userentities) { state, userentities ->
        state.copy(sidebarUserentities = userentities.filter { it.showInSidebarMenu })
    }.combine(calendarEvents) { state, events ->
        state.copy(calendarEventsToday = events.count { it.epochDay == today() })
    }.combine(repository.isEverythingDownloaded) { state, isDownloaded ->
        // Until something is known a section tells nothing, afterwards that nothing exists
        if (isDownloaded) state.withEmptySummaries(serverConfig.value) else state
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    init {
        refresh()
        // This screen stays below settings, where another server replaces all the data
        viewModelScope.launch {
            connection.filterNotNull().distinctUntilChanged().drop(1).collect { refresh() }
        }
    }

    fun refresh() = refreshController.refresh()

    fun onErrorShown() = refreshController.onErrorShown()

    /**
     * The list a quick add puts its item on: the one the shopping list shows (chosen there in this
     * process), otherwise Grocy's default list; null before the lists are known.
     */
    fun quickAddListId(): Int? {
        val lists = state.value?.shoppingLists ?: return null
        val selected = shoppingLists.selectedListId.value
        return selected?.takeIf { id -> lists.lists.any { it.listId == id } }
            ?: lists.defaultList?.listId
    }

    private fun StartUiState.withEmptySummaries(config: ServerConfig?) = copy(
        stock = stock ?: emptyStockSummary.takeIf { config?.stock == true },
        recipes = recipes ?: RecipesSummary(0, 0, 0, 0).takeIf { config?.recipes == true },
        chores = chores ?: ChoresSummary().takeIf { config?.chores == true },
        tasks = tasks ?: TasksSummary().takeIf { config?.tasks == true },
        batteries = batteries ?: BatteriesSummary().takeIf { config?.batteries == true },
        equipmentCount = equipmentCount ?: 0.takeIf { config?.equipment == true },
    )

    private fun stateOf(
        config: ServerConfig,
        settings: UserSettings,
        stockData: StockData,
        counts: Map<MasterDataCount, Int>,
    ) = StartUiState(
        // Nothing to tell until the first download stored the products
        stock = if (config.stock && stockData.products.isNotEmpty()) {
            stockSummaryOf(
                products = stockData.products,
                stock = stockData.amounts,
                info = stockData.info,
                config = config,
                dueSoonDays = settings.stockDueSoonDays,
                today = today(),
            )
        } else {
            null
        },
        // No lists before the first download, Grocy always has its first one
        shoppingLists = stockData.shoppingLists.takeIf {
            config.stock && config.shoppingList && it.lists.isNotEmpty()
        },
        currency = config.currency,
        priceDecimals = settings.stockDecimalPlacesPricesDisplay,
        dueSoonDays = settings.stockDueSoonDays,
        masterDataCounts = MasterDataCount.entries
            .filter { it.isAvailable(config) }
            .mapNotNull { count -> counts[count]?.takeIf { it > 0 }?.let { count to it } },
    )

    private class StockData(
        val products: List<Product>,
        val amounts: List<StockAmount>,
        val info: List<ProductStockInfo>,
        val shoppingLists: ShoppingListSummary,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** All objects counted as [count], disabled ones included like Grocy's tables. */
private fun MasterDataRepository.objectsOf(count: MasterDataCount): Flow<List<Any>> =
    when (count) {
        MasterDataCount.PRODUCTS -> products
        MasterDataCount.LOCATIONS -> locations
        MasterDataCount.STORES -> stores
        MasterDataCount.QUANTITY_UNITS -> quantityUnits
        MasterDataCount.PRODUCT_GROUPS -> productGroups
        MasterDataCount.CHORES -> chores
        MasterDataCount.BATTERIES -> batteries
        MasterDataCount.TASK_CATEGORIES -> taskCategories
        MasterDataCount.USERFIELDS -> allUserfields
        MasterDataCount.USERENTITIES -> userentities
    }

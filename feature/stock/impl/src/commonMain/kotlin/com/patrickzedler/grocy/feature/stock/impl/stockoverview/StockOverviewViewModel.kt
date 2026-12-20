package com.patrickzedler.grocy.feature.stock.impl.stockoverview

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.settings.StockOverviewOptionsRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.util.RefreshController
import com.patrickzedler.grocy.core.data.util.RefreshState
import com.patrickzedler.grocy.core.forms.ChangeError
import com.patrickzedler.grocy.core.forms.changeErrorOf
import com.patrickzedler.grocy.core.forms.ignoringServerErrors
import com.patrickzedler.grocy.core.forms.sortableUserfieldColumns
import com.patrickzedler.grocy.core.model.masterdata.Location
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.ProductBarcode
import com.patrickzedler.grocy.core.model.masterdata.ProductGroup
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.masterdata.Store
import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.stock.ProductStockInfo
import com.patrickzedler.grocy.core.model.stock.StockLocationAmount
import com.patrickzedler.grocy.core.model.stock.StockOverviewField
import com.patrickzedler.grocy.core.model.stock.StockOverviewGrouping
import com.patrickzedler.grocy.core.model.stock.StockOverviewOptions
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the stock overview shows; built from the database, never waits for the server. */
internal data class StockOverviewUiState(
    val groups: List<StockOverviewGroup>,
    val statusCounts: Map<StockStatus, Int>,
    val productCount: Int,
    /** Null without price tracking. */
    val totalValue: Double?,
    val currency: String,
    val priceDecimals: Int,
    val filter: StockOverviewFilter,
    /** The order the list has, the default one when the chosen field is hidden. */
    val sort: StockOverviewSort,
    val isDefaultSort: Boolean,
    val grouping: TableColumn<StockOverviewGrouping>,
    /** The shown fields besides the name, in Grocy's order. */
    val fields: List<StockOverviewField>,
    val availableFields: List<StockOverviewField>,
    val availableGroupings: List<TableColumn<StockOverviewGrouping>>,
    /** The userfield columns the list can be sorted and grouped by. */
    val userfieldColumns: List<Userfield>,
    val availableStatuses: List<StockStatus>,
    /** Active locations, the location filter's choices; empty without location tracking. */
    val locations: List<Location>,
    /** Active product groups, the group filter's choices. */
    val productGroups: List<ProductGroup>,
    val config: ServerConfig,
    /** False until the first download stored any product. */
    val hasProducts: Boolean,
) {
    val isEmpty: Boolean
        get() = groups.isEmpty()
}

/** What a booking of the overview did, for Grocy's messages; [transactionId] undoes it. */
internal sealed interface StockOverviewEvent {
    data class Consumed(
        val amount: String,
        val productName: String,
        val spoiled: Boolean,
        val transactionId: String?,
    ) : StockOverviewEvent

    data class Opened(
        val amount: String,
        val productName: String,
        /** Where the product moved on opening, null if it stays. */
        val movedTo: String?,
        val transactionId: String?,
    ) : StockOverviewEvent

    data object Undone : StockOverviewEvent

    data class Failed(val error: ChangeError) : StockOverviewEvent
}

/**
 * Grocy's stock overview: shows the stored stock at once and downloads the master data and
 * what the overview adds to it in the background. Fields, grouping and sort are kept like
 * Grocy's table options ([StockOverviewOptionsRepository]), filters and search only here.
 */
@OptIn(FlowPreview::class)
internal class StockOverviewViewModel(
    private val masterData: MasterDataRepository,
    private val stock: StockRepository,
    private val optionsRepository: StockOverviewOptionsRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    decimalSeparator: Char = platformDecimalSeparator(),
    /** The app language, whose rules name the units of amounts. */
    language: String,
    today: () -> Long = ::todayEpochDay,
) : ViewModel() {

    val searchState = TextFieldState()

    var isSearchVisible by mutableStateOf(false)
        private set

    private val filter = MutableStateFlow(StockOverviewFilter())

    /** Products with a booking under way; a second one of the same product waits for it. */
    private val bookingProducts = mutableSetOf<Int>()

    private val eventChannel = Channel<StockOverviewEvent>(Channel.BUFFERED)
    val events: Flow<StockOverviewEvent> = eventChannel.receiveAsFlow()

    private val refreshController = RefreshController(viewModelScope) {
        val withShoppingLists = withShoppingLists()
        coroutineScope {
            launch { masterData.refresh() }
            launch { stock.refreshOverview(withShoppingLists) }
        }
        // In the background, so the pictures show offline later
        viewModelScope.launch { ignoringServerErrors { masterData.downloadMissingThumbnails() } }
    }
    val refresh: StateFlow<RefreshState> = refreshController.state

    private val masterDataPart = combine(
        masterData.products,
        masterData.productGroups,
        masterData.locations,
        masterData.quantityUnits,
        masterData.stores,
        masterData.productBarcodes,
        masterData.resolvedQuantityUnitConversions,
        masterData.userfields(MasterDataRepository.PRODUCTS),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        StockOverviewData(
            products = values[0] as List<Product>,
            productGroups = values[1] as List<ProductGroup>,
            locations = values[2] as List<Location>,
            quantityUnits = values[3] as List<QuantityUnit>,
            stores = values[4] as List<Store>,
            barcodes = values[5] as List<ProductBarcode>,
            resolvedConversions = values[6] as List<ResolvedQuantityUnitConversion>,
            userfieldColumns = sortableUserfieldColumns(values[7] as List<Userfield>),
        )
    }

    private val data = combine(
        masterDataPart,
        masterData.stock,
        stock.productStockInfo,
        stock.stockLocations,
    ) { part: StockOverviewData,
        amounts: List<StockAmount>,
        info: List<ProductStockInfo>,
        locations: List<StockLocationAmount>,
        ->
        part.copy(stock = amounts, info = info, stockLocations = locations)
    }

    // Typing stays smooth with thousands of products: the list follows after a short pause
    private val query = snapshotFlow { searchState.text.toString() }
        .distinctUntilChanged()
        .debounce { if (it.isEmpty()) 0L else SEARCH_DELAY_MILLIS }

    private val options = combine(
        masterData.serverConfig,
        masterData.userSettings,
        optionsRepository.options.filterNotNull(),
        filter,
        query,
    ) { config, settings, options, filter, query ->
        ListOptions(config, settings, options, filter, query)
    }

    val state: StateFlow<StockOverviewUiState?> = combine(data, options) { data, options ->
        val config = options.config
        val userfieldColumns = data.userfieldColumns
        val available = availableFields(config, userfieldColumns.isNotEmpty())
        val shown = available.filter { it in options.options.fields }
        val sort = effectiveSort(
            StockOverviewSort(options.options.sortColumn, options.options.ascending),
            shown,
            userfieldColumns,
        )
        val groupings = availableGroupings(config, userfieldColumns)
        val grouping = options.options.groupingColumn.takeIf { it in groupings }
            ?: TableColumn.Own(StockOverviewGrouping.NONE)
        val list = buildStockOverview(
            data = data,
            filter = options.filter,
            sort = sort,
            grouping = grouping,
            query = options.query,
            config = config,
            settings = options.settings,
            today = today(),
            decimalSeparator = decimalSeparator,
            language = language,
        )
        StockOverviewUiState(
            groups = list.groups,
            statusCounts = list.statusCounts,
            productCount = list.productCount,
            totalValue = list.totalValue.takeIf { config.stockPriceTracking },
            currency = config.currency,
            priceDecimals = options.settings.stockDecimalPlacesPricesDisplay,
            filter = options.filter,
            sort = sort,
            isDefaultSort = sort == defaultSort(shown),
            grouping = grouping,
            fields = shown,
            availableFields = available,
            availableGroupings = groupings,
            userfieldColumns = userfieldColumns,
            availableStatuses = availableStatuses(config),
            locations = data.locations.filter { it.active && config.stockLocationTracking },
            productGroups = data.productGroups.filter { it.active },
            config = config,
            hasProducts = data.products.isNotEmpty(),
        )
    }
        .flowOn(computeDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    init {
        refresh()
    }

    fun refresh() = refreshController.refresh()

    fun onErrorShown() = refreshController.onErrorShown()

    fun setFilter(update: (StockOverviewFilter) -> StockOverviewFilter) {
        filter.update(update)
    }

    /** Like Grocy's "Clear filter": resets every filter and the search, not the table options. */
    fun clearFilter() {
        filter.value = StockOverviewFilter()
        searchState.clearText()
        isSearchVisible = false
    }

    fun setSort(column: TableColumn<StockOverviewField>, ascending: Boolean) {
        updateOptions { it.withSort(column, ascending) }
    }

    fun setGrouping(column: TableColumn<StockOverviewGrouping>) {
        updateOptions { it.withGrouping(column) }
    }

    /**
     * Shows or hides [field]. Hiding the field the list is sorted by sorts it like Grocy by
     * default again, by the next due date or the name, instead of by something not shown.
     */
    fun setFieldShown(field: StockOverviewField, shown: Boolean) {
        viewModelScope.launch {
            // Userfields never decide the default order
            val available =
                availableFields(masterData.serverConfig.first(), hasUserfieldColumns = false)
            optionsRepository.update { options ->
                val fields = if (shown) options.fields + field else options.fields - field
                val updated = options.copy(fields = fields)
                val sortedBy = when (val column = options.sortColumn) {
                    is TableColumn.Own -> column.column
                    is TableColumn.OfUserfield -> StockOverviewField.USERFIELDS
                }
                if (shown || sortedBy != field) {
                    updated
                } else {
                    val fallback = defaultSort(available.filter { it in fields })
                    updated.withSort(fallback.column, fallback.ascending)
                }
            }
        }
    }

    /** Grocy's consume button of the row: the quick consume amount. */
    fun consume(item: StockOverviewItem) =
        consume(item, item.quickConsumeAmount, item.quickConsume, spoiled = false)

    /** Consumes the quick consume amount as spoiled. */
    fun consumeSpoiled(item: StockOverviewItem) =
        consume(item, item.quickConsumeAmount, item.quickConsume, spoiled = true)

    /** Grocy's "Consume all %s which are currently in stock". */
    fun consumeAll(item: StockOverviewItem) =
        consume(item, item.consumeAllAmount, item.consumeAll, spoiled = false)

    /** Grocy's open button of the row: marks the quick open amount as opened. */
    fun open(item: StockOverviewItem) = book(item.productId) { withShoppingLists ->
        val transaction = stock.openProduct(
            productId = item.productId,
            amount = item.quickOpenAmount,
            withShoppingLists = withShoppingLists,
        )
        StockOverviewEvent.Opened(item.quickOpen, item.name, item.openMovesTo, transaction)
    }

    /** Grocy's "Undo" of a booking's message. */
    fun undo(transactionId: String) {
        viewModelScope.launch {
            val error = changeErrorOf {
                stock.undoTransaction(transactionId, withShoppingLists())
            }
            eventChannel.send(error?.let(StockOverviewEvent::Failed) ?: StockOverviewEvent.Undone)
        }
    }

    private fun consume(
        item: StockOverviewItem,
        amount: Double,
        amountText: String,
        spoiled: Boolean,
    ) = book(item.productId) { withShoppingLists ->
        val transaction = stock.consumeProduct(
            productId = item.productId,
            amount = amount,
            spoiled = spoiled,
            withShoppingLists = withShoppingLists,
        )
        StockOverviewEvent.Consumed(amountText, item.name, spoiled, transaction)
    }

    private fun book(productId: Int, block: suspend (Boolean) -> StockOverviewEvent) {
        if (!bookingProducts.add(productId)) return
        viewModelScope.launch {
            var event: StockOverviewEvent? = null
            val error = changeErrorOf { event = block(withShoppingLists()) }
            bookingProducts -= productId
            eventChannel.send(event ?: StockOverviewEvent.Failed(requireNotNull(error)))
        }
    }

    private suspend fun withShoppingLists() = masterData.serverConfig.first().shoppingList

    /**
     * A product's picture for the list, stored for offline use; null when it is not stored and
     * cannot be downloaded, e.g. offline.
     */
    suspend fun thumbnail(fileName: String): ByteArray? =
        ignoringServerErrors { masterData.productThumbnail(fileName) }

    fun showSearch() {
        isSearchVisible = true
    }

    fun hideSearch() {
        searchState.clearText()
        isSearchVisible = false
    }

    private fun updateOptions(transform: (StockOverviewOptions) -> StockOverviewOptions) {
        viewModelScope.launch { optionsRepository.update(transform) }
    }

    private data class ListOptions(
        val config: ServerConfig,
        val settings: UserSettings,
        val options: StockOverviewOptions,
        val filter: StockOverviewFilter,
        val query: String,
    )

    private companion object {
        const val SEARCH_DELAY_MILLIS = 150L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

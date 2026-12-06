package com.patrickzedler.grocy.core.wear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.model.masterdata.Location
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.masterdata.nameFor
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.stock.DueStatus
import com.patrickzedler.grocy.core.model.stock.StockEntry
import com.patrickzedler.grocy.core.model.stock.dueProductsOf
import com.patrickzedler.grocy.core.model.stock.dueStatusOf
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.model.text.formatDecimal
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The groups of the due products, in the order of Grocy's stock overview filter. */
enum class WearProductGroup { EXPIRED, OVERDUE, DUE_SOON }

/** A due product of the list: its amount with unit, next due date and default location. */
data class WearDueProduct(
    val id: Int,
    val name: String,
    /** E.g. "3 Pieces". */
    val amount: String,
    /** Grocy's "YYYY-MM-DD". */
    val dueDate: String,
    /** Null without location tracking or default location. */
    val location: String?,
)

data class WearProductSection(val group: WearProductGroup, val items: List<WearDueProduct>)

/** The list of due products. */
data class WearDueProductsState(
    val sections: List<WearProductSection> = emptyList(),
    /** Nothing is stored and the first download has not answered yet. */
    val isLoading: Boolean = true,
    /** Nothing is stored and the download failed, e.g. without a network. */
    val isFailed: Boolean = false,
)

/** A product with Grocy's quick buttons of its stock overview row. */
data class WearProductDetail(
    val id: Int,
    val name: String,
    /** Null when it is not due (any more). */
    val group: WearProductGroup?,
    /** In the stock unit, "0 Pieces" once everything is consumed. */
    val amount: String,
    /** Null when nothing is opened. */
    val opened: String?,
    val dueDate: String?,
    val location: String?,
    /** What the buttons book, e.g. "1 Pack", in the consume unit like Grocy's tooltips. */
    val quickConsume: String,
    val quickOpen: String,
    val consumeAll: String,
    /** The same in the stock unit, as the server takes it. */
    val quickConsumeAmount: Double,
    val quickOpenAmount: Double,
    val consumeAllAmount: Double,
    val canConsume: Boolean,
    val canOpen: Boolean,
    val canConsumeAll: Boolean,
)

/** How a booking of the detail page ended, for the watch's confirmation. */
enum class WearProductEvent {
    CONSUMED,
    OPENED,
    SPOILED,
    UNDONE,
    BOOKING_FAILED,
    UNDO_FAILED,
    OFFLINE,
}

/** Everything the due products are built from, as the database has it. */
internal data class WearStockData(
    val products: List<Product> = emptyList(),
    val stock: List<StockAmount> = emptyList(),
    val units: List<QuantityUnit> = emptyList(),
    val locations: List<Location> = emptyList(),
    val conversions: List<ResolvedQuantityUnitConversion> = emptyList(),
    val config: ServerConfig = ServerConfig(),
    val settings: UserSettings = UserSettings(),
)

/**
 * The due products of the watch: the stock amounts with their next due dates as last
 * downloaded, booked online with Grocy's quick buttons; the server calculates the new stock.
 */
class WearDueProducts(
    private val stock: StockRepository,
    private val masterData: MasterDataRepository,
    /** The app language, whose rules name the units. */
    internal val language: String,
    internal val decimalSeparator: Char = platformDecimalSeparator(),
) {
    private val names = combine(
        masterData.products,
        masterData.quantityUnits,
        masterData.locations,
        masterData.resolvedQuantityUnitConversions,
        ::Names,
    )

    internal val data: Flow<WearStockData> = combine(
        names,
        masterData.stock,
        masterData.serverConfig,
        masterData.userSettings,
    ) { names, amounts, config, settings ->
        WearStockData(
            products = names.products,
            stock = amounts,
            units = names.units,
            locations = names.locations,
            conversions = names.conversions,
            config = config,
            settings = settings,
        )
    }

    // Locations change rarely: once per process
    private var locationsDownloaded = false

    /**
     * Downloads the amounts, the locations once per process and the products when one is new.
     *
     * @throws GrocyApiException e.g. when offline; what is stored stays.
     */
    internal suspend fun refresh() = coroutineScope {
        val config = masterData.serverConfig.first()
        val locations = async {
            if (!locationsDownloaded && config.stockLocationTracking) {
                masterData.refreshLocations()
                locationsDownloaded = true
            }
        }
        stock.refreshAmounts()
        val known = masterData.products.first().map { it.id }.toSet()
        if (masterData.stock.first().any { it.productId !in known }) {
            masterData.refreshShoppingListNames()
        }
        locations.await()
    }

    /** Consumes [amount] (stock unit); returns the transaction to undo it. */
    internal suspend fun consume(productId: Int, amount: Double, spoiled: Boolean): String? =
        stock.consumeProduct(
            productId = productId,
            amount = amount,
            spoiled = spoiled,
            withShoppingLists = false,
            amountsOnly = true,
        )

    /** Marks [amount] (stock unit) as opened; returns the transaction to undo it. */
    internal suspend fun open(productId: Int, amount: Double): String? =
        stock.openProduct(productId, amount, withShoppingLists = false, amountsOnly = true)

    internal suspend fun undo(transactionId: String) =
        stock.undoTransaction(transactionId, withShoppingLists = false, amountsOnly = true)

    private data class Names(
        val products: List<Product>,
        val units: List<QuantityUnit>,
        val locations: List<Location>,
        val conversions: List<ResolvedQuantityUnitConversion>,
    )
}

/**
 * The products of [data] due on the day [today] like Grocy's stock overview filters them
 * (shown products with stock of their own), grouped by status and sorted by due date.
 */
internal fun wearDueProducts(
    data: WearStockData,
    today: Long,
    language: String,
    decimalSeparator: Char,
): List<WearProductSection> {
    val texts = StockTexts(data, language, decimalSeparator)
    val shown = data.products.filter { !it.hideOnStockOverview }.associateBy { it.id }
    val amounts = data.stock.associateBy { it.productId }
    val due = dueProductsOf(shown, data.stock, data.config, data.settings.stockDueSoonDays, today)
    val byGroup = due.groupBy({ it.second.group() }) { (product, _) ->
        val amount = amounts.getValue(product.id)
        WearDueProduct(
            id = product.id,
            name = product.name,
            amount = texts.stockAmount(product, amount.amount),
            dueDate = amount.bestBeforeDate.orEmpty(),
            location = texts.location(product),
        )
    }
    return WearProductGroup.entries.mapNotNull { group ->
        byGroup[group]?.let { items ->
            WearProductSection(
                group = group,
                items = items.sortedWith(compareBy({ it.dueDate }, { it.name.lowercase() })),
            )
        }
    }
}

/** Product [id] with the buttons of its stock overview row; null while it is unknown. */
internal fun wearProductDetail(
    data: WearStockData,
    id: Int,
    today: Long,
    language: String,
    decimalSeparator: Char,
): WearProductDetail? {
    val product = data.products.firstOrNull { it.id == id } ?: return null
    val texts = StockTexts(data, language, decimalSeparator)
    val stock = data.stock.firstOrNull { it.productId == id }
    val amount = stock?.amount ?: 0.0
    val aggregated = stock?.amountAggregated ?: 0.0
    val opened = stock?.amountOpenedAggregated ?: 0.0
    val dueDate = stock?.bestBeforeDate
        ?.takeIf { data.config.stockBestBeforeDateTracking && it != StockEntry.NEVER_OVERDUE }
    val consumeAll = when {
        product.enableTareWeightHandling -> product.tareWeight
        amount > 0 -> amount
        else -> aggregated
    }
    return WearProductDetail(
        id = id,
        name = product.name,
        group = dueDate?.let(::epochDayOf)?.takeIf { amount > 0 }
            ?.let { dueStatusOf(it, today, data.settings.stockDueSoonDays, product.dueType) }
            ?.group(),
        amount = texts.stockAmount(product, amount),
        opened = opened.takeIf { it > 0 && data.config.stockProductOpenedTracking }
            ?.let { texts.stockAmount(product, it) },
        dueDate = dueDate,
        location = texts.location(product),
        quickConsume = texts.consumeAmount(product, product.quickConsumeAmount),
        quickOpen = texts.consumeAmount(product, product.quickOpenAmount),
        consumeAll = texts.stockAmount(product, consumeAll),
        quickConsumeAmount = product.quickConsumeAmount,
        quickOpenAmount = product.quickOpenAmount,
        consumeAllAmount = consumeAll,
        // Grocy's buttons of the row: tare weight handling needs the consume page
        canConsume = aggregated > 0 && aggregated >= product.quickConsumeAmount &&
            !product.enableTareWeightHandling,
        canOpen = data.config.stockProductOpenedTracking && aggregated > 0 &&
            aggregated >= product.quickOpenAmount && aggregated != opened &&
            !product.enableTareWeightHandling && !product.disableOpen,
        canConsumeAll = aggregated > 0,
    )
}

private fun DueStatus.group(): WearProductGroup = when (this) {
    DueStatus.EXPIRED -> WearProductGroup.EXPIRED
    DueStatus.OVERDUE -> WearProductGroup.OVERDUE
    DueStatus.DUE_SOON -> WearProductGroup.DUE_SOON
}

/** Amounts and names as Grocy's stock overview writes them. */
private class StockTexts(
    private val data: WearStockData,
    private val language: String,
    private val decimalSeparator: Char,
) {
    private val units = data.units.associateBy { it.id }
    private val locations = data.locations.associateBy { it.id }

    fun stockAmount(product: Product, amount: Double): String =
        amountOf(amount, product.quIdStock?.let { units[it] })

    /** [amount] in the stock unit shown in the consume unit. */
    fun consumeAmount(product: Product, amount: Double): String {
        val consumeUnit = product.quIdConsume ?: product.quIdStock
        val factor = data.conversions.firstOrNull {
            it.productId == product.id && it.fromQuId == consumeUnit &&
                it.toQuId == product.quIdStock
        }?.factor?.takeIf { consumeUnit != product.quIdStock && it > 0 } ?: 1.0
        return amountOf(amount / factor, consumeUnit?.let { units[it] })
    }

    fun location(product: Product): String? = product.locationId
        ?.takeIf { data.config.stockLocationTracking }
        ?.let { locations[it]?.name }

    private fun amountOf(amount: Double, unit: QuantityUnit?): String = listOfNotNull(
        formatDecimal(amount, data.settings.stockDecimalPlacesAmounts, decimalSeparator),
        unit?.nameFor(amount, language),
    ).joinToString(" ")
}

/** The list of due products; downloads the amounts when it opens, offline the stored ones stay. */
class WearDueProductsViewModel(
    private val source: WearDueProducts,
    private val today: () -> Long = ::todayEpochDay,
) : ViewModel() {

    // Null until the first download answered, then whether it worked
    private val downloaded = MutableStateFlow<Boolean?>(null)

    val state: StateFlow<WearDueProductsState> = combine(
        source.data,
        downloaded,
    ) { data, downloaded ->
        val empty = data.stock.isEmpty()
        WearDueProductsState(
            sections = wearDueProducts(data, today(), source.language, source.decimalSeparator),
            isLoading = empty && downloaded == null,
            isFailed = empty && downloaded == false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = WearDueProductsState(),
    )

    init {
        viewModelScope.launch {
            downloaded.value = try {
                source.refresh()
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException) {
                false
            }
        }
    }
}

/**
 * Product [id] with Grocy's quick buttons: consume, open, spoiled and consume all, online only;
 * the last booking can be undone until the page is left.
 */
class WearProductViewModel(
    private val source: WearDueProducts,
    private val id: Int,
    private val today: () -> Long = ::todayEpochDay,
) : ViewModel() {

    /** Null while loading or when the product is unknown. */
    val detail: StateFlow<WearProductDetail?> = source.data
        .map { wearProductDetail(it, id, today(), source.language, source.decimalSeparator) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    // The transaction of the last booking here, which "Undo" takes back
    private val transaction = MutableStateFlow<String?>(null)
    val canUndo: StateFlow<Boolean> = transaction.map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    private val mutableIsBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = mutableIsBusy.asStateFlow()

    private val mutableEvent = MutableStateFlow<WearProductEvent?>(null)
    val event: StateFlow<WearProductEvent?> = mutableEvent.asStateFlow()

    /** Grocy's consume button: the quick consume amount. */
    fun consume() = book(WearProductEvent.CONSUMED) {
        source.consume(id, it.quickConsumeAmount, spoiled = false)
    }

    /** The quick consume amount as spoiled. */
    fun consumeSpoiled() = book(WearProductEvent.SPOILED) {
        source.consume(id, it.quickConsumeAmount, spoiled = true)
    }

    /** Grocy's "Consume all". */
    fun consumeAll() = book(WearProductEvent.CONSUMED) {
        source.consume(id, it.consumeAllAmount, spoiled = false)
    }

    /** Grocy's open button: the quick open amount. */
    fun open() = book(WearProductEvent.OPENED) { source.open(id, it.quickOpenAmount) }

    fun undo() {
        val undone = transaction.value ?: return
        run(WearProductEvent.UNDONE, WearProductEvent.UNDO_FAILED) {
            source.undo(undone)
            transaction.value = null
        }
    }

    fun onEventShown() {
        mutableEvent.value = null
    }

    private fun book(event: WearProductEvent, booking: suspend (WearProductDetail) -> String?) {
        val shown = detail.value ?: return
        run(event, WearProductEvent.BOOKING_FAILED) {
            transaction.value = booking(shown)
        }
    }

    private fun run(done: WearProductEvent, failed: WearProductEvent, block: suspend () -> Unit) {
        if (mutableIsBusy.value) return
        mutableIsBusy.value = true
        viewModelScope.launch {
            mutableEvent.value = try {
                block()
                done
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException.Unreachable) {
                WearProductEvent.OFFLINE
            } catch (_: GrocyApiException) {
                failed
            } finally {
                mutableIsBusy.value = false
            }
        }
    }
}

private const val STOP_TIMEOUT_MILLIS = 5_000L

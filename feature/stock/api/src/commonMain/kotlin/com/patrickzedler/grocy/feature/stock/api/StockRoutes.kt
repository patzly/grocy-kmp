package com.patrickzedler.grocy.feature.stock.api

import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.model.stock.BookingKind
import com.patrickzedler.grocy.core.navigation.DetailRoute
import com.patrickzedler.grocy.core.navigation.Route
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * Grocy's "Stock overview": every product in stock or below its min. stock amount; a detail of
 * the start screen, beside it where the window is wide enough.
 */
@Serializable
@SerialName("stockoverview")
data object StockOverviewRoute : DetailRoute

/**
 * One of Grocy's stock pages, a [DetailRoute] without a list of its own: it opens beside the
 * list it was opened from, e.g. beside the start screen from its buttons and the stock overview.
 */
sealed interface StockPageRoute : DetailRoute

/** Grocy's "Stock entries", only those of [productId] if given. */
@Serializable
@SerialName("stockentries")
data class StockEntriesRoute(
    val productId: Int? = null,
) : StockPageRoute

/** Grocy's "Stock journal", only the bookings of [productId] if given. */
@Serializable
@SerialName("stockjournal")
data class StockJournalRoute(
    val productId: Int? = null,
) : StockPageRoute

/** Grocy's "Stock journal summary", only of [productId] if given. */
@Serializable
@SerialName("stockjournal/summary")
data class StockJournalSummaryRoute(
    val productId: Int? = null,
) : StockPageRoute

/**
 * Grocy's "Purchase", the product [productId] preselected if given. From a shopping list item
 * ([shoppingListItemId]) with its [amount] (stock unit) in the unit [quId]; the item is removed
 * once the purchase is booked, like Grocy's "Add this item to stock". "Add all list items to
 * stock" books item [shoppingListPosition] of [shoppingListCount], the items of
 * [shoppingListQueue] follow once it is booked or skipped.
 */
@Serializable
@SerialName("purchase")
data class PurchaseRoute(
    val productId: Int? = null,
    val amount: Double? = null,
    val quId: Int? = null,
    val shoppingListItemId: Int? = null,
    val shoppingListPosition: Int? = null,
    val shoppingListCount: Int? = null,
    val shoppingListQueue: List<Int> = emptyList(),
    override val opensScanner: Boolean = false,
    @Transient override val barcode: String? = null,
) : BookingRoute

/** Grocy's "Consume"; [locationId] and [stockId] preselect a location and a stock entry. */
@Serializable
@SerialName("consume")
data class ConsumeRoute(
    val productId: Int? = null,
    val locationId: Int? = null,
    val stockId: String? = null,
    override val opensScanner: Boolean = false,
    @Transient override val barcode: String? = null,
) : BookingRoute

/** Grocy's "Transfer"; [locationId] and [stockId] preselect the source and a stock entry. */
@Serializable
@SerialName("transfer")
data class TransferRoute(
    val productId: Int? = null,
    val locationId: Int? = null,
    val stockId: String? = null,
    override val opensScanner: Boolean = false,
    @Transient override val barcode: String? = null,
) : BookingRoute

/** Grocy's "Inventory", the product [productId] preselected if given. */
@Serializable
@SerialName("inventory")
data class InventoryRoute(
    val productId: Int? = null,
    override val opensScanner: Boolean = false,
    @Transient override val barcode: String? = null,
) : BookingRoute

/** Grocy's "Location Content Sheet": every location with the products in stock there. */
@Serializable
@SerialName("locationcontentsheet")
data object LocationContentSheetRoute : StockPageRoute

/** Grocy's stock report "Spendings": what purchases cost in a date range, as a pie chart. */
@Serializable
@SerialName("stockreports/spendings")
data object StockSpendingsRoute : StockPageRoute

/**
 * One of Grocy's stock pages Purchase, Consume, Transfer and Inventory ([StockPageRoute]).
 * [opensScanner]: it opens scanning, from the stock overview's scan button, this time only;
 * otherwise as the user left the page's scanner last.
 */
sealed interface BookingRoute : StockPageRoute {
    val opensScanner: Boolean

    /**
     * A code scanned before the page opened (a hardware scanner's on the start screen), handled
     * as if scanned on it. Not saved with the route nor put into the browser's address, so
     * restoring or reloading the page never books it a second time.
     */
    val barcode: String?
}

/**
 * The route of Grocy's stock page of [kind], the product [productId] preselected if given;
 * [opensScanner] and [barcode] as for every [BookingRoute].
 */
fun bookingRoute(
    kind: BookingKind,
    productId: Int? = null,
    opensScanner: Boolean = false,
    barcode: String? = null,
): BookingRoute = when (kind) {
    BookingKind.PURCHASE -> PurchaseRoute(
        productId,
        opensScanner = opensScanner,
        barcode = barcode,
    )
    BookingKind.CONSUME -> ConsumeRoute(productId, opensScanner = opensScanner, barcode = barcode)
    BookingKind.TRANSFER -> TransferRoute(
        productId,
        opensScanner = opensScanner,
        barcode = barcode,
    )
    BookingKind.INVENTORY -> InventoryRoute(
        productId,
        opensScanner = opensScanner,
        barcode = barcode,
    )
}

/**
 * The bookings a scanned product can go to, in the order of Grocy's scan menu: every one,
 * transfer only with location tracking like Grocy's menu.
 */
fun scanBookingKinds(stockLocationTracking: Boolean): List<BookingKind> =
    BookingKind.entries.filter { it != BookingKind.TRANSFER || stockLocationTracking }

val stockRouteSerializers = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(StockOverviewRoute::class, StockOverviewRoute.serializer())
        subclass(StockEntriesRoute::class, StockEntriesRoute.serializer())
        subclass(StockJournalRoute::class, StockJournalRoute.serializer())
        subclass(StockJournalSummaryRoute::class, StockJournalSummaryRoute.serializer())
        subclass(PurchaseRoute::class, PurchaseRoute.serializer())
        subclass(ConsumeRoute::class, ConsumeRoute.serializer())
        subclass(TransferRoute::class, TransferRoute.serializer())
        subclass(InventoryRoute::class, InventoryRoute.serializer())
        subclass(LocationContentSheetRoute::class, LocationContentSheetRoute.serializer())
        subclass(StockSpendingsRoute::class, StockSpendingsRoute.serializer())
    }
}

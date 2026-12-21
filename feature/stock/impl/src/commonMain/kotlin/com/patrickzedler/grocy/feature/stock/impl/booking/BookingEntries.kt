package com.patrickzedler.grocy.feature.stock.impl.booking

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.forms.fieldState
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.stock.BookingKind
import com.patrickzedler.grocy.core.navigation.Navigator
import com.patrickzedler.grocy.core.navigation.hasBackButton
import com.patrickzedler.grocy.core.ui.appMenuItems
import com.patrickzedler.grocy.feature.masterdata.api.ProductRoute
import com.patrickzedler.grocy.feature.stock.api.BookingRoute
import com.patrickzedler.grocy.feature.stock.api.ConsumeRoute
import com.patrickzedler.grocy.feature.stock.api.InventoryRoute
import com.patrickzedler.grocy.feature.stock.api.PurchaseRoute
import com.patrickzedler.grocy.feature.stock.api.TransferRoute
import com.patrickzedler.grocy.feature.stock.impl.StockDependencies
import com.patrickzedler.grocy.feature.stock.impl.stockPageActions
import com.patrickzedler.grocy.feature.stock.impl.stockPagePane
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Grocy's stock pages Purchase, Consume, Transfer and Inventory, beside the list they were opened
 * from: the start screen from its buttons, the shopping list for a purchase of its items.
 */
internal fun EntryProviderScope<NavKey>.bookingEntries(
    dependencies: StockDependencies,
    navigator: Navigator,
) {
    entry<PurchaseRoute> { route ->
        val scope = rememberCoroutineScope()
        // Booked or skipped, "Add all list items to stock" goes on in its place
        val next = {
            scope.launch {
                val items = dependencies.shoppingListRepository.items.first()
                val nextRoute = nextShoppingListPurchase(route, items)
                if (nextRoute == null) navigator.goBack() else navigator.openDetail(nextRoute)
            }
            Unit
        }
        BookingEntry(
            kind = BookingKind.PURCHASE,
            preset = BookingPreset(
                productId = route.productId,
                amount = route.amount,
                quId = route.quId,
                shoppingListItemId = route.shoppingListItemId,
                shoppingListPosition = route.shoppingListPosition,
                shoppingListCount = route.shoppingListCount,
                opensScanner = route.opensScanner,
                barcode = route.barcode,
            ),
            route = route,
            dependencies = dependencies,
            navigator = navigator,
            onDone = next,
            onSkip = next.takeIf { route.shoppingListPosition != null },
        )
    }
    entry<ConsumeRoute> { route ->
        BookingEntry(
            kind = BookingKind.CONSUME,
            preset = BookingPreset(
                productId = route.productId,
                locationId = route.locationId,
                stockId = route.stockId,
                opensScanner = route.opensScanner,
                barcode = route.barcode,
            ),
            route = route,
            dependencies = dependencies,
            navigator = navigator,
        )
    }
    entry<TransferRoute> { route ->
        BookingEntry(
            kind = BookingKind.TRANSFER,
            preset = BookingPreset(
                productId = route.productId,
                locationId = route.locationId,
                stockId = route.stockId,
                opensScanner = route.opensScanner,
                barcode = route.barcode,
            ),
            route = route,
            dependencies = dependencies,
            navigator = navigator,
        )
    }
    entry<InventoryRoute> { route ->
        BookingEntry(
            kind = BookingKind.INVENTORY,
            preset = BookingPreset(
                productId = route.productId,
                opensScanner = route.opensScanner,
                barcode = route.barcode,
            ),
            route = route,
            dependencies = dependencies,
            navigator = navigator,
        )
    }
}

/**
 * The page of [kind] opened with [preset]; [removeShoppingListItem] removes the item a purchase
 * puts into stock.
 */
internal fun bookingViewModel(
    kind: BookingKind,
    preset: BookingPreset,
    dependencies: StockDependencies,
    removeShoppingListItem: (suspend (Int) -> Unit)? = null,
) = BookingViewModel(
    kind = kind,
    masterData = dependencies.masterDataRepository,
    stock = dependencies.stockRepository,
    preset = preset,
    removeShoppingListItem = removeShoppingListItem,
    barcodeUsesAmount = {
        dependencies.behaviorSettings.settings.value?.barcodeUsesAmount != false
    },
    scanner = dependencies.scannerForms.fieldState(
        kind.scannerForm,
        hasValue = preset.productId != null,
        opensScanner = preset.opensScanner,
    ),
)

/**
 * The purchase after [route] of "Add all list items to stock": the first item of its queue
 * still on a shopping list (of [items]) with a product, null once none is left.
 */
internal fun nextShoppingListPurchase(
    route: PurchaseRoute,
    items: List<ShoppingListItem>,
): PurchaseRoute? {
    val count = route.shoppingListCount ?: return null
    val byId = items.associateBy { it.id }
    route.shoppingListQueue.forEachIndexed { index, itemId ->
        val item = byId[itemId] ?: return@forEachIndexed
        val productId = item.productId ?: return@forEachIndexed
        val queue = route.shoppingListQueue.drop(index + 1)
        return PurchaseRoute(
            productId = productId,
            amount = item.amount,
            quId = item.quId,
            shoppingListItemId = item.id,
            // Items gone meanwhile count as done
            shoppingListPosition = count - queue.size,
            shoppingListCount = count,
            shoppingListQueue = queue,
        )
    }
    return null
}

/**
 * The stock page of [route] beside the list it was opened from, with its own back button where
 * it lies on the page it came from.
 */
@Composable
private fun BookingEntry(
    kind: BookingKind,
    preset: BookingPreset,
    route: BookingRoute,
    dependencies: StockDependencies,
    navigator: Navigator,
    onDone: () -> Unit = navigator::goBack,
    onSkip: (() -> Unit)? = null,
) {
    val shoppingLists = dependencies.shoppingListRepository
    val pane = stockPagePane()
    BookingScreen(
        viewModel = viewModel {
            bookingViewModel(kind, preset, dependencies) { shoppingLists.deleteItem(it) }
        },
        actions = stockPageActions(dependencies, navigator),
        menuItems = if (pane == null) appMenuItems() else emptyList(),
        onBackClick = navigator::goBack,
        // Grocy's "Add as new product": the page chooses the product when it comes back
        onOpenProduct = { request ->
            navigator.navigate(
                ProductRoute(
                    productId = request.productId,
                    barcode = request.barcode,
                    name = request.name,
                    copyOf = request.copyOf,
                    returnsWhenSaved = true,
                    // Only the server's barcode lookup names a product
                    appliesPresets = request.productId != null,
                ),
            )
        },
        onDone = onDone,
        pane = pane,
        hasBackButton = hasBackButton(),
        onSkip = onSkip,
    )
}

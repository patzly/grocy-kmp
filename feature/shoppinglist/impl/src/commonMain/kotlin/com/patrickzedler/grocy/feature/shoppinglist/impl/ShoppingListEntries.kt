package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.design.component.DetailPlaceholder
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.forms.fieldState
import com.patrickzedler.grocy.core.forms.formFrame
import com.patrickzedler.grocy.core.model.scanner.ScannerForm
import com.patrickzedler.grocy.core.navigation.Navigator
import com.patrickzedler.grocy.core.navigation.detailPaneMetadata
import com.patrickzedler.grocy.core.navigation.listPaneMetadata
import com.patrickzedler.grocy.core.navigation.showsDetailBesideList
import com.patrickzedler.grocy.core.productcard.ProductLinks
import com.patrickzedler.grocy.core.productcard.StockPageActions
import com.patrickzedler.grocy.core.productcard.rememberStockPageActions
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_shopping_cart
import com.patrickzedler.grocy.core.resources.objects_select_hint
import com.patrickzedler.grocy.core.ui.appMenuItems
import com.patrickzedler.grocy.feature.masterdata.api.ProductRoute
import com.patrickzedler.grocy.feature.settings.api.ShoppingModeSettingsRoute
import com.patrickzedler.grocy.feature.shoppinglist.api.SHOPPING_LIST_SCENE
import com.patrickzedler.grocy.feature.shoppinglist.api.ShoppingListFormRoute
import com.patrickzedler.grocy.feature.shoppinglist.api.ShoppingListItemRoute
import com.patrickzedler.grocy.feature.shoppinglist.api.ShoppingListRoute
import com.patrickzedler.grocy.feature.shoppinglist.api.ShoppingModeRoute
import com.patrickzedler.grocy.feature.stock.api.PurchaseRoute
import com.patrickzedler.grocy.feature.stock.api.StockEntriesRoute
import com.patrickzedler.grocy.feature.stock.api.StockJournalRoute
import com.patrickzedler.grocy.feature.stock.api.StockJournalSummaryRoute
import com.patrickzedler.grocy.feature.stock.api.bookingRoute
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// List, item forms and list forms share one list-detail scene
/**
 * Grocy's shopping list with its item and list forms, which open beside it where the window is
 * wide enough.
 */
fun EntryProviderScope<NavKey>.shoppingListEntries(
    dependencies: ShoppingListDependencies,
    navigator: Navigator,
) {
    val repository = dependencies.masterDataRepository
    val shoppingLists = dependencies.shoppingListRepository

    entry<ShoppingListRoute>(
        metadata = listPaneMetadata(SHOPPING_LIST_SCENE) {
            DetailPlaceholder(
                icon = painterResource(Res.drawable.ic_rounded_shopping_cart),
                text = stringResource(Res.string.objects_select_hint),
            )
        },
    ) { route ->
        val language = appLanguage()
        ShoppingListScreen(
            viewModel = viewModel {
                ShoppingListViewModel(
                    listId = route.listId,
                    masterData = repository,
                    stock = dependencies.stockRepository,
                    shoppingLists = shoppingLists,
                    optionsRepository = dependencies.shoppingListOptions,
                    language = language,
                )
            },
            actions = stockPageActions(dependencies, navigator),
            links = ShoppingListLinks(
                onAddItemClick = { navigator.openDetail(ShoppingListItemRoute(listId = it)) },
                onItemClick = { navigator.openDetail(ShoppingListItemRoute(id = it)) },
                onNewListClick = { navigator.openDetail(ShoppingListFormRoute()) },
                onEditListClick = { navigator.openDetail(ShoppingListFormRoute(it)) },
                onShoppingModeClick = { navigator.navigate(ShoppingModeRoute()) },
                onPurchase = { purchase, progress ->
                    navigator.openDetail(
                        PurchaseRoute(
                            productId = purchase.productId,
                            amount = purchase.amount,
                            quId = purchase.quId,
                            shoppingListItemId = purchase.itemId,
                            shoppingListPosition = progress?.position,
                            shoppingListCount = progress?.count,
                            shoppingListQueue = progress?.queue.orEmpty(),
                        ),
                    )
                },
            ),
            menuItems = appMenuItems(),
            onBackClick = { navigator.goBack(from = route) },
            selectedItemId = when (val detail = navigator.currentRoute) {
                is ShoppingListItemRoute -> detail.id
                // The item being added to stock beside the list
                is PurchaseRoute -> detail.shoppingListItemId
                else -> null
            },
            isBesideDetail = showsDetailBesideList(),
        )
    }

    // Beside the list it was opened from, the shopping list or the start screen
    entry<ShoppingModeRoute> { route ->
        val language = appLanguage()
        ShoppingModeScreen(
            viewModel = viewModel {
                ShoppingModeViewModel(
                    listId = route.listId,
                    masterData = repository,
                    stock = dependencies.stockRepository,
                    shoppingLists = shoppingLists,
                    optionsRepository = dependencies.shoppingListOptions,
                    settingsRepository = dependencies.shoppingModeSettings,
                    language = language,
                )
            },
            onCloseClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
            onSettingsClick = {
                navigator.navigate(ShoppingModeSettingsRoute(inSettings = false))
            },
        )
    }

    entry<ShoppingListItemRoute>(metadata = detailPaneMetadata(SHOPPING_LIST_SCENE)) { route ->
        ShoppingListItemScreen(
            viewModel = viewModel {
                ShoppingListItemViewModel(
                    id = route.id,
                    presetListId = route.listId,
                    presetProductId = route.productId,
                    masterData = repository,
                    shoppingLists = shoppingLists,
                    scanner = {
                        dependencies.scannerForms
                            .fieldState(ScannerForm.SHOPPING_LIST_ITEM, hasValue = it)
                    },
                    unknownProductAsNote = {
                        dependencies.shoppingModeSettings.settings.value
                            ?.unknownProductAsNote == true
                    },
                )
            },
            frame = formFrame(
                navigator = navigator,
                route = route,
                entity = MasterDataRepository.SHOPPING_LIST,
                repository = repository,
            ) { ShoppingListItemRoute(it) },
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
        )
    }

    entry<ShoppingListFormRoute>(metadata = detailPaneMetadata(SHOPPING_LIST_SCENE)) { route ->
        ShoppingListFormScreen(
            viewModel = viewModel {
                ShoppingListFormViewModel(route.id, repository, shoppingLists)
            },
            frame = formFrame(
                navigator = navigator,
                route = route,
                entity = ShoppingListRepository.SHOPPING_LISTS,
                repository = repository,
            ) { ShoppingListFormRoute(it) },
        )
    }
}

/** The product overview, shopping list and labels; the product's pages open on their own. */
@Composable
private fun stockPageActions(
    dependencies: ShoppingListDependencies,
    navigator: Navigator,
): StockPageActions = rememberStockPageActions(
    masterData = dependencies.masterDataRepository,
    stock = dependencies.stockRepository,
    shoppingLists = dependencies.shoppingListRepository,
    links = ProductLinks(
        onEditClick = { navigator.navigate(ProductRoute(it)) },
        onStockEntriesClick = { navigator.navigate(StockEntriesRoute(it)) },
        onStockJournalClick = { navigator.navigate(StockJournalRoute(it)) },
        onStockJournalSummaryClick = { navigator.navigate(StockJournalSummaryRoute(it)) },
        onBookingClick = { id, kind -> navigator.navigate(bookingRoute(kind, id)) },
    ),
)

// The app language, a change restarts the app, so ViewModels keep it
@Composable
private fun appLanguage(): String = LocalLocale.current.toLanguageTag()

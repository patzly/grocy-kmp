package com.patrickzedler.grocy.feature.masterdata.impl

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.design.component.DetailPlaceholder
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.forms.ObjectActionEvent
import com.patrickzedler.grocy.core.forms.ObjectActionsViewModel
import com.patrickzedler.grocy.core.forms.formFrame
import com.patrickzedler.grocy.core.navigation.DetailRoute
import com.patrickzedler.grocy.core.navigation.Navigator
import com.patrickzedler.grocy.core.navigation.Route
import com.patrickzedler.grocy.core.navigation.detailPaneMetadata
import com.patrickzedler.grocy.core.navigation.hasBackButton
import com.patrickzedler.grocy.core.navigation.listPaneMetadata
import com.patrickzedler.grocy.core.navigation.showsDetailBesideList
import com.patrickzedler.grocy.core.productcard.LabelPrintViewModel
import com.patrickzedler.grocy.core.productcard.ProductLinks
import com.patrickzedler.grocy.core.productcard.StockPageActions
import com.patrickzedler.grocy.core.productcard.rememberStockPageActions
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.objects_select_hint
import com.patrickzedler.grocy.core.ui.appMenuItems
import com.patrickzedler.grocy.feature.masterdata.api.BatteriesRoute
import com.patrickzedler.grocy.feature.masterdata.api.BatteryRoute
import com.patrickzedler.grocy.feature.masterdata.api.ChoreRoute
import com.patrickzedler.grocy.feature.masterdata.api.ChoresRoute
import com.patrickzedler.grocy.feature.masterdata.api.LocationRoute
import com.patrickzedler.grocy.feature.masterdata.api.LocationsRoute
import com.patrickzedler.grocy.feature.masterdata.api.MasterDataRoute
import com.patrickzedler.grocy.feature.masterdata.api.ProductGroupRoute
import com.patrickzedler.grocy.feature.masterdata.api.ProductGroupsRoute
import com.patrickzedler.grocy.feature.masterdata.api.ProductRoute
import com.patrickzedler.grocy.feature.masterdata.api.ProductsRoute
import com.patrickzedler.grocy.feature.masterdata.api.QuantityUnitRoute
import com.patrickzedler.grocy.feature.masterdata.api.QuantityUnitsRoute
import com.patrickzedler.grocy.feature.masterdata.api.StoreRoute
import com.patrickzedler.grocy.feature.masterdata.api.StoresRoute
import com.patrickzedler.grocy.feature.masterdata.api.TaskCategoriesRoute
import com.patrickzedler.grocy.feature.masterdata.api.TaskCategoryRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserPermissionsRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserentitiesRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserentityRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserfieldRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserfieldsRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserobjectRoute
import com.patrickzedler.grocy.feature.masterdata.api.UserobjectsRoute
import com.patrickzedler.grocy.feature.masterdata.api.UsersRoute
import com.patrickzedler.grocy.feature.masterdata.impl.barcode.ProductBarcodesViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.conversion.ConversionsViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.objects.ChoreScreen
import com.patrickzedler.grocy.feature.masterdata.impl.objects.ChoreViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.objects.ObjectListKind
import com.patrickzedler.grocy.feature.masterdata.impl.objects.ObjectListScreen
import com.patrickzedler.grocy.feature.masterdata.impl.objects.ObjectListViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.objects.SimpleObjectScreen
import com.patrickzedler.grocy.feature.masterdata.impl.objects.SimpleObjectViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.objects.UserentityScreen
import com.patrickzedler.grocy.feature.masterdata.impl.objects.UserentityViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.objects.UserfieldScreen
import com.patrickzedler.grocy.feature.masterdata.impl.objects.UserfieldViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.objects.entity
import com.patrickzedler.grocy.feature.masterdata.impl.objects.icon
import com.patrickzedler.grocy.feature.masterdata.impl.product.ProductRelated
import com.patrickzedler.grocy.feature.masterdata.impl.product.ProductScreen
import com.patrickzedler.grocy.feature.masterdata.impl.product.ProductViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.product.productFactsTexts
import com.patrickzedler.grocy.feature.masterdata.impl.products.ProductsScreen
import com.patrickzedler.grocy.feature.masterdata.impl.products.ProductsViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.userobjects.UserobjectScreen
import com.patrickzedler.grocy.feature.masterdata.impl.userobjects.UserobjectViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.userobjects.UserobjectsScreen
import com.patrickzedler.grocy.feature.masterdata.impl.userobjects.UserobjectsViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.users.UserPermissionsScreen
import com.patrickzedler.grocy.feature.masterdata.impl.users.UserPermissionsViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.users.UserScreen
import com.patrickzedler.grocy.feature.masterdata.impl.users.UserViewModel
import com.patrickzedler.grocy.feature.settings.api.GrocySettingsRoute
import com.patrickzedler.grocy.feature.settings.api.SettingsRoute
import com.patrickzedler.grocy.feature.settings.api.StockSettingsRoute
import com.patrickzedler.grocy.feature.start.api.StartRoute
import com.patrickzedler.grocy.feature.stock.api.StockEntriesRoute
import com.patrickzedler.grocy.feature.stock.api.StockJournalRoute
import com.patrickzedler.grocy.feature.stock.api.StockJournalSummaryRoute
import com.patrickzedler.grocy.feature.stock.api.bookingRoute
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

fun EntryProviderScope<NavKey>.masterDataEntries(
    dependencies: MasterDataDependencies,
    navigator: Navigator,
) {
    val repository = dependencies.masterDataRepository
    // Opens the userfields of an entity, like Grocy's "Configure userfields"
    val openUserfields = { entity: String -> navigator.navigate(UserfieldsRoute(entity)) }

    // Beside the start screen a category's list still opens as screen of its own with its forms
    entry<MasterDataRoute>(metadata = detailPaneMetadata(StartRoute)) {
        val isBesideList = showsDetailBesideList()
        MasterDataScreen(
            // Beside the start screen its bar has the app menu
            menuItems = if (isBesideList) emptyList() else appMenuItems(),
            viewModel = viewModel { MasterDataViewModel(repository, dependencies.serverConfig) },
            onBackClick = navigator::goBack,
            onCategoryClick = { category -> navigator.navigate(category.route) },
            pane = ScreenPane.Detail.takeIf { isBesideList },
        )
    }

    entry<ProductsRoute>(
        metadata = listPaneMetadata(ProductsRoute) {
            SelectHint(MasterDataCategory.PRODUCTS.icon)
        },
    ) { route ->
        val isBesideDetail = showsDetailBesideList()
        val language = appLanguage()
        ProductsScreen(
            menuItems = appMenuItems(),
            viewModel = viewModel { ProductsViewModel(repository, language = language) },
            actions = stockPageActions(dependencies, navigator),
            objectActions = viewModel {
                ObjectActionsViewModel(MasterDataRepository.PRODUCTS, repository)
            },
            selectedId = (navigator.currentRoute as? ProductRoute)?.productId,
            isBesideDetail = isBesideDetail,
            onBackClick = { navigator.goBack(from = route) },
            onProductClick = { id -> navigator.openDetail(ProductRoute(id)) },
            onAddClick = { navigator.openDetail(ProductRoute()) },
            onConfigureUserfieldsClick = { openUserfields(MasterDataRepository.PRODUCTS) },
            // Grocy's button leads to the stock settings, its presets first; wide windows show
            // them like the settings do, beside the categories as page of Grocy's settings
            onPresetsClick = {
                if (isBesideDetail) {
                    navigator.navigateAll(
                        listOf(
                            SettingsRoute,
                            GrocySettingsRoute,
                            StockSettingsRoute(inSettings = true, backLeavesSettings = true),
                        ),
                    )
                } else {
                    navigator.navigate(StockSettingsRoute())
                }
            },
            onActionDone = listActionDone(navigator, ::ProductRoute, copy = null) {
                (it as? ProductRoute)?.productId
            },
        )
    }

    entry<ProductRoute>(metadata = detailPaneMetadata(ProductsRoute)) { route ->
        val language = appLanguage()
        ProductScreen(
            viewModel = viewModel {
                ProductViewModel(
                    productId = route.productId,
                    repository = repository,
                    barcode = route.barcode,
                    presetName = route.name,
                    copyOf = route.copyOf,
                    appliesPresets = route.appliesPresets,
                    returnsWhenSaved = route.returnsWhenSaved,
                    productFacts = dependencies.productFactsRepository,
                    language = language,
                    factsTexts = productFactsTexts(),
                )
            },
            frame = formFrame(navigator, route, MasterDataRepository.PRODUCTS, repository) {
                ProductRoute(it)
            },
            related = ProductRelated(
                barcodes = viewModel {
                    ProductBarcodesViewModel(
                        repository = repository,
                        language = language,
                        scannerForms = dependencies.scannerForms,
                    )
                },
                barcodeActions = viewModel(key = "barcodeActions") {
                    ObjectActionsViewModel(MasterDataRepository.PRODUCT_BARCODES, repository)
                },
                conversions = viewModel { ConversionsViewModel(repository, language = language) },
                conversionActions = viewModel(key = "conversionActions") {
                    ObjectActionsViewModel(MasterDataRepository.QU_CONVERSIONS, repository)
                },
                labels = viewModel { LabelPrintViewModel(dependencies.stockRepository) },
                onStockEntriesClick = { navigator.navigate(StockEntriesRoute(it)) },
                onStockJournalClick = { navigator.navigate(StockJournalRoute(it)) },
            ),
        )
    }

    simpleObjectEntries<LocationsRoute, LocationRoute>(
        kind = ObjectListKind.LOCATIONS,
        detail = ::LocationRoute,
        detailId = LocationRoute::id,
        repository = repository,
        navigator = navigator,
    )
    simpleObjectEntries<StoresRoute, StoreRoute>(
        kind = ObjectListKind.STORES,
        detail = ::StoreRoute,
        detailId = StoreRoute::id,
        repository = repository,
        navigator = navigator,
    )
    simpleObjectEntries<QuantityUnitsRoute, QuantityUnitRoute>(
        kind = ObjectListKind.QUANTITY_UNITS,
        detail = ::QuantityUnitRoute,
        detailId = QuantityUnitRoute::id,
        repository = repository,
        navigator = navigator,
    )
    simpleObjectEntries<ProductGroupsRoute, ProductGroupRoute>(
        kind = ObjectListKind.PRODUCT_GROUPS,
        detail = ::ProductGroupRoute,
        detailId = ProductGroupRoute::id,
        repository = repository,
        navigator = navigator,
    )
    simpleObjectEntries<BatteriesRoute, BatteryRoute>(
        kind = ObjectListKind.BATTERIES,
        detail = ::BatteryRoute,
        detailId = BatteryRoute::id,
        repository = repository,
        navigator = navigator,
        copy = { BatteryRoute(copyOf = it) },
        copyOf = BatteryRoute::copyOf,
    )
    simpleObjectEntries<TaskCategoriesRoute, TaskCategoryRoute>(
        kind = ObjectListKind.TASK_CATEGORIES,
        detail = ::TaskCategoryRoute,
        detailId = TaskCategoryRoute::id,
        repository = repository,
        navigator = navigator,
    )

    objectListEntry<ChoresRoute, ChoreRoute>(
        kind = ObjectListKind.CHORES,
        detail = { ChoreRoute(it) },
        detailId = ChoreRoute::id,
        repository = repository,
        navigator = navigator,
        copy = { ChoreRoute(copyOf = it) },
    )
    entry<ChoreRoute>(metadata = detailPaneMetadata(ObjectListKind.CHORES)) { route ->
        ChoreScreen(
            viewModel = viewModel { ChoreViewModel(route.id, repository, copyOf = route.copyOf) },
            frame = formFrame(
                navigator = navigator,
                route = route,
                entity = MasterDataRepository.CHORES,
                repository = repository,
                copy = { ChoreRoute(copyOf = it) },
            ) { ChoreRoute(it) },
            onConfigureUserfieldsClick = openUserfields,
        )
    }

    entry<UserfieldsRoute>(
        metadata = listPaneMetadata(ObjectListKind.USERFIELDS) {
            SelectHint(MasterDataCategory.USERFIELDS.icon)
        },
    ) { route ->
        ObjectListScreen(
            menuItems = appMenuItems(),
            viewModel = viewModel {
                ObjectListViewModel(ObjectListKind.USERFIELDS, repository, entity = route.entity)
            },
            objectActions = viewModel {
                ObjectActionsViewModel(MasterDataRepository.USERFIELDS, repository)
            },
            selectedId = (navigator.currentRoute as? UserfieldRoute)?.id,
            isBesideDetail = showsDetailBesideList(),
            onBackClick = { navigator.goBack(from = route) },
            onObjectClick = { id -> navigator.openDetail(UserfieldRoute(id)) },
            // A new userfield belongs to the filtered entity, like in Grocy
            onAddClick = { navigator.openDetail(UserfieldRoute(entity = route.entity)) },
            onConfigureUserfieldsClick = openUserfields,
            onShowUserobjectsClick = { navigator.navigate(UserobjectsRoute(it)) },
            onActionDone = listActionDone(navigator, { UserfieldRoute(it) }, copy = null) {
                (it as? UserfieldRoute)?.id
            },
        )
    }
    entry<UserfieldRoute>(metadata = detailPaneMetadata(ObjectListKind.USERFIELDS)) { route ->
        UserfieldScreen(
            viewModel = viewModel { UserfieldViewModel(route.id, route.entity, repository) },
            frame = formFrame(navigator, route, MasterDataRepository.USERFIELDS, repository) {
                UserfieldRoute(it)
            },
        )
    }


    objectListEntry<UserentitiesRoute, UserentityRoute>(
        kind = ObjectListKind.USERENTITIES,
        detail = ::UserentityRoute,
        detailId = UserentityRoute::id,
        repository = repository,
        navigator = navigator,
    )
    entry<UserobjectsRoute>(
        metadata = listPaneMetadata(USEROBJECTS_SCENE) {
            SelectHint(MasterDataCategory.USERENTITIES.icon)
        },
    ) { route ->
        UserobjectsScreen(
            viewModel = viewModel { UserobjectsViewModel(route.entity, repository) },
            objectActions = viewModel {
                ObjectActionsViewModel(MasterDataRepository.USEROBJECTS, repository)
            },
            menuItems = appMenuItems(),
            selectedId = (navigator.currentRoute as? UserobjectRoute)?.id,
            isBesideDetail = showsDetailBesideList(),
            onBackClick = { navigator.goBack(from = route) },
            onObjectClick = { navigator.openDetail(UserobjectRoute(route.entity, it)) },
            onAddClick = { navigator.openDetail(UserobjectRoute(route.entity)) },
            onConfigureFieldsClick = {
                openUserfields(MasterDataRepository.USERENTITY_PREFIX + route.entity)
            },
            onActionDone = listActionDone(
                navigator,
                detail = { UserobjectRoute(route.entity, it) },
                copy = null,
            ) { (it as? UserobjectRoute)?.id },
        )
    }
    entry<UserobjectRoute>(metadata = detailPaneMetadata(USEROBJECTS_SCENE)) { route ->
        UserobjectScreen(
            viewModel = viewModel { UserobjectViewModel(route.entity, route.id, repository) },
            frame = formFrame(navigator, route, MasterDataRepository.USEROBJECTS, repository) {
                UserobjectRoute(route.entity, it)
            },
            onConfigureFieldsClick = {
                openUserfields(MasterDataRepository.USERENTITY_PREFIX + route.entity)
            },
        )
    }
    // Grocy's users page, which its settings menu opens, not the master data menu
    objectListEntry<UsersRoute, UserRoute>(
        kind = ObjectListKind.USERS,
        detail = { UserRoute(it) },
        detailId = UserRoute::id,
        repository = repository,
        navigator = navigator,
        onPermissionsClick = { navigator.openDetail(UserPermissionsRoute(it)) },
    )
    entry<UserPermissionsRoute>(metadata = detailPaneMetadata(ObjectListKind.USERS)) { route ->
        UserPermissionsScreen(
            viewModel = viewModel { UserPermissionsViewModel(route.id, repository) },
            menuItems = appMenuItems(),
            hasBackButton = hasBackButton(),
            onBackClick = navigator::goBack,
            pane = ScreenPane.Detail.takeIf { showsDetailBesideList() },
        )
    }
    entry<UserRoute>(metadata = detailPaneMetadata(ObjectListKind.USERS)) { route ->
        UserScreen(
            viewModel = viewModel { UserViewModel(route.id, route.changePassword, repository) },
            frame = formFrame(navigator, route, MasterDataRepository.USERS, repository) {
                UserRoute(it)
            },
            onConfigureUserfieldsClick = openUserfields,
        )
    }
    entry<UserentityRoute>(metadata = detailPaneMetadata(ObjectListKind.USERENTITIES)) { route ->
        UserentityScreen(
            viewModel = viewModel { UserentityViewModel(route.id, repository) },
            frame = formFrame(navigator, route, MasterDataRepository.USERENTITIES, repository) {
                UserentityRoute(it)
            },
            onConfigureFieldsClick = openUserfields,
        )
    }
}

/** List and form of a location, store, quantity unit, product group, battery or category. */
private inline fun <reified L : Route, reified D : DetailRoute> EntryProviderScope<NavKey>
    .simpleObjectEntries(
    kind: ObjectListKind,
    noinline detail: (id: Int?) -> D,
    noinline detailId: (D) -> Int?,
    repository: MasterDataRepository,
    navigator: Navigator,
    noinline copy: ((copyOf: Int) -> D)? = null,
    noinline copyOf: (D) -> Int? = { null },
) {
    objectListEntry<L, D>(kind, detail, detailId, repository, navigator, copy = copy)
    entry<D>(metadata = detailPaneMetadata(kind)) { route ->
        // Grocy asks for a unit's plural forms in languages with more than two
        val language = appLanguage()
        SimpleObjectScreen(
            viewModel = viewModel {
                SimpleObjectViewModel(
                    kind,
                    detailId(route),
                    repository,
                    language,
                    copyOf = copyOf(route),
                )
            },
            frame = formFrame(navigator, route, kind.entity, repository, copy, detail = detail),
            onConfigureUserfieldsClick = { navigator.navigate(UserfieldsRoute(it)) },
            // A quantity unit's form has its default conversions
            conversions = if (kind == ObjectListKind.QUANTITY_UNITS) {
                viewModel { ConversionsViewModel(repository, language = language) }
            } else {
                null
            },
            conversionActions = if (kind == ObjectListKind.QUANTITY_UNITS) {
                viewModel(key = "conversionActions") {
                    ObjectActionsViewModel(MasterDataRepository.QU_CONVERSIONS, repository)
                }
            } else {
                null
            },
        )
    }
}

/** The list of [kind], whose objects open as [D] beside it where the window allows. */
private inline fun <reified L : Route, reified D : DetailRoute> EntryProviderScope<NavKey>
    .objectListEntry(
    kind: ObjectListKind,
    noinline detail: (id: Int?) -> D,
    noinline detailId: (D) -> Int?,
    repository: MasterDataRepository,
    navigator: Navigator,
    noinline onPermissionsClick: (userId: Int) -> Unit = {},
    noinline copy: ((copyOf: Int) -> D)? = null,
) {
    entry<L>(metadata = listPaneMetadata(kind) { SelectHint(kind.icon) }) { route ->
        ObjectListScreen(
            menuItems = appMenuItems(),
            viewModel = viewModel { ObjectListViewModel(kind, repository) },
            objectActions = viewModel { ObjectActionsViewModel(kind.entity, repository) },
            selectedId = (navigator.currentRoute as? D)?.let(detailId),
            isBesideDetail = showsDetailBesideList(),
            onBackClick = { navigator.goBack(from = route) },
            onObjectClick = { id -> navigator.openDetail(detail(id)) },
            onAddClick = { navigator.openDetail(detail(null)) },
            onConfigureUserfieldsClick = { navigator.navigate(UserfieldsRoute(it)) },
            onShowUserobjectsClick = { navigator.navigate(UserobjectsRoute(it)) },
            onActionDone = listActionDone(navigator, detail, copy) {
                (it as? D)?.let(detailId)
            },
            onPermissionsClick = onPermissionsClick,
        )
    }
}

/**
 * After an action in a list item's menu: closes the details of an object that is gone (deleted,
 * or merged into another), opens a copy like Grocy, or the form of a copy to save as [copy].
 *
 * @param shownId the object of the route shown on top, null for other routes.
 */
private fun listActionDone(
    navigator: Navigator,
    detail: (id: Int) -> DetailRoute,
    copy: ((copyOf: Int) -> DetailRoute)?,
    shownId: (NavKey) -> Int?,
): (ObjectActionEvent) -> Unit = { event ->
    val shown = shownId(navigator.currentRoute)
    when (event) {
        is ObjectActionEvent.Deleted -> if (shown == event.id) navigator.goBack()
        is ObjectActionEvent.Merged -> if (shown == event.removeId) navigator.goBack()
        is ObjectActionEvent.Copied -> navigator.openDetail(detail(event.id))
        is ObjectActionEvent.CopyRequested -> copy?.let { navigator.openDetail(it(event.id)) }
        else -> Unit
    }
}

/** The product overview of the products with what it opens, the form as detail beside them. */
@Composable
private fun stockPageActions(
    dependencies: MasterDataDependencies,
    navigator: Navigator,
): StockPageActions = rememberStockPageActions(
    masterData = dependencies.masterDataRepository,
    stock = dependencies.stockRepository,
    shoppingLists = dependencies.shoppingListRepository,
    links = ProductLinks(
        onEditClick = { navigator.openDetail(ProductRoute(it)) },
        onStockEntriesClick = { navigator.navigate(StockEntriesRoute(it)) },
        onStockJournalClick = { navigator.navigate(StockJournalRoute(it)) },
        onStockJournalSummaryClick = { navigator.navigate(StockJournalSummaryRoute(it)) },
        onBookingClick = { id, kind -> navigator.navigate(bookingRoute(kind, id)) },
    ),
)

// The app language, a change restarts the app, so ViewModels keep it
@Composable
private fun appLanguage(): String = LocalLocale.current.toLanguageTag()

// Every userentity's page is the same scene, only one is open at a time
private const val USEROBJECTS_SCENE = "userobjects"

/** The detail pane beside a list until an item is chosen. */
@Composable
private fun SelectHint(icon: DrawableResource) {
    DetailPlaceholder(
        icon = painterResource(icon),
        text = stringResource(Res.string.objects_select_hint),
    )
}

/** The list a category of Grocy's "Manage master data" menu opens. */
private val MasterDataCategory.route: Route
    get() = when (this) {
        MasterDataCategory.PRODUCTS -> ProductsRoute
        MasterDataCategory.LOCATIONS -> LocationsRoute
        MasterDataCategory.STORES -> StoresRoute
        MasterDataCategory.QUANTITY_UNITS -> QuantityUnitsRoute
        MasterDataCategory.PRODUCT_GROUPS -> ProductGroupsRoute
        MasterDataCategory.CHORES -> ChoresRoute
        MasterDataCategory.BATTERIES -> BatteriesRoute
        MasterDataCategory.TASK_CATEGORIES -> TaskCategoriesRoute
        MasterDataCategory.USERFIELDS -> UserfieldsRoute()
        MasterDataCategory.USERENTITIES -> UserentitiesRoute
    }

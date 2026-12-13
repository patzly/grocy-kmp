package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_add
import com.patrickzedler.grocy.core.resources.ic_rounded_mic
import com.patrickzedler.grocy.core.resources.ic_rounded_sync
import com.patrickzedler.grocy.core.resources.ic_rounded_sync_problem
import com.patrickzedler.grocy.core.resources.ic_rounded_tune
import com.patrickzedler.grocy.core.resources.shopping_list_group_done
import com.patrickzedler.grocy.core.resources.shopping_list_ungrouped
import com.patrickzedler.grocy.core.resources.shopping_mode_settings
import com.patrickzedler.grocy.core.resources.stock_overview_group_not_set
import com.patrickzedler.grocy.core.resources.sync_not_sent
import com.patrickzedler.grocy.core.resources.sync_sending
import com.patrickzedler.grocy.core.resources.wear_add_input
import com.patrickzedler.grocy.core.resources.wear_list_empty
import com.patrickzedler.grocy.core.wear.WearAddViewModel
import com.patrickzedler.grocy.core.wear.WearDueDetailViewModel
import com.patrickzedler.grocy.core.wear.WearDueListViewModel
import com.patrickzedler.grocy.core.wear.WearDueProductsViewModel
import com.patrickzedler.grocy.core.wear.WearMealEntryViewModel
import com.patrickzedler.grocy.core.wear.WearMealPlanViewModel
import com.patrickzedler.grocy.core.wear.WearPendingViewModel
import com.patrickzedler.grocy.core.wear.WearProductViewModel
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearShoppingGroupTitle
import com.patrickzedler.grocy.core.wear.WearShoppingItem
import com.patrickzedler.grocy.core.wear.WearShoppingState
import com.patrickzedler.grocy.core.wear.WearState
import com.patrickzedler.grocy.core.wear.WearTaskViewModel
import com.patrickzedler.grocy.core.wear.WearTasksViewModel
import com.patrickzedler.grocy.core.wear.WearViewModel
import com.patrickzedler.grocy.core.wear.WearWidgetTarget
import com.patrickzedler.grocy.core.wear.ambientItems
import com.patrickzedler.grocy.core.wear.keepsSplash
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The watch app: the login until there is one, then the start page and its areas; [widgetTarget]
 * opens what a widget was tapped on, above the start page.
 */
@Composable
fun WearApp(
    graph: WearGraph,
    widgetTarget: StateFlow<WearWidgetTarget?>,
    onWidgetTargetOpened: () -> Unit,
    onContentReady: () -> Unit = {},
) {
    val viewModel = viewModel {
        WearViewModel(
            auth = graph.auth,
            shopping = graph.shoppingList,
            home = graph.home,
            sync = graph.sync,
            phone = graph.phone,
            savedState = createSavedStateHandle(),
        )
    }
    val pendingViewModel = viewModel { WearPendingViewModel(graph.pending) }
    // Shared by the page of what was said and the page of its amount
    val addViewModel = viewModel { WearAddViewModel(graph.shoppingAdd, createSavedStateHandle()) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    LaunchedEffect(state) { if (!keepsSplash(state)) onContentReady() }

    LifecycleResumeEffect(viewModel) {
        viewModel.onStart()
        onPauseOrDispose {}
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.syncWhileShown() }
    }
    graph.localNetworkGate?.let { WearLocalNetworkPrompt(it) }

    GrocyWearTheme {
        WearCertificatePrompt(graph.certificateGate)
        AppScaffold {
            val backStack = rememberNavBackStack(HomeRoute)
            val isLoggedIn = state is WearState.LoggedIn
            // A logout on the phone leaves nothing of the former login open
            LaunchedEffect(isLoggedIn) {
                if (!isLoggedIn) backStack.retainAll { it == HomeRoute || it == ManualLoginRoute }
            }
            val loggedIn = state as? WearState.LoggedIn
            val shopping = loggedIn?.shopping ?: WearShoppingState()
            val target by widgetTarget.collectAsStateWithLifecycle()
            LaunchedEffect(target, isLoggedIn) {
                val opened = target ?: return@LaunchedEffect
                if (!isLoggedIn) return@LaunchedEffect
                // Swiping back from it leads to the start page
                backStack.retainAll { it == HomeRoute }
                backStack.addAll(opened.routes())
                onWidgetTargetOpened()
            }
            val navigate: (NavKey) -> Unit = { backStack.add(it) }
            val goBack: () -> Unit = { backStack.removeLastOrNull() }
            val inputLabel = stringResource(Res.string.wear_add_input)
            val addInput = rememberRemoteInput { text ->
                if (text.isNotBlank()) {
                    addViewModel.start(text)
                    navigate(AddRoute)
                }
            }
            val onAddClick = { addInput(inputLabel) }

            NavDisplay(
                backStack = backStack,
                onBack = goBack,
                entryDecorators = listOf(
                    // Keeps rememberSaveable state per entry
                    rememberSaveableStateHolderNavEntryDecorator(),
                    // Scopes each ViewModel to its entry, cleared when the entry leaves
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                // Swiping right goes back, as everywhere on Wear OS
                sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
                entryProvider = entryProvider {
                    entry<HomeRoute> {
                        when (val current = state) {
                            WearState.Loading -> Loading()
                            WearState.LoggedOut -> WaitingForPhoneScreen(
                                viewModel = viewModel,
                                onManualClick = { navigate(ManualLoginRoute) },
                            )
                            // Nothing but the list left: it opens directly, like before
                            is WearState.LoggedIn -> if (current.home.isOnlyShoppingList) {
                                ShoppingListScreen(
                                    state = current.shopping,
                                    onListClick = { navigate(ListChoiceRoute) },
                                    onDoneChange = viewModel::setDone,
                                    onAddClick = onAddClick,
                                    onOptionsClick = { navigate(OptionsRoute) },
                                )
                            } else {
                                WearHomeScreen(
                                    state = current.home,
                                    pendingViewModel = pendingViewModel,
                                    isRefreshing = isRefreshing,
                                    onSectionClick = { section -> navigate(section.route()) },
                                    onPendingClick = { navigate(PendingRoute) },
                                    onReloadClick = viewModel::refreshNow,
                                )
                            }
                        }
                    }
                    entry<ShoppingListRoute> {
                        ShoppingListScreen(
                            state = shopping,
                            onListClick = { navigate(ListChoiceRoute) },
                            onDoneChange = viewModel::setDone,
                            onAddClick = onAddClick,
                            onOptionsClick = { navigate(OptionsRoute) },
                        )
                    }
                    entry<AddRoute> {
                        WearAddScreen(
                            viewModel = addViewModel,
                            onAmountClick = { navigate(AddAmountRoute) },
                            onAdded = {
                                backStack.removeAll { it == AddRoute || it == AddAmountRoute }
                            },
                        )
                    }
                    entry<AddAmountRoute> { WearAddAmountScreen(addViewModel) }
                    entry<ListChoiceRoute> {
                        ListChoiceScreen(
                            state = shopping,
                            onListClick = { id ->
                                viewModel.selectList(id)
                                goBack()
                            },
                        )
                    }
                    entry<OptionsRoute> {
                        WearOptionsScreen(
                            state = shopping,
                            isRefreshing = isRefreshing,
                            onReloadClick = viewModel::refreshNow,
                            onAutoSyncChange = viewModel::setAutoSync,
                            onDoneItemsLastChange = viewModel::setDoneItemsLast,
                            onOptionClick = { navigate(OptionRoute(it)) },
                        )
                    }
                    entry<OptionRoute> { route ->
                        when (route.option) {
                            WearOption.GROUPING ->
                                WearGroupingScreen(shopping, viewModel::setGrouping)
                            WearOption.STATUS -> WearStatusScreen(shopping, viewModel::setStatus)
                            WearOption.SYNC_INTERVAL ->
                                WearSyncIntervalScreen(shopping, viewModel::setSyncInterval)
                        }
                    }
                    entry<PendingRoute> { WearPendingScreen(pendingViewModel) }
                    entry<ChoresRoute> {
                        WearDueListScreen(
                            kind = WearDueKind.CHORES,
                            viewModel = viewModel { WearDueListViewModel(graph.chores) },
                            onItemClick = { id, name -> navigate(ChoreRoute(id, name)) },
                        )
                    }
                    entry<ChoreRoute> { route ->
                        WearDueDetailScreen(
                            kind = WearDueKind.CHORES,
                            title = route.name,
                            viewModel = viewModel {
                                WearDueDetailViewModel(graph.chores, route.id)
                            },
                        )
                    }
                    entry<TasksRoute> {
                        WearTasksScreen(
                            viewModel = viewModel { WearTasksViewModel(graph.tasks) },
                            onTaskClick = { id, name -> navigate(TaskRoute(id, name)) },
                        )
                    }
                    entry<TaskRoute> { route ->
                        WearTaskScreen(
                            viewModel = viewModel { WearTaskViewModel(graph.tasks, route.id) },
                            title = route.name,
                        )
                    }
                    entry<DueProductsRoute> {
                        WearDueProductsScreen(
                            viewModel = viewModel { WearDueProductsViewModel(graph.dueProducts) },
                            onProductClick = { id, name -> navigate(ProductRoute(id, name)) },
                        )
                    }
                    entry<ProductRoute> { route ->
                        WearProductScreen(
                            viewModel = viewModel {
                                WearProductViewModel(graph.dueProducts, route.id)
                            },
                            title = route.name,
                        )
                    }
                    entry<MealPlanRoute> {
                        WearMealPlanScreen(
                            viewModel = viewModel { WearMealPlanViewModel(graph.mealPlanPages) },
                            onEntryClick = { id, name -> navigate(MealEntryRoute(id, name)) },
                        )
                    }
                    entry<MealEntryRoute> { route ->
                        WearMealEntryScreen(
                            viewModel = viewModel {
                                WearMealEntryViewModel(graph.mealPlanPages, route.id)
                            },
                            title = route.name,
                            onCookClick = { navigate(CookingRoute(route.id)) },
                        )
                    }
                    entry<CookingRoute> { route ->
                        WearCookingScreen(
                            viewModel { WearMealEntryViewModel(graph.mealPlanPages, route.id) },
                        )
                    }
                    entry<BatteriesRoute> {
                        WearDueListScreen(
                            kind = WearDueKind.BATTERIES,
                            viewModel = viewModel { WearDueListViewModel(graph.batteries) },
                            onItemClick = { id, name -> navigate(BatteryRoute(id, name)) },
                        )
                    }
                    entry<BatteryRoute> { route ->
                        WearDueDetailScreen(
                            kind = WearDueKind.BATTERIES,
                            title = route.name,
                            viewModel = viewModel {
                                WearDueDetailViewModel(graph.batteries, route.id)
                            },
                        )
                    }
                    entry<ManualLoginRoute> {
                        ManualLoginScreen(
                            viewModel = viewModel,
                            isLoggedIn = isLoggedIn,
                            onDone = goBack,
                        )
                    }
                },
            )
        }
    }
}

/** Where a button of the start page leads. */
internal fun WearSection.route(): NavKey = when (this) {
    WearSection.SHOPPING_LIST -> ShoppingListRoute
    WearSection.CHORES -> ChoresRoute
    WearSection.TASKS -> TasksRoute
    WearSection.BATTERIES -> BatteriesRoute
    WearSection.DUE_PRODUCTS -> DueProductsRoute
    WearSection.MEAL_PLAN -> MealPlanRoute
}

/** The pages a widget's [WearWidgetTarget] opens above the start page: the area, then the item. */
internal fun WearWidgetTarget.routes(): List<NavKey> = listOfNotNull(
    section.route(),
    id?.let { id ->
        when (section) {
            WearSection.CHORES -> ChoreRoute(id)
            WearSection.TASKS -> TaskRoute(id)
            WearSection.BATTERIES -> BatteryRoute(id)
            WearSection.DUE_PRODUCTS -> ProductRoute(id)
            WearSection.MEAL_PLAN -> MealEntryRoute(id)
            WearSection.SHOPPING_LIST -> null
        }
    },
)

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/** The list, which stays on screen with the wrist down, showing what is still to buy. */
@Composable
private fun ShoppingListScreen(
    state: WearShoppingState,
    onListClick: () -> Unit,
    onDoneChange: (Int, Boolean) -> Unit,
    onAddClick: () -> Unit,
    onOptionsClick: () -> Unit,
) {
    AmbientAware(
        ambient = {
            AmbientShoppingList(
                name = state.lists.firstOrNull { it.id == state.listId }?.name.orEmpty(),
                items = state.ambientItems,
                empty = stringResource(Res.string.wear_list_empty),
            )
        },
    ) {
        ShoppingListContent(state, onListClick, onDoneChange, onAddClick, onOptionsClick)
    }
}

@Composable
private fun ShoppingListContent(
    state: WearShoppingState,
    onListClick: () -> Unit,
    onDoneChange: (Int, Boolean) -> Unit,
    onAddClick: () -> Unit,
    onOptionsClick: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val listName = state.lists.firstOrNull { it.id == state.listId }?.name.orEmpty()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            // Speaking is the fastest way to put something on the list from the wrist
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onAddClick()
                },
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_mic),
                    contentDescription = stringResource(Res.string.action_add),
                )
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item(key = "header") {
                if (state.lists.size > 1) {
                    // Several lists: the name is the way to the other ones
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onListClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        label = { Text(listName) },
                    )
                } else {
                    ListHeader(Modifier.transformedHeight(this, spec)) { Text(listName) }
                }
            }
            state.groups.forEach { group ->
                group.title?.let { title ->
                    item(key = "group-$title") {
                        ListSubHeader(
                            modifier = Modifier
                                .animateItem()
                                .transformedHeight(this, spec),
                        ) {
                            Text(groupTitle(title))
                        }
                    }
                }
                items(group.items, key = { it.id }) { item ->
                    ShoppingItem(
                        item = item,
                        onDoneChange = { onDoneChange(item.id, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                    )
                }
            }
            if (state.groups.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.wear_list_empty),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            // The list syncs by itself, so its end belongs to its options, as on the phone
            item(key = "options") {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onOptionsClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_tune),
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(Res.string.shopping_mode_settings)) },
                )
            }
        }
    }
}

@Composable
private fun groupTitle(title: WearShoppingGroupTitle): String = when (title) {
    is WearShoppingGroupTitle.Text -> title.text
    WearShoppingGroupTitle.Ungrouped -> stringResource(Res.string.shopping_list_ungrouped)
    WearShoppingGroupTitle.NotSet -> stringResource(Res.string.stock_overview_group_not_set)
    WearShoppingGroupTitle.Done -> stringResource(Res.string.shopping_list_group_done)
}

@Composable
private fun ShoppingItem(
    item: WearShoppingItem,
    onDoneChange: (Boolean) -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    CheckboxButton(
        checked = item.done,
        onCheckedChange = {
            haptic.performHapticFeedback(
                if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
            )
            onDoneChange(it)
        },
        modifier = modifier,
        transformation = transformation,
        icon = item.sync?.let { sync -> { SyncIcon(sync) } },
        secondaryLabel = item.details?.let { { Text(it, maxLines = 2) } },
        label = {
            Text(
                text = item.title,
                maxLines = 3,
                textDecoration = TextDecoration.LineThrough.takeIf { item.done },
            )
        },
    )
}

/** That a check off is not on the server yet: the watch often has no network of its own. */
@Composable
internal fun SyncIcon(sync: SyncState, modifier: Modifier = Modifier) {
    val (icon, description) = when (sync) {
        SyncState.SENDING ->
            Res.drawable.ic_rounded_sync to Res.string.sync_sending
        SyncState.FAILED ->
            Res.drawable.ic_rounded_sync_problem to Res.string.sync_not_sent
    }
    val text = stringResource(description)
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = modifier.semantics { contentDescription = text },
    )
}

@Composable
private fun ListChoiceScreen(
    state: WearShoppingState,
    onListClick: (Int) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding.withCenteredEnd(),
        ) {
            items(state.lists, key = { it.id }) { list ->
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onListClick(list.id)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    colors = if (list.id == state.listId) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    },
                    label = { Text(list.name) },
                )
            }
        }
    }
}

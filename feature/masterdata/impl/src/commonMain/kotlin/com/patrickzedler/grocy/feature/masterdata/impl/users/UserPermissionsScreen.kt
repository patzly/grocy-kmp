package com.patrickzedler.grocy.feature.masterdata.impl.users

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.AppBarMenuItem
import com.patrickzedler.grocy.core.design.component.FloatingToolbarIconButton
import com.patrickzedler.grocy.core.design.component.FloatingToolbarWithFab
import com.patrickzedler.grocy.core.design.component.NavigateBackButton
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListScreen
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.insetItem
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.forms.DeleteDialog
import com.patrickzedler.grocy.core.forms.MessageItem
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_continue
import com.patrickzedler.grocy.core.resources.action_retry
import com.patrickzedler.grocy.core.resources.action_save
import com.patrickzedler.grocy.core.resources.action_scroll_to_top
import com.patrickzedler.grocy.core.resources.data_load_failed
import com.patrickzedler.grocy.core.resources.data_save_failed
import com.patrickzedler.grocy.core.resources.data_save_offline
import com.patrickzedler.grocy.core.resources.ic_rounded_save
import com.patrickzedler.grocy.core.resources.ic_rounded_vertical_align_top
import com.patrickzedler.grocy.core.resources.objects_action_offline
import com.patrickzedler.grocy.core.resources.permission_admin
import com.patrickzedler.grocy.core.resources.permission_batteries
import com.patrickzedler.grocy.core.resources.permission_batteries_track_charge_cycle
import com.patrickzedler.grocy.core.resources.permission_batteries_undo_charge_cycle
import com.patrickzedler.grocy.core.resources.permission_calendar
import com.patrickzedler.grocy.core.resources.permission_chore_track_execution
import com.patrickzedler.grocy.core.resources.permission_chore_undo_execution
import com.patrickzedler.grocy.core.resources.permission_chores
import com.patrickzedler.grocy.core.resources.permission_equipment
import com.patrickzedler.grocy.core.resources.permission_master_data_edit
import com.patrickzedler.grocy.core.resources.permission_recipes
import com.patrickzedler.grocy.core.resources.permission_recipes_mealplan
import com.patrickzedler.grocy.core.resources.permission_shoppinglist
import com.patrickzedler.grocy.core.resources.permission_shoppinglist_items_add
import com.patrickzedler.grocy.core.resources.permission_shoppinglist_items_delete
import com.patrickzedler.grocy.core.resources.permission_stock
import com.patrickzedler.grocy.core.resources.permission_stock_consume
import com.patrickzedler.grocy.core.resources.permission_stock_edit
import com.patrickzedler.grocy.core.resources.permission_stock_inventory
import com.patrickzedler.grocy.core.resources.permission_stock_open
import com.patrickzedler.grocy.core.resources.permission_stock_purchase
import com.patrickzedler.grocy.core.resources.permission_stock_transfer
import com.patrickzedler.grocy.core.resources.permission_tasks
import com.patrickzedler.grocy.core.resources.permission_tasks_mark_completed
import com.patrickzedler.grocy.core.resources.permission_tasks_undo_execution
import com.patrickzedler.grocy.core.resources.permission_users
import com.patrickzedler.grocy.core.resources.permission_users_create
import com.patrickzedler.grocy.core.resources.permission_users_edit
import com.patrickzedler.grocy.core.resources.permission_users_edit_self
import com.patrickzedler.grocy.core.resources.permission_users_read
import com.patrickzedler.grocy.core.resources.permissions_remove_own_admin
import com.patrickzedler.grocy.core.resources.permissions_saved
import com.patrickzedler.grocy.core.resources.permissions_title
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Grocy's permissions page of a user: a switch per permission, grouped below "All
 * permissions"; a granted permission includes and disables everything below it. Saving is the
 * toolbar's FAB, like Grocy's "Save".
 */
@Composable
internal fun UserPermissionsScreen(
    viewModel: UserPermissionsViewModel,
    menuItems: List<AppBarMenuItem>,
    hasBackButton: Boolean,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            val message = when (event) {
                PermissionsEvent.Saved -> getString(Res.string.permissions_saved)
                PermissionsEvent.Offline -> getString(Res.string.data_save_offline)
                is PermissionsEvent.Failed -> listOfNotNull(
                    getString(Res.string.data_save_failed),
                    event.serverMessage,
                ).joinToString("\n")
            }
            snackbarHostState.showNewestSnackbar(message)
        }
    }

    SegmentedListScreen(
        title = stringResource(Res.string.permissions_title),
        subtitle = viewModel.userName,
        modifier = modifier,
        navigationIcon = { if (hasBackButton) NavigateBackButton(onClick = onBackClick) },
        menuItems = menuItems,
        pane = pane,
        listState = listState,
        snackbarHostState = snackbarHostState,
        floatingToolbar = { scrollBehavior, toolbarModifier ->
            FloatingToolbarWithFab(
                scrollBehavior = scrollBehavior,
                modifier = toolbarModifier,
                fabPainter = painterResource(Res.drawable.ic_rounded_save),
                fabDescription = stringResource(Res.string.action_save),
                onFabClick = viewModel::save,
            ) {
                FloatingToolbarIconButton(
                    painter = painterResource(Res.drawable.ic_rounded_vertical_align_top),
                    contentDescription = stringResource(Res.string.action_scroll_to_top),
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    enabled = listState.canScrollBackward,
                )
            }
        },
    ) {
        when (val load = viewModel.load) {
            PermissionsLoad.Loading -> insetItem(key = "loading") { Loading() }
            PermissionsLoad.Offline -> insetItem(key = "offline") {
                MessageItem(
                    text = stringResource(Res.string.objects_action_offline),
                    actionText = stringResource(Res.string.action_retry),
                    onActionClick = viewModel::reload,
                )
            }
            is PermissionsLoad.Failed -> insetItem(key = "failed") {
                MessageItem(
                    text = listOfNotNull(
                        stringResource(Res.string.data_load_failed),
                        load.serverMessage,
                    ).joinToString("\n"),
                    actionText = stringResource(Res.string.action_retry),
                    onActionClick = viewModel::reload,
                )
            }
            is PermissionsLoad.Ready -> viewModel.groups.forEach { rows ->
                segmentedGroup(key = "permission-${rows.first().id}") {
                    rows.forEachIndexed { index, row ->
                        SegmentedSwitchItem(
                            headline = permissionLabel(row.name),
                            checked = row.checked,
                            onCheckedChange = { viewModel.setGranted(row, it) },
                            enabled = row.enabled && !viewModel.isSaving,
                            index = index,
                            count = rows.size,
                        )
                    }
                }
            }
        }
    }

    if (viewModel.confirmsOwnAdminRemoval) {
        DeleteDialog(
            question = stringResource(Res.string.permissions_remove_own_admin),
            hint = null,
            onDelete = viewModel::confirmOwnAdminRemoval,
            onDismissRequest = viewModel::dismissOwnAdminRemoval,
            confirmText = stringResource(Res.string.action_continue),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator()
    }
}

/** Grocy's text of permission [name]; a permission of a newer Grocy shows its name. */
@Composable
private fun permissionLabel(name: String): String =
    permissionLabels[name]?.let { stringResource(it) } ?: name

private val permissionLabels: Map<String, StringResource> = mapOf(
    ADMIN_PERMISSION to Res.string.permission_admin,
    "USERS" to Res.string.permission_users,
    "USERS_CREATE" to Res.string.permission_users_create,
    "USERS_EDIT" to Res.string.permission_users_edit,
    "USERS_READ" to Res.string.permission_users_read,
    "USERS_EDIT_SELF" to Res.string.permission_users_edit_self,
    "STOCK" to Res.string.permission_stock,
    "STOCK_EDIT" to Res.string.permission_stock_edit,
    "STOCK_TRANSFER" to Res.string.permission_stock_transfer,
    "STOCK_INVENTORY" to Res.string.permission_stock_inventory,
    "STOCK_CONSUME" to Res.string.permission_stock_consume,
    "STOCK_OPEN" to Res.string.permission_stock_open,
    "STOCK_PURCHASE" to Res.string.permission_stock_purchase,
    "SHOPPINGLIST" to Res.string.permission_shoppinglist,
    "SHOPPINGLIST_ITEMS_ADD" to Res.string.permission_shoppinglist_items_add,
    "SHOPPINGLIST_ITEMS_DELETE" to Res.string.permission_shoppinglist_items_delete,
    "RECIPES" to Res.string.permission_recipes,
    "RECIPES_MEALPLAN" to Res.string.permission_recipes_mealplan,
    "CHORES" to Res.string.permission_chores,
    "CHORE_TRACK_EXECUTION" to Res.string.permission_chore_track_execution,
    "CHORE_UNDO_EXECUTION" to Res.string.permission_chore_undo_execution,
    "BATTERIES" to Res.string.permission_batteries,
    "BATTERIES_TRACK_CHARGE_CYCLE" to Res.string.permission_batteries_track_charge_cycle,
    "BATTERIES_UNDO_CHARGE_CYCLE" to Res.string.permission_batteries_undo_charge_cycle,
    "TASKS" to Res.string.permission_tasks,
    "TASKS_MARK_COMPLETED" to Res.string.permission_tasks_mark_completed,
    "TASKS_UNDO_EXECUTION" to Res.string.permission_tasks_undo_execution,
    "EQUIPMENT" to Res.string.permission_equipment,
    "CALENDAR" to Res.string.permission_calendar,
    "MASTER_DATA_EDIT" to Res.string.permission_master_data_edit,
)

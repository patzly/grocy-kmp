package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.settings.ShoppingListOptionsRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.util.RefreshController
import com.patrickzedler.grocy.core.data.util.RefreshState
import com.patrickzedler.grocy.core.forms.ChangeError
import com.patrickzedler.grocy.core.forms.changeErrorOf
import com.patrickzedler.grocy.core.model.GrocyVersions
import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import com.patrickzedler.grocy.core.model.server.UserSettingValue
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListField
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListGrouping
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListOptions
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListSortField
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListStatus
import com.patrickzedler.grocy.core.model.text.plainTextToHtml
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Which item of "Add all list items to stock" a purchase books: [position] of [count], the items
 * of [queue] follow.
 */
internal data class PurchaseProgress(val position: Int, val count: Int, val queue: List<Int>)

/** What failed, for Grocy's messages. */
internal enum class ShoppingListAction {
    COPY_LIST,
    DELETE_ITEM,
    CLEAR,
    ADD_PRODUCTS,
    DELETE_LIST,
}

internal sealed interface ShoppingListEvent {
    /**
     * Opens Grocy's purchase of [purchase], whose booking removes the item; [progress] while
     * "Add all list items to stock" books one after the other.
     */
    data class OpenPurchase(
        val purchase: ShoppingListPurchase,
        val progress: PurchaseProgress? = null,
    ) : ShoppingListEvent

    data class Failed(val action: ShoppingListAction, val error: ChangeError) : ShoppingListEvent

    /** The server's Grocy is older than [version], which the tapped action needs. */
    data class NeedsGrocy(val version: String) : ShoppingListEvent
}

/** The questions and forms the shopping list opens over itself. */
internal sealed interface ShoppingListDialog {
    /** "Are you sure you want to empty shopping list …?", [name] null without several lists. */
    data class ClearList(val listId: Int, val name: String?) : ShoppingListDialog

    data class DeleteList(val listId: Int, val name: String) : ShoppingListDialog
}

/** Grocy's "Notes" of the shown list, edited as plain text. */
@Stable
internal class NotesEditor(val listId: Int, text: String) {
    val text = TextFieldState(text)
}

/** Grocy's print options, for the browser's or system's print and the thermal printer. */
@Stable
internal class PrintOptions(val listId: Int, layout: ShoppingListPrintLayout) {
    var layout by mutableStateOf(layout)
    var isPrinting by mutableStateOf(false)
    var error by mutableStateOf<ChangeError?>(null)
}

/**
 * Grocy's shopping list page: shows the stored list at once and downloads the master data,
 * what the stock adds (below min. stock amount, last prices) and the lists in the background.
 * Checking items off and the notes work offline ([ShoppingListRepository.setDone],
 * [ShoppingListRepository.saveNotes]), everything else is online only. Fields and grouping are
 * kept like Grocy's table options, the status filter for the process (the shopping mode shares
 * both), the search only here.
 *
 * @param listId the list to show (Grocy's `list`), the last shown or first one without.
 */
@OptIn(FlowPreview::class)
internal class ShoppingListViewModel(
    listId: Int?,
    private val masterData: MasterDataRepository,
    private val stock: StockRepository,
    private val shoppingLists: ShoppingListRepository,
    private val optionsRepository: ShoppingListOptionsRepository,
    computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    decimalSeparator: Char = platformDecimalSeparator(),
    /** The app language, whose rules name the units of amounts. */
    language: String,
) : ViewModel() {

    val searchState = TextFieldState()

    var isSearchVisible by mutableStateOf(false)
        private set

    var dialog by mutableStateOf<ShoppingListDialog?>(null)
        private set

    var notes by mutableStateOf<NotesEditor?>(null)
        private set

    var print by mutableStateOf<PrintOptions?>(null)
        private set

    /** True while a change of the whole list runs, so it is not started twice. */
    var isChanging by mutableStateOf(false)
        private set

    private val eventChannel = Channel<ShoppingListEvent>(Channel.BUFFERED)
    val events: Flow<ShoppingListEvent> = eventChannel.receiveAsFlow()

    val pictures = ShoppingListPictures(masterData, optionsRepository)

    private val refreshController = RefreshController(viewModelScope) {
        refreshShoppingList(masterData, stock, shoppingLists)
        // In the background, so the pictures show offline later
        viewModelScope.launch { pictures.downloadIfShown() }
    }
    val refresh: StateFlow<RefreshState> = refreshController.state

    // Typing stays smooth with long lists: the list follows after a short pause
    private val query = snapshotFlow { searchState.text.toString() }
        .distinctUntilChanged()
        .debounce { if (it.isEmpty()) 0L else SEARCH_DELAY_MILLIS }

    val state: StateFlow<ShoppingListUiState?> = shoppingListState(
        masterData = masterData,
        stock = stock,
        shoppingLists = shoppingLists,
        optionsRepository = optionsRepository,
        computeDispatcher = computeDispatcher,
        decimalSeparator = decimalSeparator,
        language = language,
        query = query,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    init {
        listId?.let(shoppingLists::selectList)
        refresh()
    }

    fun setOnScreen(shown: Boolean) = shoppingLists.setListOnScreen(shown)

    fun refresh() = refreshController.refresh()

    fun onErrorShown() = refreshController.onErrorShown()

    fun selectList(listId: Int) {
        shoppingLists.selectList(listId)
    }

    fun setStatus(status: ShoppingListStatus?) {
        optionsRepository.setStatus(status)
    }

    /** Like Grocy's "Clear filter": the status and the search, not the table options. */
    fun clearFilter() {
        optionsRepository.setStatus(null)
        searchState.clearText()
        isSearchVisible = false
    }

    fun setGrouping(grouping: ShoppingListGrouping) {
        updateOptions { it.copy(grouping = grouping) }
    }

    /** The order within the groups, kept like Grocy's table options. */
    fun setSort(column: TableColumn<ShoppingListSortField>, ascending: Boolean) {
        updateOptions { it.withSort(column, ascending) }
    }

    fun setFieldShown(field: ShoppingListField, shown: Boolean) {
        updateOptions { options ->
            options.copy(fields = if (shown) options.fields + field else options.fields - field)
        }
        if (shown && field == ShoppingListField.PICTURE) {
            viewModelScope.launch { pictures.download() }
        }
    }

    /** Grocy's done button: checks the item off or on again, offline too. */
    fun toggleDone(row: ShoppingListRow) {
        viewModelScope.launch { shoppingLists.setDone(row.id, !row.done) }
    }

    /** Grocy's delete button, without question like Grocy. */
    fun delete(row: ShoppingListRow) {
        viewModelScope.launch {
            val error = changeErrorOf { shoppingLists.deleteItem(row.id) } ?: return@launch
            eventChannel.send(ShoppingListEvent.Failed(ShoppingListAction.DELETE_ITEM, error))
        }
    }

    /** Grocy's "Clear list" asks first, naming the list where there are several. */
    fun requestClear() {
        val current = state.value ?: return
        val list = current.list ?: return
        dialog = ShoppingListDialog.ClearList(
            listId = list.id,
            name = list.name.takeIf { current.config.shoppingListMultipleLists },
        )
    }

    fun clear(listId: Int) = change(ShoppingListAction.CLEAR) {
        shoppingLists.clear(listId, doneOnly = false)
    }

    /** Grocy's "Clear done items", without question. */
    fun clearDone() {
        val listId = state.value?.list?.id ?: return
        change(ShoppingListAction.CLEAR) { shoppingLists.clear(listId, doneOnly = true) }
    }

    fun addMissingProducts() {
        val listId = state.value?.list?.id ?: return
        change(ShoppingListAction.ADD_PRODUCTS) { shoppingLists.addMissingProducts(listId) }
    }

    fun addOverdueAndExpiredProducts() {
        val listId = state.value?.list?.id ?: return
        change(ShoppingListAction.ADD_PRODUCTS) {
            shoppingLists.addOverdueAndExpiredProducts(listId)
        }
    }

    /**
     * Grocy's "Copy" of the shown list with its items, which then shows the copy like Grocy.
     * Grocy copies lists since 4.8.0; an older server tells it needs an update instead.
     */
    fun copyList() {
        val listId = state.value?.list?.id ?: return
        viewModelScope.launch {
            val version = masterData.systemInfo.first()?.grocyVersion
            if (!GrocyVersions.isAtLeast(version, GrocyVersions.SHOPPING_LIST_COPY)) {
                eventChannel.send(ShoppingListEvent.NeedsGrocy(GrocyVersions.SHOPPING_LIST_COPY))
                return@launch
            }
            change(ShoppingListAction.COPY_LIST) {
                shoppingLists.selectList(shoppingLists.copyList(listId))
            }
        }
    }

    /** Grocy's "Delete shopping list" asks first; its first list cannot be deleted. */
    fun requestDeleteList() {
        val list = state.value?.list?.takeIf { it.id != ShoppingList.DEFAULT_ID } ?: return
        dialog = ShoppingListDialog.DeleteList(list.id, list.name)
    }

    /** Deletes the list and shows the first one, like Grocy. */
    fun deleteList(listId: Int) = change(ShoppingListAction.DELETE_LIST) {
        shoppingLists.deleteList(listId)
        shoppingLists.selectList(ShoppingList.DEFAULT_ID)
    }

    fun dismissDialog() {
        dialog = null
    }

    fun editNotes() {
        val current = state.value ?: return
        val list = current.list ?: return
        notes = NotesEditor(list.id, current.notes)
    }

    /** Saves the notes, Grocy's "Clear" saves them empty; offline too, sent once online. */
    fun saveNotes(clear: Boolean = false) {
        val editor = notes ?: return
        if (clear) editor.text.clearText()
        notes = null
        viewModelScope.launch {
            shoppingLists.saveNotes(editor.listId, plainTextToHtml(editor.text.text.toString()))
        }
    }

    fun dismissNotes() {
        notes = null
    }

    fun openPrint() {
        val current = state.value ?: return
        val list = current.list ?: return
        val settings = current.settings
        print = PrintOptions(
            listId = list.id,
            layout = ShoppingListPrintLayout(
                showHeader = settings.shoppingListPrintShowHeader,
                groupByProductGroup = settings.shoppingListPrintGroupByProductGroup,
                asList = settings.shoppingListPrintAsList,
            ),
        )
    }

    fun setPrintHeader(showHeader: Boolean) {
        updatePrintLayout(PRINT_SHOW_HEADER, UserSettingValue.Flag(showHeader)) {
            it.copy(showHeader = showHeader)
        }
    }

    fun setPrintGrouped(grouped: Boolean) {
        updatePrintLayout(PRINT_GROUP_BY_PRODUCT_GROUP, UserSettingValue.Flag(grouped)) {
            it.copy(groupByProductGroup = grouped)
        }
    }

    fun setPrintAsList(asList: Boolean) {
        val type = if (asList) PRINT_LAYOUT_LIST else PRINT_LAYOUT_TABLE
        updatePrintLayout(PRINT_LAYOUT_TYPE, UserSettingValue.Text(type)) {
            it.copy(asList = asList)
        }
    }

    /** Grocy's options are user settings, saved when changed; the dialog keeps them anyway. */
    private fun updatePrintLayout(
        key: String,
        value: UserSettingValue,
        transform: (ShoppingListPrintLayout) -> ShoppingListPrintLayout,
    ) {
        val options = print ?: return
        options.layout = transform(options.layout)
        viewModelScope.launch { changeErrorOf { masterData.saveUserSetting(key, value) } }
    }

    /** Grocy's "Thermal printer": the server prints the list. */
    fun printThermal() {
        val options = print ?: return
        if (options.isPrinting) return
        options.isPrinting = true
        options.error = null
        viewModelScope.launch {
            val error = changeErrorOf {
                shoppingLists.print(options.listId, options.layout.showHeader)
            }
            options.isPrinting = false
            if (error == null) {
                if (print === options) print = null
            } else {
                options.error = error
            }
        }
    }

    fun dismissPrint() {
        if (print?.isPrinting != true) print = null
    }

    /** Grocy's "Add this item to stock": its purchase, whose booking removes the item. */
    fun addToStock(row: ShoppingListRow) {
        val purchase = row.purchase ?: return
        viewModelScope.launch { eventChannel.send(ShoppingListEvent.OpenPurchase(purchase)) }
    }

    /**
     * Grocy's "Add all list items to stock": the purchase of every product item shown, one
     * after the other. The purchase opens the next one once it is booked or skipped, leaving it
     * stops like closing Grocy's dialog.
     */
    fun addAllToStock() = startPurchases(state.value?.purchases.orEmpty())

    /**
     * "Add all list items to stock" of the done items only, whatever the status filter shows:
     * what was checked off while shopping goes into stock, the rest stays on the list. Grocy has
     * no own action, its page does this with the status "Only done items".
     */
    fun addDoneToStock() = startPurchases(state.value?.donePurchases.orEmpty())

    private fun startPurchases(purchases: List<ShoppingListPurchase>) {
        val first = purchases.firstOrNull() ?: return
        val progress = PurchaseProgress(
            position = 1,
            count = purchases.size,
            queue = purchases.drop(1).map { it.itemId },
        )
        viewModelScope.launch { eventChannel.send(ShoppingListEvent.OpenPurchase(first, progress)) }
    }

    fun showSearch() {
        isSearchVisible = true
    }

    fun hideSearch() {
        searchState.clearText()
        isSearchVisible = false
    }

    private fun change(action: ShoppingListAction, block: suspend () -> Unit) {
        if (isChanging) return
        dialog = null
        isChanging = true
        viewModelScope.launch {
            val error = changeErrorOf(block)
            isChanging = false
            error?.let { eventChannel.send(ShoppingListEvent.Failed(action, it)) }
        }
    }

    private fun updateOptions(transform: (ShoppingListOptions) -> ShoppingListOptions) {
        viewModelScope.launch { optionsRepository.update(transform) }
    }

    private companion object {
        const val SEARCH_DELAY_MILLIS = 150L
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val PRINT_SHOW_HEADER = "shopping_list_print_show_header"
        const val PRINT_GROUP_BY_PRODUCT_GROUP = "shopping_list_print_group_by_product_group"
        const val PRINT_LAYOUT_TYPE = "shopping_list_print_layout_type"
        const val PRINT_LAYOUT_TABLE = "table"
        const val PRINT_LAYOUT_LIST = "list"
    }
}

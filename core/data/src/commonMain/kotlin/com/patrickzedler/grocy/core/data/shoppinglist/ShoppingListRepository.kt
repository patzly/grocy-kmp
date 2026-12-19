package com.patrickzedler.grocy.core.data.shoppinglist

import androidx.room3.withWriteTransaction
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.sync.PendingFailures
import com.patrickzedler.grocy.core.data.sync.PendingRetry
import com.patrickzedler.grocy.core.data.sync.PendingSender
import com.patrickzedler.grocy.core.data.sync.ignoringServerErrors
import com.patrickzedler.grocy.core.data.sync.sendingWhileReachable
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.PendingShoppingListAdditionEntity
import com.patrickzedler.grocy.core.database.PendingShoppingListDoneEntity
import com.patrickzedler.grocy.core.database.PendingShoppingListNotesEntity
import com.patrickzedler.grocy.core.database.ServerValueEntity
import com.patrickzedler.grocy.core.database.pendingAdditionOf
import com.patrickzedler.grocy.core.database.toItem
import com.patrickzedler.grocy.core.database.toItemEntity
import com.patrickzedler.grocy.core.database.toEntity
import com.patrickzedler.grocy.core.database.toModel
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.notifications.ShoppingListChanges
import com.patrickzedler.grocy.core.model.notifications.shoppingListChangesOf
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListSummary
import com.patrickzedler.grocy.core.model.shoppinglist.shoppingListSummaryOf
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Grocy's shopping lists and their items, offline first. Checking items off, editing a list's
 * notes and putting items on a list work offline: the user's choice is stored at once and queued,
 * and sent once the server can be reached (the next change, refresh, app start, the device going
 * online or a retry while sending failed). Only the item's `done` or the list's notes are sent and
 * only while the item or list still exists, so what others changed in the meantime stays; an
 * added item is added then, so Grocy adds the amount to an item of the product others put on the
 * list meanwhile. Items added offline have negative ids until then. Every other change is online
 * only.
 *
 * @param scope where queued check offs are sent, the app's scope, so leaving a screen never
 *   stops them.
 * @param connection the logged in server, null after a logout.
 * @param networkAvailable emits whenever the device gets a network, which sends the queue.
 * @param firstRetryDelay how long a check off that failed waits for the next attempt, doubled
 *   up to [PendingRetry.MAX_DELAY] while it keeps failing; null never retries by itself.
 */
class ShoppingListRepository(
    private val api: GrocyApi,
    private val database: GrocyDatabase,
    private val scope: CoroutineScope,
    private val connection: suspend () -> ServerConnection?,
    networkAvailable: Flow<Unit> = emptyFlow(),
    firstRetryDelay: Duration? = PendingRetry.FIRST_DELAY,
    // One for all repositories, so downloads that start together ask the server once
    private val changes: ServerChanges = ServerChanges(api, database),
) {

    private val dao = database.shoppingListDao()
    private val masterDataDao = database.masterDataDao()

    // Sending queued check offs and storing downloads one at a time, so a download never
    // overwrites a check off that is being sent
    private val mutex = Mutex()

    /** Every list, by name like Grocy's list selector. */
    val lists: Flow<List<ShoppingList>> =
        masterDataDao.observeShoppingLists().map { list -> list.map { it.toModel() } }

    /** Every item of every list, checked off as the user last chose here. */
    val items: Flow<List<ShoppingListItem>> =
        dao.observeItems().map { list -> list.map { it.toModel() } }

    // Items whose queued check off could not be sent the last time it was tried
    private val failedItems = PendingFailures<Int>()

    // Lists whose queued notes could not be sent the last time they were tried
    private val failedLists = PendingFailures<Int>()

    /** The items whose check off or addition the server has not taken yet, by id. */
    val syncStates: Flow<Map<Int, SyncState>> = failedItems.states(
        combine(dao.observePendingDone(), dao.observePendingAdditions()) { done, additions ->
            done.map { it.itemId } + additions.map { it.itemId }
        },
    )

    /** The lists whose notes the server has not taken yet, by id. */
    val notesSyncStates: Flow<Map<Int, SyncState>> =
        failedLists.states(dao.observePendingNotes().map { list -> list.map { it.listId } })

    /** How many items each list has and how many are not done, e.g. for the start screen. */
    val summary: Flow<ShoppingListSummary> = combine(lists, items, ::shoppingListSummaryOf)

    /**
     * Told about what downloads brought that this device did not do itself, after they are
     * stored. Not while a list is on the screen, the user sees it there.
     */
    var onRemoteChanges: (suspend (ShoppingListChanges) -> Unit)? = null

    private val listScreens = MutableStateFlow(0)

    /** A screen that shows a shopping list came to the front ([shown]) or left it. */
    fun setListOnScreen(shown: Boolean) {
        listScreens.update { it + if (shown) 1 else -1 }
    }

    private val mutableSelectedListId = MutableStateFlow<Int?>(null)

    /**
     * The list the shopping list shows, chosen there or just created (Grocy switches to a new
     * list); null until one was chosen in this process.
     */
    val selectedListId: StateFlow<Int?> = mutableSelectedListId.asStateFlow()

    private val sender = PendingSender(
        scope = scope,
        networkAvailable = networkAvailable,
        firstRetryDelay = firstRetryDelay,
        failing = combine(failedItems.isFailing, failedLists.isFailing) { items, lists ->
            items || lists
        },
    ) {
        val sent = mutex.withLock { sendPending(requireConnection()) }
        // What others changed meanwhile shows too, notes as Grocy cleaned them up
        if (sent.notes) refreshLists()
        if (sent.doneItems || sent.notes) refreshItems()
    }

    fun selectList(listId: Int) {
        mutableSelectedListId.value = listId
    }

    fun item(id: Int): Flow<ShoppingListItem?> = dao.observeItem(id).map { it?.toModel() }

    fun list(id: Int): Flow<ShoppingList?> = dao.observeList(id).map { it?.toModel() }

    /**
     * Sends the queued check offs and notes, then downloads the lists and items and replaces the
     * stored ones; check offs and notes still queued stay as the user chose them.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline; the stored
     *   lists stay as they were.
     */
    suspend fun refresh() = refresh(announces = true)

    /** [refresh] after this device changed the lists through the server, e.g. from a recipe. */
    suspend fun refreshAfterOwnChange() = refresh(announces = false)

    private suspend fun refresh(announces: Boolean): Unit = mutex.withLock {
        val connection = requireConnection()
        sendPending(connection)
        changes.download("shopping_lists", connection) {
            val (lists, items) = coroutineScope {
                val lists = async { api.shoppingLists(connection) }
                val items = async { api.shoppingListItems(connection) }
                lists.await() to items.await()
            }
            val remote = remoteChanges(items).takeIf { announces }
            database.withWriteTransaction {
                storeLists(lists)
                storeItems(items)
            }
            announce(remote)
        }
    }

    /**
     * Downloads only the items, quick enough to run every few seconds while people shop
     * together; queued check offs are sent first.
     */
    suspend fun refreshItemsOnly(): Unit = mutex.withLock {
        val connection = requireConnection()
        sendPending(connection)
        val items = api.shoppingListItems(connection)
        val remote = remoteChanges(items)
        database.withWriteTransaction { storeItems(items) }
        announce(remote)
    }

    /**
     * Checks the item off ([done]) or on again, offline too: stored at once, sent in the
     * background, queued until the server can be reached.
     */
    suspend fun setDone(itemId: Int, done: Boolean) {
        if (isAddedOffline(itemId)) {
            // Added with its done state once the server takes the item
            database.withWriteTransaction {
                val pending = dao.pendingAdditionOf(itemId) ?: return@withWriteTransaction
                dao.upsertPendingAddition(pending.copy(done = done))
                dao.setItemDone(itemId, done)
            }
            return
        }
        database.withWriteTransaction {
            // What the server has is what the item was before the first change queued
            val previous = dao.pendingDoneOf(itemId)?.previousDone
                ?: dao.observeItem(itemId).first()?.done
            dao.setItemDone(itemId, done)
            dao.upsertPendingDone(PendingShoppingListDoneEntity(itemId, done, previous))
        }
        // A new choice is being sent, whatever happened to the last one
        failedItems.clear(itemId)
        sendPendingInBackground()
    }

    /**
     * Saves the list's "Notes" as HTML, offline too: stored at once, sent in the background,
     * queued until the server can be reached.
     */
    suspend fun saveNotes(listId: Int, html: String) {
        database.withWriteTransaction {
            val previous = dao.pendingNotesOf(listId)?.previousDescription
                ?: dao.observeList(listId).first()?.description
            dao.setListDescription(listId, html)
            dao.upsertPendingNotes(PendingShoppingListNotesEntity(listId, html, previous))
        }
        failedLists.clear(listId)
        sendPendingInBackground()
    }

    /**
     * Forgets the check offs and added items of list [listId] that were not sent yet; its items
     * are as before the user's first change again, what the server has.
     */
    suspend fun discardPendingDone(listId: Int) {
        val discarded = mutex.withLock {
            database.withWriteTransaction {
                val items = dao.observeItems().first().filter { it.listId == listId }
                    .associateBy { it.id }
                val done = dao.pendingDone().filter { it.itemId in items }.onEach { pending ->
                    dao.setItemDone(pending.itemId, pending.previousDone ?: !pending.done)
                    dao.deletePendingDoneOf(pending.itemId)
                }
                val added = dao.pendingAdditions().filter { it.listId == listId }.onEach {
                    forgetAddition(it.itemId)
                }
                done.map { it.itemId } + added.map { it.itemId }
            }
        }
        discarded.forEach { failedItems.clear(it) }
    }

    /** Forgets the notes of list [listId] that were not sent yet, they are as before again. */
    suspend fun discardPendingNotes(listId: Int) {
        mutex.withLock {
            database.withWriteTransaction {
                val pending = dao.pendingNotesOf(listId) ?: return@withWriteTransaction
                pending.previousDescription?.let { dao.setListDescription(listId, it) }
                dao.deletePendingNotesOf(listId)
            }
        }
        failedLists.clear(listId)
    }

    /**
     * Sends the queued check offs and notes in the background, e.g. at app start; offline they
     * wait.
     */
    fun sendPendingInBackground() {
        sender.sendInBackground()
    }

    /** Sends what was queued and returns once that is done or failed, e.g. "Send now". */
    suspend fun sendPendingNow() {
        sender.sendNow()
    }

    /** Sends the queued added items, then the check offs, then the notes. */
    private suspend fun sendPending(connection: ServerConnection): SentChanges {
        val additions = sendPendingAdditions(connection)
        val doneItems = sendPendingDone(connection)
        val notes = sendPendingNotes(connection)
        return SentChanges(doneItems = additions || doneItems, notes = notes)
    }

    /**
     * Replays the items the user added offline against the server's current state, in their
     * order: Grocy adds them like then, so the amount of one added like "Add to shopping list"
     * goes onto an item of the product others put on the list meanwhile. One Grocy refuses (its
     * list or product is gone) is dropped. Returns whether anything was sent.
     */
    private suspend fun sendPendingAdditions(connection: ServerConnection): Boolean =
        failedItems.replay(
            pending = dao.pendingAdditions(),
            key = { it.itemId },
            send = { sendAddition(connection, it.itemId) },
            remove = { database.withWriteTransaction { forgetAddition(it.itemId) } },
        )

    /**
     * Adds the item queued as [itemId] as the user last changed it. Once the server has it, the
     * item stands under its real id until the next download brings what the server made of it;
     * a check off goes into the queue of check offs, sent right after.
     */
    private suspend fun sendAddition(connection: ServerConnection, itemId: Int) {
        val addition = dao.pendingAdditionOf(itemId) ?: return
        val item = addition.toItem()
        val productId = item.productId
        val serverId = if (addition.addsProduct && productId != null) {
            addToOpenItem(connection, item, productId)
        } else {
            api.saveShoppingListItem(
                connection,
                item.copy(id = MasterDataRepository.NEW_OBJECT_ID, done = false),
            )
        }
        database.withWriteTransaction {
            forgetAddition(itemId)
            if (serverId != null) {
                if (dao.observeItem(serverId).first() == null) {
                    dao.upsertItem(item.copy(id = serverId).toEntity())
                }
                if (item.done) {
                    dao.setItemDone(serverId, true)
                    dao.upsertPendingDone(PendingShoppingListDoneEntity(serverId, true, false))
                }
            }
        }
        if (serverId != null && item.userfields.isNotEmpty()) {
            // The item is on the list already, its userfields come along when the server can
            ignoringServerErrors {
                api.setUserfields(
                    connection,
                    MasterDataRepository.SHOPPING_LIST,
                    serverId,
                    item.userfields,
                )
            }
        }
    }

    /**
     * Puts the product of [item] on its list like Grocy's "Add to shopping list", but onto an
     * item the user has not checked off, whose note stays: Grocy itself takes any item of the
     * product, so what was added would count as done already, and replaces the note. Decided by
     * the server's items of now with this device's check offs on top. Returns the item's id if
     * known.
     */
    private suspend fun addToOpenItem(
        connection: ServerConnection,
        item: ShoppingListItem,
        productId: Int,
    ): Int? {
        val pendingDone = dao.pendingDone().associate { it.itemId to it.done }
        val existing = api.shoppingListItemsOf(connection, productId, item.listId)
            .filter { it.productId == productId && it.listId == item.listId }
        val open = existing.firstOrNull { !(pendingDone[it.id] ?: it.done) }
        val note = mergedNote(open?.note, item.note)
        return when {
            // Grocy adds the amount itself where it has no other item to take
            existing.size <= 1 && existing.firstOrNull() == open -> {
                val added = api.addProductToShoppingList(
                    connection = connection,
                    productId = productId,
                    listId = item.listId,
                    productAmount = item.amount,
                    quId = item.quId,
                    note = note,
                )
                open?.id ?: added
            }
            open != null -> {
                api.setShoppingListItemAmount(connection, open.id, open.amount + item.amount, note)
                open.id
            }
            else -> api.saveShoppingListItem(
                connection,
                item.copy(id = MasterDataRepository.NEW_OBJECT_ID, done = false),
            )
        }
    }

    /** Removes the item added offline as [itemId] and what stands for it, in a transaction. */
    private suspend fun forgetAddition(itemId: Int) {
        dao.deletePendingAddition(itemId)
        dao.deleteItem(itemId)
    }

    /**
     * Queues [item] as added offline, with [addsProduct] like "Add to shopping list", and shows it
     * on its list under a new negative id at once; returns that id.
     */
    private suspend fun queueAddition(
        item: ShoppingListItem,
        addsProduct: Boolean,
        userfields: Map<String, String?>,
    ): Int {
        val itemId = database.withWriteTransaction {
            val itemId = minOf(dao.lowestItemId() ?: 0, 0) - 1
            val pending = pendingAdditionOf(
                itemId = itemId,
                item = item.copy(userfields = item.userfields + userfields),
                addsProduct = addsProduct,
            )
            dao.upsertPendingAddition(pending)
            dao.upsertItem(pending.toItemEntity())
            itemId
        }
        failedItems.clear(itemId)
        sendPendingInBackground()
        return itemId
    }

    /**
     * Replays the user's own check offs against the server's current state: each item gets the
     * done state the user chose; an item that is gone (Grocy refuses it) drops its check off.
     * Returns whether anything was sent.
     */
    private suspend fun sendPendingDone(connection: ServerConnection): Boolean =
        failedItems.replay(
            pending = dao.pendingDone(),
            key = { it.itemId },
            send = { api.setShoppingListItemDone(connection, it.itemId, it.done) },
            remove = { dao.deletePendingDone(it.itemId, it.done) },
        )

    /**
     * Replays the user's own notes: each list gets the notes the user wrote last; a list that is
     * gone (Grocy refuses it) drops them. Returns whether anything was sent.
     */
    private suspend fun sendPendingNotes(connection: ServerConnection): Boolean =
        failedLists.replay(
            pending = dao.pendingNotes(),
            key = { it.listId },
            send = { api.saveShoppingListDescription(connection, it.listId, it.description) },
            remove = { dao.deletePendingNotes(it.listId, it.description) },
        )

    /** Downloads the lists again, e.g. after notes were sent. */
    private suspend fun refreshLists(): Unit = mutex.withLock {
        val lists = api.shoppingLists(requireConnection())
        database.withWriteTransaction { storeLists(lists) }
    }

    /** Replaces the stored lists by [lists] with the notes still to send on top. */
    private suspend fun storeLists(lists: List<ShoppingList>) {
        val pending = dao.pendingNotes().associate { it.listId to it.description }
        masterDataDao.deleteShoppingLists()
        masterDataDao.insertShoppingLists(
            lists.map { list ->
                list.copy(description = pending[list.id] ?: list.description).toEntity()
            },
        )
    }

    /** Downloads the items again, e.g. after a change on the server. */
    private suspend fun refreshItems(announces: Boolean = true): Unit = mutex.withLock {
        val items = api.shoppingListItems(requireConnection())
        val changes = remoteChanges(items).takeIf { announces }
        database.withWriteTransaction { storeItems(items) }
        announce(changes)
    }

    // Nothing before the first download of these items: everything would count as added
    private suspend fun remoteChanges(items: List<ShoppingListItem>): ShoppingListChanges? {
        if (onRemoteChanges == null) return null
        val isFirst = masterDataDao.observeServerValue(ITEMS_DOWNLOADED).first() == null
        val changes = if (isFirst) {
            null
        } else {
            shoppingListChangesOf(
                stored = dao.observeItems().first().map { it.toModel() },
                downloaded = items,
                pendingDone = dao.pendingDone().map { it.itemId }.toSet(),
            )
        }
        if (isFirst) masterDataDao.upsertServerValue(ServerValueEntity(ITEMS_DOWNLOADED, "true"))
        return changes
    }

    private suspend fun announce(changes: ShoppingListChanges?) {
        if (changes == null || changes.isEmpty || listScreens.value > 0) return
        onRemoteChanges?.invoke(changes)
    }

    /**
     * Replaces the stored items by [items] with the check offs still to send on top and the items
     * still to add after them.
     */
    private suspend fun storeItems(items: List<ShoppingListItem>) {
        val pending = dao.pendingDone().associate { it.itemId to it.done }
        dao.deleteItems()
        dao.insertItems(
            items.map { item -> item.copy(done = pending[item.id] ?: item.done).toEntity() } +
                dao.pendingAdditions().map { it.toItemEntity() },
        )
    }

    /**
     * Creates the item (id [MasterDataRepository.NEW_OBJECT_ID]) or saves it like Grocy's item
     * form, then its changed [userfields]; stores what the server saved and returns its id. A new
     * item is queued while the server cannot be reached and gets a negative id until it is sent,
     * one of those is changed in the queue; changing other items is online only, like every
     * following change.
     *
     * @throws GrocyApiException if the server rejects it, or cannot be reached for a change.
     */
    suspend fun saveItem(item: ShoppingListItem, userfields: Map<String, String?>): Int {
        if (isAddedOffline(item.id)) return changeAddition(item, userfields)
        val connection = requireConnection()
        val id = if (item.id == MasterDataRepository.NEW_OBJECT_ID) {
            sendingWhileReachable { api.saveShoppingListItem(connection, item) }
                ?: return queueAddition(item, addsProduct = false, userfields = userfields)
        } else {
            api.saveShoppingListItem(connection, item)
        }
        if (userfields.isNotEmpty()) {
            api.setUserfields(connection, MasterDataRepository.SHOPPING_LIST, id, userfields)
        }
        val saved = api.shoppingListItem(connection, id)
        mutex.withLock {
            val pending = dao.pendingDone().firstOrNull { it.itemId == id }
            dao.upsertItem(saved.copy(done = pending?.done ?: saved.done).toEntity())
        }
        return id
    }

    /**
     * Removes the item, like Grocy's delete button and like its purchase does with an item
     * added to the stock from the list. One added offline is just not added.
     */
    suspend fun deleteItem(itemId: Int) {
        if (isAddedOffline(itemId)) {
            database.withWriteTransaction { forgetAddition(itemId) }
            failedItems.clear(itemId)
            return
        }
        api.deleteObject(requireConnection(), MasterDataRepository.SHOPPING_LIST, itemId)
        database.withWriteTransaction {
            dao.deleteItem(itemId)
            dao.deletePendingDoneOf(itemId)
        }
        failedItems.clear(itemId)
    }

    /**
     * Puts [amount] (in the stock unit) of the product on list [listId], shown in unit [quId],
     * like Grocy's "Add to shopping list": an item of the product on that list that is not done
     * gets the amount added and keeps its note, [note] below it. Then saves the item's changed
     * [userfields], which Grocy itself forgets. While the server cannot be reached it is queued
     * as an item of its own and added once it can, so the amount is added then.
     *
     * @return the item's id, negative while queued, null if the server does not say.
     */
    suspend fun addProduct(
        productId: Int,
        listId: Int,
        amount: Double,
        quId: Int?,
        note: String?,
        userfields: Map<String, String?>,
    ): Int? {
        val connection = requireConnection()
        val item = ShoppingListItem(
            id = MasterDataRepository.NEW_OBJECT_ID,
            listId = listId,
            productId = productId,
            note = note,
            amount = amount,
            quId = quId,
            done = false,
        )
        val added = sendingWhileReachable { Added(addToOpenItem(connection, item, productId)) }
            ?: return queueAddition(item, addsProduct = true, userfields = userfields)
        val itemId = added.itemId
        if (itemId != null && userfields.isNotEmpty()) {
            api.setUserfields(connection, MasterDataRepository.SHOPPING_LIST, itemId, userfields)
        }
        afterChange()
        return itemId
    }

    /**
     * Grocy's "Clear list", or "Clear done items" with [doneOnly]; items added offline go too,
     * they are on the list for the user.
     */
    suspend fun clear(listId: Int, doneOnly: Boolean) {
        api.clearShoppingList(requireConnection(), listId, doneOnly)
        val cleared = database.withWriteTransaction {
            dao.pendingAdditions()
                .filter { it.listId == listId && (!doneOnly || it.done) }
                .onEach { forgetAddition(it.itemId) }
        }
        cleared.forEach { failedItems.clear(it.itemId) }
        afterChange()
    }

    /** Grocy's "Add products that are below defined min. stock amount". */
    suspend fun addMissingProducts(listId: Int) {
        api.addMissingProductsToShoppingList(requireConnection(), listId)
        afterChange()
    }

    /** Grocy's "Add overdue/expired products": both of its calls in its order. */
    suspend fun addOverdueAndExpiredProducts(listId: Int) {
        val connection = requireConnection()
        api.addOverdueProductsToShoppingList(connection, listId)
        api.addExpiredProductsToShoppingList(connection, listId)
        afterChange()
    }

    /**
     * Creates the list (id [MasterDataRepository.NEW_OBJECT_ID]) or renames it, then saves its
     * changed [userfields]; returns its id.
     */
    suspend fun saveList(list: ShoppingList, userfields: Map<String, String?>): Int {
        val connection = requireConnection()
        val id = api.saveShoppingList(connection, list)
        if (userfields.isNotEmpty()) {
            api.setUserfields(connection, SHOPPING_LISTS, id, userfields)
        }
        val saved = api.shoppingList(connection, id)
        mutex.withLock {
            val pending = dao.pendingNotes().firstOrNull { it.listId == id }?.description
            dao.upsertList(saved.copy(description = pending ?: saved.description).toEntity())
        }
        return id
    }

    /** Deletes the list with its items, like Grocy's trigger does on the server. */
    suspend fun deleteList(listId: Int) {
        api.deleteObject(requireConnection(), SHOPPING_LISTS, listId)
        database.withWriteTransaction {
            dao.deleteList(listId)
            dao.deleteItemsOfList(listId)
            dao.deletePendingNotesOf(listId)
            dao.pendingAdditions().filter { it.listId == listId }
                .forEach { dao.deletePendingAddition(it.itemId) }
        }
        failedLists.clear(listId)
    }

    /**
     * Grocy's "Copy" of list [listId] with its items, after what this device still has to send,
     * which belongs into the copy; returns the copy's id once it is downloaded.
     */
    suspend fun copyList(listId: Int): Int {
        val connection = requireConnection()
        mutex.withLock { sendPending(connection) }
        val copyId = api.copyShoppingList(connection, listId)
        ignoringServerErrors { refresh(announces = false) }
        return copyId
    }

    /** Prints the list on the server's thermal printer. */
    suspend fun print(listId: Int, printHeader: Boolean) {
        api.printShoppingList(requireConnection(), listId, printHeader)
    }

    /**
     * Downloads what a change on the server changed. The change is done once the server took
     * it, so a failed download must not report it as failed, which would invite repeating it.
     */
    private suspend fun afterChange() {
        ignoringServerErrors { refreshItems(announces = false) }
    }

    private suspend fun requireConnection(): ServerConnection =
        connection() ?: throw GrocyApiException.Unauthorized()

    /**
     * Changes the item added offline as [item]'s id to what the user entered in the item form,
     * still queued; returns its id.
     */
    private suspend fun changeAddition(
        item: ShoppingListItem,
        userfields: Map<String, String?>,
    ): Int {
        database.withWriteTransaction {
            val pending = dao.pendingAdditionOf(item.id) ?: return@withWriteTransaction
            val stored = pending.toItem()
            val changed = pendingAdditionOf(
                itemId = item.id,
                item = item.copy(userfields = stored.userfields + userfields),
                // Grocy adds the amount to the product's item only while it stays the product's
                addsProduct = pending.addsProduct && item.productId == stored.productId,
            )
            dao.upsertPendingAddition(changed)
            dao.upsertItem(changed.toItemEntity())
        }
        failedItems.clear(item.id)
        sendPendingInBackground()
        return item.id
    }

    /** Whether [itemId] is an item added offline the server does not have yet. */
    private fun isAddedOffline(itemId: Int) = itemId < 0

    companion object {
        private const val ITEMS_DOWNLOADED = "shopping_list_items_downloaded"
        /** Grocy's entity of the lists, e.g. of their userfields. */
        const val SHOPPING_LISTS = "shopping_lists"
    }

    /** What a replay sent, so only that is downloaded again. */
    private data class SentChanges(val doneItems: Boolean, val notes: Boolean)

    /** The item Grocy's "Add to shopping list" put the product on, if it says. */
    private class Added(val itemId: Int?)
}

/** The [existing] note with [added] below it, unless it says so already. */
internal fun mergedNote(existing: String?, added: String?): String? {
    val old = existing?.trim().orEmpty()
    val new = added?.trim().orEmpty()
    return when {
        new.isEmpty() || new == old || new in old.lines().map { it.trim() } -> old
        old.isEmpty() -> new
        else -> "$old\n$new"
    }.ifEmpty { null }
}

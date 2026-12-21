package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.model.GrocyVersions
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** What the overflow menus of lists and forms do with one object, in the menus' order. */
enum class ObjectAction { COPY, MERGE, DELETE }

/**
 * The actions Grocy offers on objects of [entity]: every object can be deleted, products
 * copied (only by a server whose API copies them, see [ObjectActionEvent.NeedsGrocy]), products
 * and chores merged. Chores and
 * batteries are copied too, which Grocy's web frontend cannot: their form opens filled in. Grocy's
 * forms of shopping lists and their items have none, the shopping list page acts on them,
 * neither has its recipe form, its recipe pages do.
 */
fun objectActionsOf(entity: String): List<ObjectAction> =
    when (entity) {
        MasterDataRepository.PRODUCTS -> ObjectAction.entries
        MasterDataRepository.CHORES ->
            listOf(ObjectAction.COPY, ObjectAction.MERGE, ObjectAction.DELETE)
        MasterDataRepository.BATTERIES -> listOf(ObjectAction.COPY, ObjectAction.DELETE)
        MasterDataRepository.SHOPPING_LIST,
        ShoppingListRepository.SHOPPING_LISTS,
        RecipesRepository.RECIPES,
        -> emptyList()
        else -> listOf(ObjectAction.DELETE)
    }

/** An object of the merge pickers. */
internal data class MergeCandidate(val id: Int, val name: String)

internal enum class MergeError { REQUIRED, SAME }

/** Grocy needs both objects, and merging one into itself makes no sense. */
internal fun mergeErrorOf(keepId: Int?, removeId: Int?): MergeError? = when {
    keepId == null || removeId == null -> MergeError.REQUIRED
    keepId == removeId -> MergeError.SAME
    else -> null
}

internal sealed interface ObjectActionDialog {
    /** Asks before deleting, naming the object like Grocy. */
    data class Delete(val id: Int, val name: String) : ObjectActionDialog

    /** Grocy's merge dialog, the object it was opened for preset as the one to keep. */
    data class Merge(val keepId: Int) : ObjectActionDialog
}

/** What became of an action of [ObjectActionsViewModel], shown or acted on once. */
sealed interface ObjectActionEvent {
    data class Deleted(val id: Int) : ObjectActionEvent

    /** The copy of a product, which opens like Grocy does. */
    data class Copied(val id: Int) : ObjectActionEvent

    /** Opens the form of a new object filled in from [id], which saving creates. */
    data class CopyRequested(val id: Int) : ObjectActionEvent

    data class Merged(val keepId: Int, val removeId: Int) : ObjectActionEvent

    data object Offline : ObjectActionEvent

    /**
     * The server's Grocy is older than [version], which the action needs. The action stays in
     * the menus, so tapping it tells why it does nothing instead of it missing without a reason.
     */
    data class NeedsGrocy(val version: String) : ObjectActionEvent

    data class Failed(val action: ObjectAction, val serverMessage: String?) : ObjectActionEvent
}

/**
 * Deletes, copies and merges objects of [entity] (one of [MasterDataRepository]'s entity names)
 * for a list or a form, online only like every change. Deleting and merging ask first through
 * [dialog]; results arrive as [events].
 */
class ObjectActionsViewModel(
    val entity: String,
    private val repository: MasterDataRepository,
) : ViewModel() {

    val actions: List<ObjectAction> = objectActionsOf(entity)

    internal var dialog by mutableStateOf<ObjectActionDialog?>(null)
        private set

    var isRunning by mutableStateOf(false)
        private set

    private val eventChannel = Channel<ObjectActionEvent>(Channel.BUFFERED)
    val events: Flow<ObjectActionEvent> = eventChannel.receiveAsFlow()

    /** The objects the merge dialog offers, by name like Grocy's pickers. */
    internal val mergeCandidates: Flow<List<MergeCandidate>> = when (entity) {
        MasterDataRepository.PRODUCTS ->
            repository.products.map { list -> list.map { MergeCandidate(it.id, it.name) } }
        MasterDataRepository.CHORES ->
            repository.chores.map { list -> list.map { MergeCandidate(it.id, it.name) } }
        else -> flowOf(emptyList())
    }.map { list -> list.sortedBy { it.name.lowercase() } }

    fun request(action: ObjectAction, id: Int) {
        if (isRunning) return
        when (action) {
            // Grocy copies products itself; other objects are copied by saving their form
            ObjectAction.COPY -> if (entity == MasterDataRepository.PRODUCTS) {
                viewModelScope.launch {
                    val version = repository.systemInfo.first()?.grocyVersion
                    if (GrocyVersions.isAtLeast(version, GrocyVersions.PRODUCT_COPY)) {
                        run(action) { ObjectActionEvent.Copied(repository.copyProduct(id)) }
                    } else {
                        eventChannel.send(ObjectActionEvent.NeedsGrocy(GrocyVersions.PRODUCT_COPY))
                    }
                }
            } else {
                eventChannel.trySend(ObjectActionEvent.CopyRequested(id))
            }
            ObjectAction.MERGE -> dialog = ObjectActionDialog.Merge(keepId = id)
            ObjectAction.DELETE -> viewModelScope.launch {
                dialog = ObjectActionDialog.Delete(id, nameOf(id).orEmpty())
            }
        }
    }

    fun dismissDialog() {
        dialog = null
    }

    fun delete(id: Int) = run(ObjectAction.DELETE) {
        repository.deleteObject(entity, id)
        ObjectActionEvent.Deleted(id)
    }

    fun merge(keepId: Int, removeId: Int) {
        if (mergeErrorOf(keepId, removeId) != null) return
        run(ObjectAction.MERGE) {
            when (entity) {
                MasterDataRepository.PRODUCTS -> repository.mergeProducts(keepId, removeId)
                MasterDataRepository.CHORES -> repository.mergeChores(keepId, removeId)
                else -> error("Grocy merges no $entity")
            }
            ObjectActionEvent.Merged(keepId, removeId)
        }
    }

    private fun run(action: ObjectAction, block: suspend () -> ObjectActionEvent) {
        if (isRunning) return
        dialog = null
        isRunning = true
        viewModelScope.launch {
            val event = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException.Unreachable) {
                ObjectActionEvent.Offline
            } catch (e: GrocyApiException.HttpError) {
                ObjectActionEvent.Failed(action, e.serverMessage)
            } catch (_: GrocyApiException) {
                ObjectActionEvent.Failed(action, serverMessage = null)
            }
            isRunning = false
            eventChannel.send(event)
        }
    }

    /** The name Grocy's question shows; userfields and userentities by their technical name. */
    private suspend fun nameOf(id: Int): String? = when (entity) {
        MasterDataRepository.PRODUCTS -> repository.product(id).first()?.name
        MasterDataRepository.LOCATIONS -> repository.locations.first().find { it.id == id }?.name
        MasterDataRepository.STORES -> repository.stores.first().find { it.id == id }?.name
        MasterDataRepository.QUANTITY_UNITS ->
            repository.quantityUnits.first().find { it.id == id }?.name
        MasterDataRepository.PRODUCT_GROUPS ->
            repository.productGroups.first().find { it.id == id }?.name
        MasterDataRepository.CHORES -> repository.chores.first().find { it.id == id }?.name
        MasterDataRepository.BATTERIES -> repository.batteries.first().find { it.id == id }?.name
        MasterDataRepository.EQUIPMENT -> repository.equipmentName(id)
        MasterDataRepository.TASK_CATEGORIES ->
            repository.taskCategories.first().find { it.id == id }?.name
        MasterDataRepository.TASKS -> repository.taskName(id)
        MasterDataRepository.USERENTITIES ->
            repository.userentities.first().find { it.id == id }?.name
        MasterDataRepository.USERFIELDS ->
            repository.allUserfields.first().find { it.id == id }?.name
        MasterDataRepository.USERS -> repository.users.first().find { it.id == id }?.username
        // Grocy asks about barcodes and conversions without naming them
        else -> null
    }
}

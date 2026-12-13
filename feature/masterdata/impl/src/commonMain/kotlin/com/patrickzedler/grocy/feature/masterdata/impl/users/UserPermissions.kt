package com.patrickzedler.grocy.feature.masterdata.impl.users

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.model.GrocyPermission
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Grocy's permission that includes every other one. */
internal const val ADMIN_PERMISSION = "ADMIN"

/** A permission of Grocy's tree as its page shows it. */
@Immutable
internal data class PermissionRow(
    val id: Int,
    val name: String,
    /** Granted itself or through a granted parent. */
    val checked: Boolean,
    /** False below a granted parent, which already includes it, like Grocy's disabled box. */
    val enabled: Boolean,
)

/**
 * Grocy's permissions page as groups: each permission below the root ([ADMIN_PERMISSION]) with
 * everything below it, the root alone first, depth first in the server's order.
 */
internal fun permissionGroups(
    permissions: List<GrocyPermission>,
    granted: Set<Int>,
): List<List<PermissionRow>> {
    val children = permissions.groupBy { it.parentId }
    fun subtree(permission: GrocyPermission, parentGranted: Boolean): List<PermissionRow> {
        val checked = parentGranted || permission.id in granted
        val row = PermissionRow(permission.id, permission.name, checked, !parentGranted)
        return listOf(row) + children[permission.id].orEmpty().flatMap { subtree(it, checked) }
    }
    return children[null].orEmpty().flatMap { root ->
        val rootRow = subtree(root, parentGranted = false).first()
        listOf(listOf(rootRow)) + children[root.id].orEmpty().map { subtree(it, rootRow.checked) }
    }
}

/** What Grocy's "Save" sends: the granted permissions that no granted parent includes. */
internal fun permissionsToSave(permissions: List<GrocyPermission>, granted: Set<Int>): Set<Int> =
    permissionGroups(permissions, granted).flatten()
        .filter { it.checked && it.enabled }
        .map { it.id }
        .toSet()

internal sealed interface PermissionsLoad {
    data object Loading : PermissionsLoad

    data object Offline : PermissionsLoad

    /** The server refused, e.g. without Grocy's permission to change permissions. */
    data class Failed(val serverMessage: String?) : PermissionsLoad

    data class Ready(val permissions: List<GrocyPermission>) : PermissionsLoad
}

internal sealed interface PermissionsEvent {
    data object Saved : PermissionsEvent

    data object Offline : PermissionsEvent

    data class Failed(val serverMessage: String?) : PermissionsEvent
}

/**
 * Grocy's permissions page of user [userId]: its tree of permissions, a granted one includes
 * everything below it. Online only, like Grocy, which keeps the permissions on the server.
 */
internal class UserPermissionsViewModel(
    private val userId: Int,
    private val repository: MasterDataRepository,
) : ViewModel() {

    var load by mutableStateOf<PermissionsLoad>(PermissionsLoad.Loading)
        private set

    /** The permissions the user is granted on the page, not saved yet. */
    var granted by mutableStateOf<Set<Int>>(emptySet())
        private set

    /** The user's name as Grocy shows it, null until known. */
    var userName by mutableStateOf<String?>(null)
        private set

    /** The user's own page, where giving up "All permissions" asks first like Grocy. */
    var isOwnAccount by mutableStateOf(false)
        private set

    /** True while the question about giving up the own "All permissions" is open. */
    var confirmsOwnAdminRemoval by mutableStateOf(false)
        private set

    var isSaving by mutableStateOf(false)
        private set

    private val eventChannel = Channel<PermissionsEvent>(Channel.BUFFERED)
    val events: Flow<PermissionsEvent> = eventChannel.receiveAsFlow()

    val groups: List<List<PermissionRow>>
        get() = (load as? PermissionsLoad.Ready)
            ?.let { permissionGroups(it.permissions, granted) }
            .orEmpty()

    init {
        reload()
    }

    fun reload() {
        load = PermissionsLoad.Loading
        viewModelScope.launch {
            userName = repository.users.first().find { it.id == userId }?.displayName
            isOwnAccount = repository.currentUserId.first() == userId
            load = try {
                val (permissions, granted) = coroutineScope {
                    val permissions = async { repository.permissions() }
                    val granted = async { repository.userPermissions(userId) }
                    permissions.await() to granted.await()
                }
                this@UserPermissionsViewModel.granted = granted
                PermissionsLoad.Ready(permissions)
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException.Unreachable) {
                PermissionsLoad.Offline
            } catch (e: GrocyApiException.HttpError) {
                PermissionsLoad.Failed(e.serverMessage)
            } catch (_: GrocyApiException) {
                PermissionsLoad.Failed(null)
            }
        }
    }

    /** Grants or takes permission [row]; the own "All permissions" asks before it goes. */
    fun setGranted(row: PermissionRow, on: Boolean) {
        if (!row.enabled) return
        if (!on && isOwnAccount && row.name == ADMIN_PERMISSION) {
            confirmsOwnAdminRemoval = true
            return
        }
        apply(row.id, on)
    }

    fun confirmOwnAdminRemoval() {
        confirmsOwnAdminRemoval = false
        val admin = groups.flatten().firstOrNull { it.name == ADMIN_PERMISSION } ?: return
        apply(admin.id, false)
    }

    fun dismissOwnAdminRemoval() {
        confirmsOwnAdminRemoval = false
    }

    private fun apply(id: Int, on: Boolean) {
        granted = if (on) granted + id else granted - id
    }

    fun save() {
        val ready = load as? PermissionsLoad.Ready ?: return
        if (isSaving) return
        isSaving = true
        viewModelScope.launch {
            val event = try {
                val ids = permissionsToSave(ready.permissions, granted)
                repository.setUserPermissions(userId, ids)
                granted = ids
                PermissionsEvent.Saved
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException.Unreachable) {
                PermissionsEvent.Offline
            } catch (e: GrocyApiException.HttpError) {
                PermissionsEvent.Failed(e.serverMessage)
            } catch (_: GrocyApiException) {
                PermissionsEvent.Failed(null)
            }
            isSaving = false
            eventChannel.send(event)
        }
    }
}

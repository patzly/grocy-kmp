package com.patrickzedler.grocy.core.data.sync

import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.toModel
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The chore executions and battery charge cycles tracked offline that were not sent because
 * someone else tracked them meanwhile, kept until the user saw the notice, also across restarts.
 */
class DiscardedExecutionsRepository(database: GrocyDatabase) {

    private val dao = database.pendingDao()

    /** The ones the user was not told about yet, oldest first. */
    val discarded: Flow<List<DiscardedExecution>> =
        dao.observeDiscardedExecutions().map { list -> list.mapNotNull { it.toModel() } }

    /** The user saw the notice about [ids]. */
    suspend fun dismiss(ids: List<Long>) {
        dao.deleteDiscardedExecutions(ids)
    }
}

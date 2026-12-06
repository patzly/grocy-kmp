package com.patrickzedler.grocy.core.model.sync

/**
 * Where a change the user made offline stands while the server has not taken it yet, e.g. a
 * checked off shopping list item or a completed task.
 */
enum class SyncState {
    /** Being sent, or about to be. */
    SENDING,

    /** The last attempt failed (offline, the server down); it is sent again by itself. */
    FAILED,
}

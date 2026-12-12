package com.patrickzedler.grocy.apps.wear

import com.patrickzedler.grocy.core.model.sync.PendingChange
import com.patrickzedler.grocy.core.model.sync.PendingChangeKind
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import com.patrickzedler.grocy.core.model.sync.PendingTarget
import com.patrickzedler.grocy.core.model.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WearPendingWorkerTest {

    private fun change(sync: SyncState) = PendingChange(
        target = PendingTarget.Task(1),
        kind = PendingChangeKind.TASK_DONE,
        name = "Mow",
        sync = sync,
    )

    @Test
    fun nothingWaitingNeedsNoWork() {
        assertFalse(needsSend(PendingOverview()))
    }

    @Test
    fun aWaitingChangeIsSentOnceANetworkIsThere() {
        assertTrue(needsSend(PendingOverview(changes = listOf(change(SyncState.SENDING)))))
    }

    @Test
    fun aFailedChangeIsTriedAgain() {
        assertTrue(needsSend(PendingOverview(changes = listOf(change(SyncState.FAILED)))))
    }
}

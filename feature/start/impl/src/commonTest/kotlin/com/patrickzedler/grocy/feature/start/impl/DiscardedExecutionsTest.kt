package com.patrickzedler.grocy.feature.start.impl

import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import kotlin.test.Test
import kotlin.test.assertEquals

class DiscardedExecutionsTest {

    private fun discarded(id: Long) = DiscardedExecution(
        id = id,
        kind = ExecutionKind.CHORE,
        objectId = 1,
        name = "Vacuum",
        trackedTime = "2026-12-05 10:00:00",
        serverLastTracked = "2026-12-05 09:30:00",
    )

    @Test
    fun everythingIsNewBeforeAnythingWasTold() {
        assertEquals(
            listOf(1L, 2L),
            discardedNews(listOf(discarded(1), discarded(2)), 0).map { it.id },
        )
    }

    @Test
    fun onlyWhatCameAfterTheLastNoticeIsNew() {
        assertEquals(listOf(3L), discardedNews(listOf(discarded(2), discarded(3)), 2).map { it.id })
    }

    @Test
    fun nothingIsNewOnceEverythingWasTold() {
        assertEquals(emptyList(), discardedNews(listOf(discarded(2)), 2))
    }
}

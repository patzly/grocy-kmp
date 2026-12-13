package com.patrickzedler.grocy.core.data.settings

import com.patrickzedler.grocy.core.testing.FakeSettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PaneLayoutRepositoryTest {

    @Test
    fun listAndDetailsShareTheWindowHalfAndHalfUntilChanged() = runTest {
        val repository = PaneLayoutRepository(
            FakeSettingsStore(),
            backgroundScope + UnconfinedTestDispatcher(testScheduler),
        )

        assertEquals(50, repository.listPaneWidth.value)
    }

    @Test
    fun theChosenWidthIsKeptForTheNextStart() = runTest {
        val store = FakeSettingsStore()
        val repository = PaneLayoutRepository(
            store,
            backgroundScope + UnconfinedTestDispatcher(testScheduler),
        )

        repository.saveListPaneWidth(0)

        assertEquals(0, store.listPaneWidth.value)
        assertEquals(0, repository.listPaneWidth.value)
    }

    @Test
    fun twoListsSideBySideKeepTheirOwnWidth() = runTest {
        val store = FakeSettingsStore()
        val repository = PaneLayoutRepository(
            store,
            backgroundScope + UnconfinedTestDispatcher(testScheduler),
        )

        repository.saveSplitColumnsWidth(100)

        assertEquals(100, repository.splitColumnsWidth.value)
        assertEquals(50, repository.listPaneWidth.value)
    }
}

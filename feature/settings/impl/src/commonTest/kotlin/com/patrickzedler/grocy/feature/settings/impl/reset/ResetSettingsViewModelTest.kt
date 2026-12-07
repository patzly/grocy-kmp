package com.patrickzedler.grocy.feature.settings.impl.reset

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class ResetSettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private var resets = 0
    private var restartRequired = false

    private val viewModel = ResetSettingsViewModel(
        reset = { resets++ },
        restartRequired = { restartRequired },
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun resetAsksBeforeItChangesAnything() = runTest {
        viewModel.onResetClick()
        advanceUntilIdle()

        assertTrue(viewModel.isAsking)
        assertEquals(0, resets)
    }

    @Test
    fun confirmedResetResetsOnceAndSaysSo() = runTest {
        viewModel.onResetClick()

        viewModel.confirm()
        viewModel.confirm()
        advanceUntilIdle()

        assertEquals(1, resets)
        assertEquals(ResetResult.RESET, viewModel.result)
        assertFalse(viewModel.isAsking)
        assertFalse(viewModel.isResetting)
    }

    @Test
    fun networkSettingsThatNeedARestartOfferIt() = runTest {
        restartRequired = true
        viewModel.onResetClick()

        viewModel.confirm()
        advanceUntilIdle()

        assertEquals(ResetResult.RESET_RESTART_REQUIRED, viewModel.result)
    }

    @Test
    fun dismissedQuestionResetsNothing() = runTest {
        viewModel.onResetClick()

        viewModel.dismiss()
        viewModel.confirm()
        advanceUntilIdle()

        assertFalse(viewModel.isAsking)
        assertEquals(0, resets)
    }

    @Test
    fun shownResultIsCleared() = runTest {
        viewModel.onResetClick()
        viewModel.confirm()
        advanceUntilIdle()

        viewModel.onResultShown()

        assertNull(viewModel.result)
    }
}

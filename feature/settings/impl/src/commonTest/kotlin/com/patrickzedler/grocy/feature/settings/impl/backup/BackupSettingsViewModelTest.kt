package com.patrickzedler.grocy.feature.settings.impl.backup

import com.patrickzedler.grocy.core.data.settings.SettingsBackup
import com.patrickzedler.grocy.core.model.AppTheme
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.testing.FakeAppLanguageStore
import com.patrickzedler.grocy.core.testing.FakeSettingsStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class BackupSettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val store = FakeSettingsStore()
    private var restartRequired = false

    private val viewModel = BackupSettingsViewModel(
        backup = SettingsBackup(store, FakeAppLanguageStore()),
        restartRequired = { restartRequired },
        today = { epochDayOf("2026-12-06")!! },
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun backupOf(appearance: AppearanceSettings): ByteArray =
        SettingsBackup(FakeSettingsStore(appearance = appearance), FakeAppLanguageStore())
            .export()
            .encodeToByteArray()

    @Test
    fun backupFileIsNamedAfterTodayAndHoldsTheSettings() = runTest {
        store.appearance.value = AppearanceSettings(theme = AppTheme.DARK)

        val file = viewModel.backupFile()

        assertEquals("grocy-settings-2026-12-06.grocysettings", file.name)
        assertTrue("DARK" in file.text)
    }

    @Test
    fun backupOpenedByAnotherAppAsksAtOnce() = runTest {
        val opened = backupOf(AppearanceSettings(theme = AppTheme.LIGHT))

        val viewModel = BackupSettingsViewModel(
            backup = SettingsBackup(store, FakeAppLanguageStore()),
            restartRequired = { restartRequired },
            openedFile = opened,
        )

        assertNotNull(viewModel.pendingRestore)
    }

    @Test
    fun openedFileThatIsNoBackupSaysSo() {
        val viewModel = BackupSettingsViewModel(
            backup = SettingsBackup(store, FakeAppLanguageStore()),
            restartRequired = { restartRequired },
            openedFile = "not a backup".encodeToByteArray(),
        )

        assertNull(viewModel.pendingRestore)
        assertEquals(BackupMessage.INVALID, viewModel.message)
    }

    @Test
    fun savingTellsWhetherTheFileWasWritten() {
        viewModel.onSaved(success = true)
        assertEquals(BackupMessage.SAVED, viewModel.message)

        viewModel.onSaved(success = false)
        assertEquals(BackupMessage.SAVE_FAILED, viewModel.message)
    }

    @Test
    fun pickedBackupAsksBeforeItReplacesAnything() = runTest {
        viewModel.onPicked(backupOf(AppearanceSettings(theme = AppTheme.LIGHT)))

        assertNotNull(viewModel.pendingRestore)
        assertEquals(AppearanceSettings(), store.appearance.value)
    }

    @Test
    fun confirmedRestoreAppliesTheFileAndSaysSo() = runTest {
        viewModel.onPicked(backupOf(AppearanceSettings(theme = AppTheme.LIGHT)))

        viewModel.confirmRestore()
        advanceUntilIdle()

        assertEquals(AppTheme.LIGHT, store.appearance.value.theme)
        assertEquals(BackupMessage.RESTORED, viewModel.message)
        assertNull(viewModel.pendingRestore)
        assertFalse(viewModel.isRestoring)
        assertFalse(viewModel.isRestartOffered)
    }

    @Test
    fun restoredNetworkSettingsThatNeedARestartOfferIt() = runTest {
        restartRequired = true
        viewModel.onPicked(backupOf(AppearanceSettings()))

        viewModel.confirmRestore()
        advanceUntilIdle()

        assertTrue(viewModel.isRestartOffered)
    }

    @Test
    fun dismissedRestoreChangesNothing() = runTest {
        viewModel.onPicked(backupOf(AppearanceSettings(theme = AppTheme.LIGHT)))

        viewModel.dismissRestore()
        advanceUntilIdle()

        assertNull(viewModel.pendingRestore)
        assertEquals(AppearanceSettings(), store.appearance.value)
    }

    @Test
    fun otherFileOrNewerBackupIsNamedWithoutAsking() {
        viewModel.onPicked("%PDF-1.7".encodeToByteArray())
        assertEquals(BackupMessage.INVALID, viewModel.message)

        viewModel.onPicked(
            """{"format":"grocy-kmp-settings","version":99,"settings":{}}""".encodeToByteArray(),
        )
        assertEquals(BackupMessage.FROM_NEWER_VERSION, viewModel.message)
        assertNull(viewModel.pendingRestore)
    }

    @Test
    fun shownMessageIsCleared() {
        viewModel.onSaved(success = true)

        viewModel.onMessageShown()

        assertNull(viewModel.message)
    }
}

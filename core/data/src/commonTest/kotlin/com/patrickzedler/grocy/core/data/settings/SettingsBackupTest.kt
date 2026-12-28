package com.patrickzedler.grocy.core.data.settings

import com.patrickzedler.grocy.core.model.AppColor
import com.patrickzedler.grocy.core.model.AppDateFormat
import com.patrickzedler.grocy.core.model.AppTheme
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.BehaviorSettings
import com.patrickzedler.grocy.core.model.ProductFactsSource
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.model.calendar.CalendarView
import com.patrickzedler.grocy.core.model.chores.ChoresOverviewOptions
import com.patrickzedler.grocy.core.model.network.NetworkSettings
import com.patrickzedler.grocy.core.model.network.ProxyType
import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.core.model.notifications.NotificationSettings
import com.patrickzedler.grocy.core.model.scanner.ScannerForm
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingModeSettings
import com.patrickzedler.grocy.core.model.start.StartLayout
import com.patrickzedler.grocy.core.model.stock.StockOverviewField
import com.patrickzedler.grocy.core.model.stock.StockOverviewGrouping
import com.patrickzedler.grocy.core.model.stock.StockOverviewOptions
import com.patrickzedler.grocy.core.testing.FakeAppLanguageStore
import com.patrickzedler.grocy.core.testing.FakeSettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class SettingsBackupTest {

    private val changed = FakeSettingsStore(
        scannerEngine = ScannerEngine.ML_KIT,
        scanDueDates = false,
        scannerOptions = ScannerOptions(frontCamera = true, hardwareScanner = true),
        appearance = AppearanceSettings(theme = AppTheme.DARK, color = AppColor.DYNAMIC, hue = 20f),
        stockOverviewOptions = StockOverviewOptions(
            fields = setOf(StockOverviewField.VALUE),
            grouping = StockOverviewGrouping.PRODUCT_GROUP,
        ),
        shoppingModeSettings = ShoppingModeSettings(syncIntervalSeconds = 30, smallerText = true),
        behaviorSettings = BehaviorSettings(productFactsSources = setOf(ProductFactsSource.FOOD)),
        scannerForms = setOf(ScannerForm.PURCHASE),
        choresOverviewOptions = ChoresOverviewOptions(ascending = false, sortUserfield = "room"),
        calendarView = CalendarView.MONTH,
        networkSettings = NetworkSettings(
            httpProxyEnabled = true,
            httpProxyHost = "proxy.lan",
            httpProxyPort = 1080,
            proxyType = ProxyType.SOCKS,
            loadingTimeoutSeconds = 90,
        ),
    ).apply {
        startLayout.value = "layout"
        listPaneWidth.value = 33
        splitColumnsWidth.value = 0
    }

    @Test
    fun restoringABackupOnAnotherDeviceBringsBackEverySetting() = runTest {
        val text = SettingsBackup(changed, FakeAppLanguageStore()).export()
        val other = FakeSettingsStore()
        val backup = SettingsBackup(other, FakeAppLanguageStore())

        val content = assertIs<BackupContent.Settings>(backup.read(text))
        val restored = backup.restore(content)

        assertEquals(content.sections, restored)
        assertEquals(changed.scannerEngine.value, other.scannerEngine.value)
        assertEquals(changed.scanDueDates.value, other.scanDueDates.value)
        assertEquals(changed.scannerOptions.value, other.scannerOptions.value)
        assertEquals(changed.appearance.value, other.appearance.value)
        assertEquals(changed.stockOverviewOptions.value, other.stockOverviewOptions.value)
        assertEquals(changed.shoppingModeSettings.value, other.shoppingModeSettings.value)
        assertEquals(changed.behaviorSettings.value, other.behaviorSettings.value)
        assertEquals(changed.scannerForms.value, other.scannerForms.value)
        assertEquals(changed.choresOverviewOptions.value, other.choresOverviewOptions.value)
        assertEquals(changed.calendarView.value, other.calendarView.value)
        assertEquals(changed.networkSettings.value, other.networkSettings.value)
        assertEquals("layout", other.startLayout.value)
        assertEquals(33, other.listPaneWidth.value)
        assertEquals(0, other.splitColumnsWidth.value)
    }

    @Test
    fun resetBringsBackWhatANewInstallationHas() = runTest {
        // A new installation stores no layout and width, which read as the default ones
        val fresh = FakeSettingsStore().apply {
            startLayout.value = StartLayout.Default.stored()
            listPaneWidth.value = PaneLayoutRepository.DEFAULT_LIST_PANE_WIDTH
            splitColumnsWidth.value = PaneLayoutRepository.DEFAULT_LIST_PANE_WIDTH
        }

        SettingsBackup(changed, FakeAppLanguageStore()).reset()

        assertEquals(
            SettingsBackup(fresh, FakeAppLanguageStore()).export(),
            SettingsBackup(changed, FakeAppLanguageStore()).export(),
        )
    }

    @Test
    fun languageIsRestoredToo() = runTest {
        val text = SettingsBackup(changed, FakeAppLanguageStore("pt-BR")).export()
        val language = FakeAppLanguageStore()
        val backup = SettingsBackup(FakeSettingsStore(), language)

        backup.restore(assertIs<BackupContent.Settings>(backup.read(text)))

        assertEquals("pt-BR", language.language.value)
    }

    @Test
    fun backupInTheSystemsLanguageBringsThatBack() = runTest {
        val text = SettingsBackup(changed, FakeAppLanguageStore()).export()
        val language = FakeAppLanguageStore("de")
        val backup = SettingsBackup(FakeSettingsStore(), language)

        backup.restore(assertIs<BackupContent.Settings>(backup.read(text)))

        assertNull(language.language.value)
    }

    @Test
    fun languageStaysWithoutOneInTheFileOrAnUnknownOne() = runTest {
        val language = FakeAppLanguageStore("de")
        val backup = SettingsBackup(FakeSettingsStore(), language)

        for (settings in listOf(""""calendarView": "WEEK"""", """"language": "tlh"""")) {
            backup.restore(assertIs<BackupContent.Settings>(backup.read(backupOf(settings))))
        }

        assertEquals("de", language.language.value)
    }

    @Test
    fun theSameLanguageDoesNotRestartTheScreen() = runTest {
        val language = FakeAppLanguageStore("de")
        val backup = SettingsBackup(FakeSettingsStore(), language)

        backup.restore(assertIs<BackupContent.Settings>(backup.read(backup.export())))

        assertEquals(0, language.changes)
    }

    @Test
    fun resetKeepsTheLanguage() = runTest {
        val language = FakeAppLanguageStore("de")

        SettingsBackup(changed, language).reset()

        assertEquals("de", language.language.value)
    }

    @Test
    fun notificationsStayOutOfABackup() = runTest {
        val defaults = NotificationSettings()
        val stock = defaults[NotificationKind.STOCK].copy(enabled = true)
        val store = FakeSettingsStore(
            notificationSettings = defaults.with(NotificationKind.STOCK, stock),
        )

        val text = SettingsBackup(store, FakeAppLanguageStore()).export()

        assertFalse("notification" in text.lowercase())
        assertFalse("certificate" in text.lowercase())
    }

    @Test
    fun fileOfTheFirstFormatStaysReadable() = runTest {
        // Files users keep, so this format must stay readable
        val text = """
            {
              "format": "grocy-kmp-settings",
              "version": 1,
              "settings": {
                "appearance": {
                  "theme": "DARK", "hue": 200.0, "dateFormat": "DAY_MONTH_YEAR_DOTS"
                },
                "scannerEngine": "ML_KIT",
                "stockOverview": {"fields": ["VALUE", "AMOUNT"], "ascending": false},
                "shoppingMode": {"autoSync": false, "syncIntervalSeconds": 60},
                "calendarView": "WEEK"
              }
            }
        """.trimIndent()
        val store = FakeSettingsStore()
        val backup = SettingsBackup(store, FakeAppLanguageStore())

        backup.restore(assertIs<BackupContent.Settings>(backup.read(text)))

        assertEquals(
            AppearanceSettings(
                theme = AppTheme.DARK,
                hue = 200f,
                dateFormat = AppDateFormat.DAY_MONTH_YEAR_DOTS,
            ),
            store.appearance.value,
        )
        assertEquals(ScannerEngine.ML_KIT, store.scannerEngine.value)
        assertEquals(
            StockOverviewOptions(
                fields = setOf(StockOverviewField.VALUE, StockOverviewField.AMOUNT),
                ascending = false,
            ),
            store.stockOverviewOptions.value,
        )
        assertEquals(
            ShoppingModeSettings(autoSync = false, syncIntervalSeconds = 60),
            store.shoppingModeSettings.value,
        )
        assertEquals(CalendarView.WEEK, store.calendarView.value)
    }

    @Test
    fun shortMessagesAreBackedUpAndRestored() = runTest {
        val source = FakeSettingsStore()
        source.setAppearance(AppearanceSettings(shortMessages = true))
        val text = SettingsBackup(source, FakeAppLanguageStore()).export()
        val store = FakeSettingsStore()
        val backup = SettingsBackup(store, FakeAppLanguageStore())

        backup.restore(assertIs<BackupContent.Settings>(backup.read(text)))

        assertEquals(true, store.appearance.value.shortMessages)
    }

    @Test
    fun tallDialogsAreBackedUpAndRestored() = runTest {
        val source = FakeSettingsStore()
        source.setAppearance(AppearanceSettings(tallDialogs = true))
        val text = SettingsBackup(source, FakeAppLanguageStore()).export()
        val store = FakeSettingsStore()
        val backup = SettingsBackup(store, FakeAppLanguageStore())

        backup.restore(assertIs<BackupContent.Settings>(backup.read(text)))

        assertEquals(true, store.appearance.value.tallDialogs)
    }

    @Test
    fun sectionsANewerVersionChangedAreSkippedAndTheOthersRestored() = runTest {
        val text = backupOf(
            """"stockOverview": {"fields": ["A_FIELD_OF_THE_FUTURE"]},""" +
                """"appearance": {"theme": "NEON", "contrast": "HIGH"},""" +
                """"futureSection": {"x": 1}""",
        )
        val store = FakeSettingsStore()
        val backup = SettingsBackup(store, FakeAppLanguageStore())
        val content = assertIs<BackupContent.Settings>(backup.read(text))

        val restored = backup.restore(content)

        assertEquals(1, restored)
        assertEquals(StockOverviewOptions(), store.stockOverviewOptions.value)
        assertEquals(AppTheme.SYSTEM, store.appearance.value.theme)
        assertEquals("HIGH", store.appearance.value.contrast.name)
    }

    @Test
    fun valuesTheAppWouldNotAcceptFallBackToTheDefaults() = runTest {
        val text = backupOf(
            """"shoppingMode": {"syncIntervalSeconds": 0},""" +
                """"appearance": {"hue": 999.0},""" +
                """"network": {"httpProxyHost": "a b", "httpProxyPort": 0,""" +
                """ "loadingTimeoutSeconds": 1},""" +
                """"listPaneWidth": 150""",
        )
        val store = FakeSettingsStore()
        val backup = SettingsBackup(store, FakeAppLanguageStore())

        backup.restore(assertIs<BackupContent.Settings>(backup.read(text)))

        assertEquals(ShoppingModeSettings(), store.shoppingModeSettings.value)
        assertEquals(AppearanceSettings(), store.appearance.value)
        assertEquals(NetworkSettings(), store.networkSettings.value)
        assertNull(store.listPaneWidth.value)
    }

    @Test
    fun otherFilesAreNoBackup() {
        val backup = SettingsBackup(FakeSettingsStore(), FakeAppLanguageStore())

        assertEquals(BackupContent.Invalid, backup.read("not json"))
        assertEquals(BackupContent.Invalid, backup.read("[1, 2]"))
        assertEquals(BackupContent.Invalid, backup.read("""{"format": "other", "version": 1}"""))
        assertEquals(BackupContent.Invalid, backup.read(backupOf(""""unknown": 1""")))
        assertEquals(BackupContent.Invalid, backup.read(" ".repeat(1_000_001)))
    }

    @Test
    fun fileOfANewerFormatIsNamedAsSuch() {
        val backup = SettingsBackup(FakeSettingsStore(), FakeAppLanguageStore())

        val content = backup.read(
            """{"format": "grocy-kmp-settings", "version": 2, "settings": {}}""",
        )

        assertEquals(BackupContent.FromNewerVersion, content)
    }

    private fun backupOf(settings: String) =
        """{"format": "grocy-kmp-settings", "version": 1, "settings": {$settings}}"""
}

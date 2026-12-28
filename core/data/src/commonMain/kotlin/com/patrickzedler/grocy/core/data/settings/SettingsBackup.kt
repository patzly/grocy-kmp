package com.patrickzedler.grocy.core.data.settings

import com.patrickzedler.grocy.core.data.language.AppLanguageStore
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.BehaviorSettings
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.model.batteries.BatteriesJournalOptions
import com.patrickzedler.grocy.core.model.batteries.BatteriesOverviewOptions
import com.patrickzedler.grocy.core.model.calendar.CalendarView
import com.patrickzedler.grocy.core.model.chores.ChoresJournalOptions
import com.patrickzedler.grocy.core.model.chores.ChoresOverviewOptions
import com.patrickzedler.grocy.core.model.equipment.EquipmentOptions
import com.patrickzedler.grocy.core.model.network.NetworkSettings
import com.patrickzedler.grocy.core.model.recipes.RecipesOptions
import com.patrickzedler.grocy.core.model.resolveAppLanguage
import com.patrickzedler.grocy.core.model.scanner.ScannerForm
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListOptions
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingModeSettings
import com.patrickzedler.grocy.core.model.start.StartLayout
import com.patrickzedler.grocy.core.model.stock.StockOverviewOptions
import com.patrickzedler.grocy.core.model.tasks.TasksOverviewOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** What reading a backup file found. */
sealed interface BackupContent {
    /** Settings to restore, [sections] of them; nothing is applied yet. */
    class Settings internal constructor(
        internal val values: JsonObject,
        val sections: Int,
    ) : BackupContent

    /** No backup of this app, or damaged. */
    data object Invalid : BackupContent

    /** Written by a newer version of the app, whose format this one does not know. */
    data object FromNewerVersion : BackupContent
}

/**
 * The settings of this device as a file: everything chosen in the settings and on the pages
 * (appearance, scanner, behavior, network, the options of lists and tables, the start screen),
 * the same format on every platform. Logins, certificates and notifications stay out: logins
 * and the certificates the user trusted are secrets or decide whom the app trusts, and
 * notifications need the permission on the device they run on.
 *
 * Each setting is its own section. Restoring applies those it can read and keeps the others,
 * so a file of an older or newer version restores what both know. [reset] returns the same
 * settings to their defaults, only the language stays.
 */
class SettingsBackup(
    private val store: SettingsStore,
    private val languageStore: AppLanguageStore,
) {

    private val sections: List<Section<*>> = listOf(
        Section(
            "appearance",
            AppearanceSettings.serializer(),
            store.appearance,
            AppearanceSettings(),
            store::setAppearance,
        ) {
            appearanceOf(
                it.theme.name,
                it.color.name,
                it.hue,
                it.contrast.name,
                it.style.name,
                it.dateFormat.name,
                it.tallDialogs,
                it.shortMessages,
            )
        },
        Section(
            "scannerEngine",
            ScannerEngine.serializer(),
            store.scannerEngine,
            ScannerEngine.ZXING,
            store::setScannerEngine,
        ),
        Section(
            "scanDueDates",
            Boolean.serializer(),
            store.scanDueDates,
            true,
            store::setScanDueDates,
        ),
        Section(
            "scannerOptions",
            ScannerOptions.serializer(),
            store.scannerOptions,
            ScannerOptions(),
            store::setScannerOptions,
        ) {
            it.copy(
                hardwareScannerAction = it.hardwareScannerAction.take(MAX_TEXT_LENGTH),
                hardwareScannerExtra = it.hardwareScannerExtra.take(MAX_TEXT_LENGTH),
            )
        },
        Section(
            "scannerForms",
            SetSerializer(ScannerForm.serializer()),
            store.scannerForms,
            emptySet(),
            store::setScannerForms,
        ),
        Section(
            "behavior",
            BehaviorSettings.serializer(),
            store.behaviorSettings,
            BehaviorSettings(),
            store::setBehaviorSettings,
        ),
        Section(
            "network",
            NetworkSettings.serializer(),
            store.networkSettings,
            NetworkSettings(),
            store::setNetworkSettings,
        ) {
            NetworkSettings.of(
                useTor = it.useTor,
                httpProxyEnabled = it.httpProxyEnabled,
                httpProxyHost = it.httpProxyHost,
                httpProxyPort = it.httpProxyPort,
                proxyType = it.proxyType.name,
                loadingTimeoutSeconds = it.loadingTimeoutSeconds,
            )
        },
        Section(
            key = "startLayout",
            serializer = String.serializer(),
            current = store.startLayout,
            default = StartLayout.Default.stored(),
            apply = { layout ->
                if (layout.length <= MAX_LAYOUT_LENGTH) store.setStartLayout(layout)
            },
        ),
        Section(
            key = "listPaneWidth",
            serializer = Int.serializer(),
            current = store.listPaneWidth,
            default = PaneLayoutRepository.DEFAULT_LIST_PANE_WIDTH,
            apply = { percent -> if (percent in 0..100) store.setListPaneWidth(percent) },
        ),
        Section(
            key = "splitColumnsWidth",
            serializer = Int.serializer(),
            current = store.splitColumnsWidth,
            default = PaneLayoutRepository.DEFAULT_LIST_PANE_WIDTH,
            apply = { percent -> if (percent in 0..100) store.setSplitColumnsWidth(percent) },
        ),
        Section(
            "stockOverview",
            StockOverviewOptions.serializer(),
            store.stockOverviewOptions,
            StockOverviewOptions(),
            store::setStockOverviewOptions,
        ),
        Section(
            "shoppingList",
            ShoppingListOptions.serializer(),
            store.shoppingListOptions,
            ShoppingListOptions(),
            store::setShoppingListOptions,
        ),
        Section(
            "shoppingMode",
            ShoppingModeSettings.serializer(),
            store.shoppingModeSettings,
            ShoppingModeSettings(),
            store::setShoppingModeSettings,
        ) {
            ShoppingModeSettings.of(
                autoSync = it.autoSync,
                syncIntervalSeconds = it.syncIntervalSeconds,
                keepScreenOn = it.keepScreenOn,
                doneItemsLast = it.doneItemsLast,
                unknownProductAsNote = it.unknownProductAsNote,
                showWhenLocked = it.showWhenLocked,
                smallerText = it.smallerText,
            )
        },
        Section(
            "recipes",
            RecipesOptions.serializer(),
            store.recipesOptions,
            RecipesOptions(),
            store::setRecipesOptions,
        ),
        Section(
            "choresOverview",
            ChoresOverviewOptions.serializer(),
            store.choresOverviewOptions,
            ChoresOverviewOptions(),
            store::setChoresOverviewOptions,
        ),
        Section(
            "choresJournal",
            ChoresJournalOptions.serializer(),
            store.choresJournalOptions,
            ChoresJournalOptions(),
            store::setChoresJournalOptions,
        ),
        Section(
            "tasksOverview",
            TasksOverviewOptions.serializer(),
            store.tasksOverviewOptions,
            TasksOverviewOptions(),
            store::setTasksOverviewOptions,
        ),
        Section(
            "batteriesOverview",
            BatteriesOverviewOptions.serializer(),
            store.batteriesOverviewOptions,
            BatteriesOverviewOptions(),
            store::setBatteriesOverviewOptions,
        ),
        Section(
            "batteriesJournal",
            BatteriesJournalOptions.serializer(),
            store.batteriesJournalOptions,
            BatteriesJournalOptions(),
            store::setBatteriesJournalOptions,
        ),
        Section(
            "equipment",
            EquipmentOptions.serializer(),
            store.equipmentOptions,
            EquipmentOptions(),
            store::setEquipmentOptions,
        ),
        Section(
            "calendarView",
            CalendarView.serializer(),
            store.calendarView,
            CalendarView.Default,
            store::setCalendarView,
        ),
    )

    /** Empty for the system's language. Applied last, as it restarts the screen. */
    private val language = Section(
        key = "language",
        serializer = String.serializer(),
        current = languageStore.language.map { it.orEmpty() },
        default = "",
        apply = ::applyLanguage,
    )

    private val savedSections = sections + language

    private fun applyLanguage(tag: String) {
        val known = resolveAppLanguage(tag)
        // A language only a newer version has keeps the current one
        if (tag.isNotBlank() && known == null) return
        if (known != languageStore.language.value) languageStore.setLanguage(known)
    }

    /** The current settings as the text of a backup file. */
    suspend fun export(): String {
        val settings = buildJsonObject {
            savedSections.forEach { section -> section.export()?.let { put(section.key, it) } }
        }
        val file = buildJsonObject {
            put(FORMAT_KEY, JsonPrimitive(FORMAT))
            put(VERSION_KEY, JsonPrimitive(VERSION))
            put(SETTINGS_KEY, settings)
        }
        return BackupJson.encodeToString(JsonObject.serializer(), file)
    }

    /** Reads the [text] of a backup file without applying anything. */
    fun read(text: String): BackupContent {
        if (text.length > MAX_FILE_LENGTH) return BackupContent.Invalid
        val file = try {
            BackupJson.parseToJsonElement(text).jsonObject
        } catch (_: SerializationException) {
            return BackupContent.Invalid
        } catch (_: IllegalArgumentException) {
            return BackupContent.Invalid
        }
        val format = (file[FORMAT_KEY] as? JsonPrimitive)?.contentOrNull
        val version = (file[VERSION_KEY] as? JsonPrimitive)?.intOrNull
        val settings = file[SETTINGS_KEY] as? JsonObject
        return when {
            format != FORMAT || version == null || settings == null -> BackupContent.Invalid
            version > VERSION -> BackupContent.FromNewerVersion
            else -> {
                val known = savedSections.count { it.key in settings }
                if (known == 0) {
                    BackupContent.Invalid
                } else {
                    BackupContent.Settings(settings, known)
                }
            }
        }
    }

    /** Applies the settings [content] holds; returns how many of its sections were readable. */
    suspend fun restore(content: BackupContent.Settings): Int =
        savedSections.count { section -> section.restore(content.values) }

    /** Returns every setting but the language to its default, what a new installation has. */
    suspend fun reset() {
        sections.forEach { it.reset() }
    }

    /**
     * One setting: its [key] in the file, how it is written, read from the [store], its
     * [default] and how it is stored.
     * [sanitize] keeps values a file could hold but the app's own input would never allow out.
     */
    private class Section<T : Any>(
        val key: String,
        val serializer: KSerializer<T>,
        val current: Flow<T?>,
        val default: T,
        val apply: suspend (T) -> Unit,
        val sanitize: (T) -> T = { it },
    ) {
        suspend fun export() =
            current.first()?.let { BackupJson.encodeToJsonElement(serializer, it) }

        suspend fun restore(values: JsonObject): Boolean {
            val element = values[key] ?: return false
            val value = try {
                BackupJson.decodeFromJsonElement(serializer, element)
            } catch (_: SerializationException) {
                return false
            } catch (_: IllegalArgumentException) {
                return false
            }
            apply(sanitize(value))
            return true
        }

        suspend fun reset() = apply(default)
    }

    companion object {
        /** The type of a backup file, the app's own so that opening one restores it. */
        const val MIME_TYPE = "application/vnd.grocy-kmp.settings+json"

        /** The extension of a backup file. */
        const val EXTENSION = "grocysettings"

        private const val FORMAT = "grocy-kmp-settings"
        private const val VERSION = 1
        private const val FORMAT_KEY = "format"
        private const val VERSION_KEY = "version"
        private const val SETTINGS_KEY = "settings"
        private const val MAX_FILE_LENGTH = 1_000_000
        private const val MAX_LAYOUT_LENGTH = 100_000
        private const val MAX_TEXT_LENGTH = 200

        // Unknown fields come from newer versions, unknown enum values fall back to defaults
        private val BackupJson = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            prettyPrint = true
        }
    }
}

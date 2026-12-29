package com.patrickzedler.grocy.core.model

import com.patrickzedler.grocy.core.model.text.DateFieldOrder
import kotlinx.serialization.Serializable

/** The order of typed dates, [AUTOMATIC] follows how the app's language writes dates. */
enum class DateInputOrder(val fixed: DateFieldOrder?) {
    AUTOMATIC(null),
    DAY_FIRST(DateFieldOrder.DAY_MONTH_YEAR),
    MONTH_FIRST(DateFieldOrder.MONTH_DAY_YEAR),
    YEAR_FIRST(DateFieldOrder.YEAR_MONTH_DAY),
}

/** The open product databases that can fill in a new product by its barcode. */
enum class ProductFactsSource(val title: String, val domain: String) {
    FOOD("Open Food Facts", "openfoodfacts.org"),
    BEAUTY("Open Beauty Facts", "openbeautyfacts.org"),
    PET_FOOD("Open Pet Food Facts", "openpetfoodfacts.org"),
    PRODUCTS("Open Products Facts", "openproductsfacts.org"),
}

/**
 * How the app behaves, kept on the device: the databases asked about unknown barcodes (none
 * until chosen, a barcode only leaves for them with the user's consent), typed dates instead
 * of the date picker, whether a barcode created by a purchase keeps its amount, what the app
 * icon offers, whether the start screen has its scan button, how time pickers open and whether
 * prices are typed without a decimal separator.
 */
@Serializable
data class BehaviorSettings(
    val productFactsSources: Set<ProductFactsSource> = emptySet(),
    val dateKeyboard: Boolean = false,
    val dateInputOrder: DateInputOrder = DateInputOrder.AUTOMATIC,
    val barcodeUsesAmount: Boolean = true,
    /** Whether a product filled in from a database gets its brand before its name. */
    val brandInProductName: Boolean = false,
    /** What a long press on the app icon offers (Android). */
    val launcherShortcuts: Set<LauncherShortcut> = LauncherShortcut.DEFAULT,
    /** Whether the start screen shows "Consume" with a scan icon as button above its list. */
    val startScanButton: Boolean = true,
    /** Whether time pickers open with their text input, as the user switched one last. */
    val timeInput: Boolean = false,
    /** Whether the last digits typed into a price are its decimal places, "119" for 1.19. */
    val centsPrices: Boolean = false,
) {
    companion object {
        /** Settings from their stored parts; missing or unknown values fall back to defaults. */
        fun of(
            productFactsSources: String?,
            dateKeyboard: Boolean?,
            dateInputOrder: String?,
            barcodeUsesAmount: Boolean?,
            brandInProductName: Boolean? = null,
            launcherShortcuts: String? = null,
            startScanButton: Boolean? = null,
            timeInput: Boolean? = null,
            centsPrices: Boolean? = null,
        ): BehaviorSettings {
            val default = BehaviorSettings()
            return BehaviorSettings(
                productFactsSources = productFactsSources.orEmpty().split(',')
                    .mapNotNull { name -> ProductFactsSource.entries.find { it.name == name } }
                    .toSet(),
                dateKeyboard = dateKeyboard ?: default.dateKeyboard,
                dateInputOrder = DateInputOrder.entries.find { it.name == dateInputOrder }
                    ?: default.dateInputOrder,
                barcodeUsesAmount = barcodeUsesAmount ?: default.barcodeUsesAmount,
                brandInProductName = brandInProductName ?: default.brandInProductName,
                // Stored but empty means the user turned off all
                launcherShortcuts = launcherShortcuts?.split(',')
                    ?.mapNotNull { name -> LauncherShortcut.entries.find { it.name == name } }
                    ?.toSet()
                    ?: default.launcherShortcuts,
                startScanButton = startScanButton ?: default.startScanButton,
                timeInput = timeInput ?: default.timeInput,
                centsPrices = centsPrices ?: default.centsPrices,
            )
        }

        /** The sources as they are stored, enum names joined with commas. */
        fun storedSources(sources: Set<ProductFactsSource>): String =
            sources.joinToString(",") { it.name }

        /** The shortcuts as they are stored, like [storedSources]. */
        fun storedShortcuts(shortcuts: Set<LauncherShortcut>): String =
            shortcuts.joinToString(",") { it.name }
    }
}

package com.patrickzedler.grocy.core.data.settings

import com.patrickzedler.grocy.core.model.AppColor
import com.patrickzedler.grocy.core.model.AppContrast
import com.patrickzedler.grocy.core.model.AppDateFormat
import com.patrickzedler.grocy.core.model.AppPaletteStyle
import com.patrickzedler.grocy.core.model.AppTheme
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Stored engine name, falling back to the default for missing or unknown values. */
internal fun scannerEngineOf(storedName: String?): ScannerEngine =
    ScannerEngine.entries.firstOrNull { it.name == storedName } ?: ScannerEngine.ZXING

/**
 * Appearance from its stored parts. Missing or unknown values (e.g. from a newer version) fall
 * back to the default, a hue outside 0 to 360 degrees as well.
 */
internal fun appearanceOf(
    theme: String?,
    color: String?,
    hue: Float?,
    contrast: String?,
    style: String? = null,
    dateFormat: String? = null,
    tallDialogs: Boolean? = null,
    shortMessages: Boolean? = null,
): AppearanceSettings {
    val default = AppearanceSettings()
    return AppearanceSettings(
        theme = AppTheme.entries.firstOrNull { it.name == theme } ?: default.theme,
        color = AppColor.entries.firstOrNull { it.name == color } ?: default.color,
        hue = hue?.takeIf { it in 0f..360f } ?: default.hue,
        style = AppPaletteStyle.entries.firstOrNull { it.name == style } ?: default.style,
        contrast = AppContrast.entries.firstOrNull { it.name == contrast } ?: default.contrast,
        dateFormat = AppDateFormat.entries.firstOrNull { it.name == dateFormat }
            ?: default.dateFormat,
        tallDialogs = tallDialogs ?: default.tallDialogs,
        shortMessages = shortMessages ?: default.shortMessages,
    )
}

private val OptionsJson = Json { ignoreUnknownKeys = true }

/**
 * Stored scanner options; missing or unreadable ones (e.g. of a newer version) are the defaults.
 */
internal fun scannerOptionsOf(stored: String?): ScannerOptions = stored?.let {
    try {
        OptionsJson.decodeFromString<ScannerOptions>(it)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
} ?: ScannerOptions()

internal fun ScannerOptions.stored(): String = OptionsJson.encodeToString(this)

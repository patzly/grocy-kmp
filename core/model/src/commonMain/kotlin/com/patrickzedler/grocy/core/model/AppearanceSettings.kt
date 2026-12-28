package com.patrickzedler.grocy.core.model

import kotlinx.serialization.Serializable

/** How the app looks, chosen in the general settings. */
@Serializable
data class AppearanceSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val color: AppColor = AppColor.STATIC,
    /** Hue of the seed color for [AppColor.STATIC], 0 to 360 degrees. */
    val hue: Float = DEFAULT_HUE,
    /** Variant of the color scheme for [AppColor.STATIC]. */
    val style: AppPaletteStyle = AppPaletteStyle.TONAL_SPOT,
    val contrast: AppContrast = AppContrast.STANDARD,
    val dateFormat: AppDateFormat = AppDateFormat.SYSTEM,
    /** Dialogs grow to nearly the window's height instead of Material's 600 dp. */
    val tallDialogs: Boolean = false,
    /** Every message at the bottom closes after Material's short time, also those to undo. */
    val shortMessages: Boolean = false,
) {
    companion object {
        /** Grocy green. */
        const val DEFAULT_HUE = 154f
    }
}

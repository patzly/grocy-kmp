package com.patrickzedler.grocy.core.data.settings

import com.patrickzedler.grocy.core.model.AppDateFormat
import com.patrickzedler.grocy.core.model.AppPaletteStyle
import com.patrickzedler.grocy.core.model.AppTheme
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.ScannerEngine
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingValuesTest {

    @Test
    fun storedEngineNameIsRead() {
        assertEquals(ScannerEngine.ML_KIT, scannerEngineOf("ML_KIT"))
        assertEquals(ScannerEngine.ZXING, scannerEngineOf("ZXING"))
    }

    @Test
    fun missingOrUnknownEngineIsZxing() {
        assertEquals(ScannerEngine.ZXING, scannerEngineOf(null))
        assertEquals(ScannerEngine.ZXING, scannerEngineOf("REMOVED_ENGINE"))
    }

    @Test
    fun missingAppearanceIsTheDefault() {
        assertEquals(AppearanceSettings(), appearanceOf(null, null, null, null))
    }

    @Test
    fun unknownAppearanceValuesFallBackOneByOne() {
        assertEquals(
            AppearanceSettings(theme = AppTheme.DARK),
            appearanceOf(theme = "DARK", color = "RAINBOW", hue = 400f, contrast = "EXTREME"),
        )
    }

    @Test
    fun shortMessagesAreReadAndOffWhenNeverStored() {
        assertEquals(
            true,
            appearanceOf(null, null, null, null, shortMessages = true).shortMessages,
        )
        assertEquals(false, appearanceOf(null, null, null, null).shortMessages)
    }

    @Test
    fun tallDialogsAreReadAndOffWhenNeverStored() {
        assertEquals(true, appearanceOf(null, null, null, null, tallDialogs = true).tallDialogs)
        assertEquals(false, appearanceOf(null, null, null, null).tallDialogs)
    }

    @Test
    fun storedDateFormatIsReadAndAnUnknownOneIsTheSystems() {
        assertEquals(
            AppDateFormat.ISO,
            appearanceOf(null, null, null, null, dateFormat = "ISO").dateFormat,
        )
        assertEquals(
            AppDateFormat.SYSTEM,
            appearanceOf(null, null, null, null, dateFormat = "JULIAN").dateFormat,
        )
    }

    @Test
    fun storedPaletteStyleIsRead() {
        assertEquals(
            AppPaletteStyle.MONOCHROME,
            appearanceOf(null, null, null, null, style = "MONOCHROME").style,
        )
    }

    @Test
    fun removedPaletteStyleIsTonalSpot() {
        // Expressive, fruit salad, fidelity and content were offered once
        assertEquals(
            AppPaletteStyle.TONAL_SPOT,
            appearanceOf(null, null, null, null, style = "FRUIT_SALAD").style,
        )
    }

    @Test
    fun unknownPaletteStyleIsTonalSpot() {
        assertEquals(
            AppPaletteStyle.TONAL_SPOT,
            appearanceOf(null, null, null, null, style = "SPRINKLES").style,
        )
    }

    @Test
    fun invalidHueFallsBackToTheDefault() {
        assertEquals(AppearanceSettings.DEFAULT_HUE, appearanceOf(null, null, Float.NaN, null).hue)
        assertEquals(360f, appearanceOf(null, null, 360f, null).hue)
    }
}

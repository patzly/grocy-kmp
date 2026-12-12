package com.patrickzedler.grocy.core.design

import androidx.compose.material3.RippleThemeConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.model.AppContrast
import com.patrickzedler.grocy.core.model.AppPaletteStyle
import com.patrickzedler.grocy.core.model.AppearanceSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FocusRingTest {

    private fun contrast(a: Color, b: Color): Float {
        val lighter = max(a.luminance(), b.luminance())
        val darker = min(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun focusIsARingInsteadOfALayer() {
        val focus = FocusRingConfiguration.focus

        assertIs<RippleThemeConfiguration.Focus.InsetRing>(focus)
        assertEquals(2.dp, focus.outerStrokeWidth)
    }

    @Test
    fun ringStandsOutFromItemsAndTheBackgroundInEveryAppearance() {
        for (hue in listOf(0f, 60f, 154f, 220f, 300f)) {
            for (style in AppPaletteStyle.entries) {
                for (contrast in AppContrast.entries) {
                    for (isDark in listOf(false, true)) {
                        val appearance = AppearanceSettings(
                            hue = hue,
                            style = style,
                            contrast = contrast,
                        )
                        val scheme = seededColorScheme(appearance, isDark)

                        // WCAG 2.4.11: 3:1 against what is around the ring, the item's surface
                        // and the surfaceContainer background
                        val case = "hue $hue $style $contrast dark $isDark"
                        assertTrue(contrast(scheme.secondary, scheme.surface) >= 3f, case)
                        assertTrue(
                            contrast(scheme.secondary, scheme.surfaceContainer) >= 3f,
                            case,
                        )
                    }
                }
            }
        }
    }
}

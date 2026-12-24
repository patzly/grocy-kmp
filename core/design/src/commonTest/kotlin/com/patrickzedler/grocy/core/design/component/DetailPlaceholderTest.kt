package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.patrickzedler.grocy.core.design.seededColorScheme
import com.patrickzedler.grocy.core.model.AppContrast
import com.patrickzedler.grocy.core.model.AppPaletteStyle
import com.patrickzedler.grocy.core.model.AppearanceSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

class DetailPlaceholderTest {

    private fun contrast(a: Color, b: Color): Float {
        val lighter = max(a.luminance(), b.luminance())
        val darker = min(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun theIconStandsOutFromItsShapeInEveryAppearance() {
        for (hue in listOf(0f, 60f, 154f, 220f, 300f)) {
            for (style in AppPaletteStyle.entries) {
                for (contrast in AppContrast.entries) {
                    for (isDark in listOf(false, true)) {
                        val scheme = seededColorScheme(
                            AppearanceSettings(hue = hue, style = style, contrast = contrast),
                            isDark,
                        )

                        // WCAG 1.4.11 for the icon, though it only decorates the text below
                        assertTrue(
                            contrast(scheme.onPrimaryContainer, scheme.primaryContainer) >= 3f,
                            "hue $hue $style $contrast dark $isDark",
                        )
                    }
                }
            }
        }
    }
}

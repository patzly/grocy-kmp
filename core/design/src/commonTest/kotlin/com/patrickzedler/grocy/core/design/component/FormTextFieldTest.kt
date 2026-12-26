package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import com.patrickzedler.grocy.core.design.seededColorScheme
import com.patrickzedler.grocy.core.model.AppContrast
import com.patrickzedler.grocy.core.model.AppPaletteStyle
import com.patrickzedler.grocy.core.model.AppearanceSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FormTextFieldTest {

    private fun contrast(a: Color, b: Color): Float {
        val lighter = max(a.luminance(), b.luminance())
        val darker = min(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun theFieldsReadWellInEveryAppearance() {
        for (hue in listOf(0f, 60f, 154f, 220f, 300f)) {
            for (style in AppPaletteStyle.entries) {
                for (contrast in AppContrast.entries) {
                    for (isDark in listOf(false, true)) {
                        val scheme = seededColorScheme(
                            AppearanceSettings(hue = hue, style = style, contrast = contrast),
                            isDark,
                        )
                        val case = "hue $hue $style $contrast dark $isDark"

                        // Filled on a page: text and label on the fill (WCAG 1.4.3), the cursor
                        val fill = scheme.surfaceContainerHighest
                        assertTrue(contrast(scheme.onSurface, fill) >= 4.5f, case)
                        assertTrue(contrast(scheme.onSurfaceVariant, fill) >= 4.5f, case)
                        assertTrue(contrast(scheme.primary, fill) >= 3f, case)
                        // Outlined in a dialog: text, label, the cursor and an error's outline
                        val dialog = scheme.surfaceContainerHigh
                        assertTrue(contrast(scheme.onSurface, dialog) >= 4.5f, case)
                        assertTrue(contrast(scheme.onSurfaceVariant, dialog) >= 4.5f, case)
                        assertTrue(contrast(scheme.primary, dialog) >= 3f, case)
                        assertTrue(contrast(scheme.error, dialog) >= 3f, case)
                        // Unchecked buttons on the page's background in the fields' fill stand
                        // out from it, Material's unchecked surfaceContainer is the background
                        val background = scheme.surfaceContainer
                        assertTrue(contrast(fill, background) > 1f, case)
                    }
                }
            }
        }
    }

    @Test
    fun theArrowKeysStepByOne() {
        assertEquals(1, arrowKeyStep(Key.DirectionUp, hasModifier = false))
        assertEquals(-1, arrowKeyStep(Key.DirectionDown, hasModifier = false))
    }

    @Test
    fun otherKeysAndArrowsWithAModifierStepNothing() {
        assertNull(arrowKeyStep(Key.DirectionLeft, hasModifier = false))
        assertNull(arrowKeyStep(Key.A, hasModifier = false))
        // Shift and an arrow select text
        assertNull(arrowKeyStep(Key.DirectionUp, hasModifier = true))
    }
}

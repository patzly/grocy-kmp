package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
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

class RoundedTextFieldTest {

    private fun contrast(a: Color, b: Color): Float {
        val lighter = max(a.luminance(), b.luminance())
        val darker = min(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun aFieldOnItsOwnIsRoundedAllAround() {
        assertEquals(FieldCorners(12.dp, 12.dp), fieldCorners(FieldPlacement.Single))
    }

    @Test
    fun connectedFieldsAreRoundedLessBetweenThem() {
        val corners = (0 until 3).map { fieldCorners(FieldPlacement(index = it, count = 3)) }

        assertEquals(
            listOf(
                FieldCorners(12.dp, 4.dp),
                FieldCorners(4.dp, 4.dp),
                FieldCorners(4.dp, 12.dp),
            ),
            corners,
        )
    }

    @Test
    fun theReservedLineKeepsMaterialsLeastSpaceBetweenFields() {
        assertEquals(20.dp, RoundedTextFieldDefaults.FieldSpacing)
    }

    @Test
    fun theFocusAndTheErrorStandOutInEveryAppearance() {
        for (hue in listOf(0f, 60f, 154f, 220f, 300f)) {
            for (style in AppPaletteStyle.entries) {
                for (contrast in AppContrast.entries) {
                    for (isDark in listOf(false, true)) {
                        val scheme = seededColorScheme(
                            AppearanceSettings(hue = hue, style = style, contrast = contrast),
                            isDark,
                        )
                        val case = "hue $hue $style $contrast dark $isDark"

                        // WCAG 1.4.11: the focused label and cursor on the field, the error's
                        // label and icons on the error container
                        assertTrue(
                            contrast(scheme.primary, scheme.surfaceContainerHigh) >= 3f,
                            case,
                        )
                        assertTrue(
                            contrast(scheme.onErrorContainer, scheme.errorContainer) >= 3f,
                            case,
                        )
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

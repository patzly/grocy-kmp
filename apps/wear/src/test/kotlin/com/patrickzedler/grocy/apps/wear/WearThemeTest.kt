package com.patrickzedler.grocy.apps.wear

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.Typography
import com.materialkolor.ktx.toHct
import com.patrickzedler.grocy.core.wear.WearPalette
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WearThemeTest {

    @Test
    fun everyStyleUsesTheAppsFont() {
        val family = FontFamily.Cursive

        val typography = Typography().withFontFamily(family)

        val styles = with(typography) {
            listOf(
                displayLarge, displayMedium, displaySmall,
                titleLarge, titleMedium, titleSmall,
                labelLarge, labelMedium, labelSmall,
                bodyLarge, bodyMedium, bodySmall, bodyExtraSmall,
                numeralExtraLarge, numeralLarge, numeralMedium, numeralSmall, numeralExtraSmall,
            )
        }
        assertTrue(styles.all { it.fontFamily == family })
        assertEquals(family, typography.arcLarge.fontFamily)
        assertEquals(family, typography.arcMedium.fontFamily)
        assertEquals(family, typography.arcSmall.fontFamily)
    }

    @Test
    fun theDefaultFontParameterWouldLeaveWearsOwnFont() {
        // Why withFontFamily exists; if this fails, Material's parameter does the job now
        assertTrue(Typography(FontFamily.Cursive).bodyLarge.fontFamily != FontFamily.Cursive)
    }

    @Test
    fun statusColorsAreRedBlueAndYellowLikeThePhones() {
        val colors = wearStatusColors(ColorScheme())

        assertHueNear(RED_HUE, colors.overdue.container)
        assertHueNear(BLUE_HUE, colors.dueToday.container)
        assertHueNear(YELLOW_HUE, colors.dueSoon.container)
    }

    @Test
    fun statusContainersAreDarkWithLightTextOnBlack() {
        val color = statusColorOf(RED_HUE, Color(WearPalette.primary))

        assertEquals(30.0, color.container.toHct().tone, 1.0)
        assertEquals(90.0, color.content.toHct().tone, 1.0)
        assertEquals(80.0, color.color.toHct().tone, 1.0)
    }

    // Harmonizing turns a hue at most 15 degrees towards primary
    private fun assertHueNear(hue: Double, color: Color) {
        val difference = abs(color.toHct().hue - hue).let { min(it, 360 - it) }
        assertTrue(difference <= 15.5, "hue ${color.toHct().hue} is not near $hue")
    }

    @Test
    fun theStylesKeepTheirSizes() {
        val typography = Typography()

        assertEquals(
            typography.titleMedium.fontSize,
            typography.withFontFamily(FontFamily.Cursive).titleMedium.fontSize,
        )
    }
}

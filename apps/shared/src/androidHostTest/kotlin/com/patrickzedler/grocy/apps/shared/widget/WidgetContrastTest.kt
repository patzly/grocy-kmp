package com.patrickzedler.grocy.apps.shared.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.patrickzedler.grocy.core.design.colorRoleSpecOf
import com.patrickzedler.grocy.core.design.seededColorScheme
import com.patrickzedler.grocy.core.model.AppContrast
import com.patrickzedler.grocy.core.model.AppPaletteStyle
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.calendar.CalendarEventKind
import com.patrickzedler.grocy.core.model.server.UserSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

class WidgetContrastTest {

    private val appearances = listOf(0f, 60f, 154f, 220f, 300f).flatMap { hue ->
        AppPaletteStyle.entries.flatMap { style ->
            AppContrast.entries.map { contrast ->
                AppearanceSettings(hue = hue, style = style, contrast = contrast)
            }
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val lighter = max(a.luminance(), b.luminance()) + 0.05
        val darker = min(a.luminance(), b.luminance()) + 0.05
        return lighter / darker
    }

    private fun assertReadable(text: Color, background: Color, what: String) {
        val ratio = contrast(text, background)
        assertTrue(ratio >= TEXT_CONTRAST, "$what has a contrast of $ratio")
    }

    @Test
    fun everyTextColorMeetsTheContrastOfItsBackground() {
        appearances.forEach { appearance ->
            listOf(false, true).forEach { isDark ->
                val scheme = seededColorScheme(appearance, isDark)
                val background = widgetBackgroundOf(scheme, isDark)
                val name = "$appearance dark=$isDark"

                assertReadable(scheme.onSurface, background, "Text of $name")
                assertReadable(scheme.onSurfaceVariant, background, "Secondary text of $name")
                assertReadable(scheme.error, background, "Overdue text of $name")
                assertReadable(scheme.onSecondaryContainer, scheme.secondaryContainer, "Tile $name")
                assertReadable(scheme.onPrimary, scheme.primary, "Today of $name")
            }
        }
    }

    @Test
    fun everyEventIsReadableInItsColor() {
        appearances.forEach { appearance ->
            listOf(false, true).forEach { isDark ->
                val scheme = seededColorScheme(appearance, isDark)
                val spec = colorRoleSpecOf(appearance, isDark)
                val colors = CalendarEventKind.entries.map { it.color.valueOf(UserSettings()) } +
                    listOf("", "#zzz", "#ffff00", "#000000")
                colors.forEach { hex ->
                    val event = eventColorOf(hex, scheme, spec)

                    assertReadable(event.content, event.container, "$hex of $appearance $isDark")
                }
            }
        }
    }
}

private const val TEXT_CONTRAST = 4.5

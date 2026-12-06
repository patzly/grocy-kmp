package com.patrickzedler.grocy.apps.wear

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CheckboxButtonDefaults
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SplitCheckboxButtonColors
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.harmonize
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct
import com.materialkolor.palettes.TonalPalette
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.google_sans_flex_medium
import com.patrickzedler.grocy.core.resources.google_sans_flex_regular
import com.patrickzedler.grocy.core.wear.WearPalette
import org.jetbrains.compose.resources.Font

/**
 * Material 3 for the watch: the colors of the watch face where the system offers them (Wear OS
 * 5.1 and newer, if the user did not turn them off), otherwise the app's green, always in the
 * phone app's Google Sans Flex.
 */
@Composable
internal fun GrocyWearTheme(content: @Composable () -> Unit) {
    val googleSansFlex = FontFamily(
        Font(Res.font.google_sans_flex_regular, FontWeight.Normal),
        Font(Res.font.google_sans_flex_medium, FontWeight.Medium),
    )
    val colorScheme = dynamicColorScheme(LocalContext.current) ?: GrocyColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = remember(googleSansFlex) { Typography().withFontFamily(googleSansFlex) },
    ) {
        CompositionLocalProvider(
            LocalWearStatusColors provides remember(colorScheme) { wearStatusColors(colorScheme) },
            content = content,
        )
    }
}

/** A container and what is drawn on it, and [color] for text in this status on a surface. */
@Immutable
internal data class StatusColor(val container: Color, val content: Color, val color: Color)

/**
 * Grocy's highlighted rows on the watch like on the phone, always together with a text: overdue
 * and expired red, due today blue, due soon yellow.
 */
@Immutable
internal data class WearStatusColors(
    val overdue: StatusColor,
    val dueToday: StatusColor,
    val dueSoon: StatusColor,
)

/** The status colors of [scheme], turned towards its primary color like the phone's. */
internal fun wearStatusColors(scheme: ColorScheme) = WearStatusColors(
    overdue = statusColorOf(RED_HUE, scheme.primary),
    dueToday = statusColorOf(BLUE_HUE, scheme.primary),
    dueSoon = statusColorOf(YELLOW_HUE, scheme.primary),
)

/**
 * The status color of [hue] (HCT) as the phone's dark theme makes it (`statusColorOf` of
 * `core:design`, which the watch does not depend on for one function): harmonized with
 * [primary] and as colorful as it, in the tones of Material's dark primary roles.
 */
internal fun statusColorOf(hue: Double, primary: Color): StatusColor {
    val harmonized = Hct.from(hue, HARMONIZE_CHROMA, SOURCE_TONE).toColor().harmonize(primary)
    val palette = TonalPalette.fromHueAndChroma(harmonized.toHct().hue, primary.toHct().chroma)
    fun tone(tone: Int) = Color(palette.tone(tone))
    return StatusColor(container = tone(30), content = tone(90), color = tone(80))
}

// The phone's hues (core:design): CAM16's unique hues, neither of their neighbours
internal const val RED_HUE = 20.14
internal const val YELLOW_HUE = 90.0
internal const val BLUE_HUE = 237.53

// Colorful enough that harmonizing finds the hue at every tone, like the phone's
private const val HARMONIZE_CHROMA = 48.0
private const val SOURCE_TONE = 50.0

internal val LocalWearStatusColors = staticCompositionLocalOf { wearStatusColors(ColorScheme()) }

/** A button in this status's colors, its texts and icon too. */
@Composable
internal fun StatusColor.buttonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = container,
    contentColor = content,
    secondaryContentColor = content,
    iconColor = content,
)

/** An unchecked split checkbox in this status's colors, its split part a shade apart. */
@Composable
internal fun StatusColor.splitCheckboxColors(): SplitCheckboxButtonColors =
    CheckboxButtonDefaults.splitCheckboxButtonColors(
        uncheckedContainerColor = container,
        uncheckedContentColor = content,
        uncheckedSecondaryContentColor = content,
        uncheckedSplitContainerColor = content.copy(alpha = SPLIT_ALPHA).compositeOver(container),
        uncheckedBoxColor = content,
    )

private const val SPLIT_ALPHA = 0.12f

/**
 * Every style in [fontFamily]. Material's `Typography(fontFamily)` is not enough: it only fills
 * styles without a font, and those of Wear OS all name the system's Roboto Flex.
 */
internal fun Typography.withFontFamily(fontFamily: FontFamily): Typography {
    fun TextStyle.inFamily() = copy(fontFamily = fontFamily)
    fun CurvedTextStyle.inFamily() = copy(fontFamily = fontFamily)

    return Typography(
        arcLarge = arcLarge.inFamily(),
        arcMedium = arcMedium.inFamily(),
        arcSmall = arcSmall.inFamily(),
        displayLarge = displayLarge.inFamily(),
        displayMedium = displayMedium.inFamily(),
        displaySmall = displaySmall.inFamily(),
        titleLarge = titleLarge.inFamily(),
        titleMedium = titleMedium.inFamily(),
        titleSmall = titleSmall.inFamily(),
        labelLarge = labelLarge.inFamily(),
        labelMedium = labelMedium.inFamily(),
        labelSmall = labelSmall.inFamily(),
        bodyLarge = bodyLarge.inFamily(),
        bodyMedium = bodyMedium.inFamily(),
        bodySmall = bodySmall.inFamily(),
        bodyExtraSmall = bodyExtraSmall.inFamily(),
        numeralExtraLarge = numeralExtraLarge.inFamily(),
        numeralLarge = numeralLarge.inFamily(),
        numeralMedium = numeralMedium.inFamily(),
        numeralSmall = numeralSmall.inFamily(),
        numeralExtraSmall = numeralExtraSmall.inFamily(),
    )
}

internal val GrocyColorScheme = ColorScheme(
    primary = Color(WearPalette.primary),
    primaryDim = Color(WearPalette.primaryDim),
    primaryContainer = Color(WearPalette.primaryContainer),
    onPrimary = Color(WearPalette.onPrimary),
    onPrimaryContainer = Color(WearPalette.onPrimaryContainer),
    secondary = Color(WearPalette.secondary),
    secondaryDim = Color(WearPalette.secondaryDim),
    secondaryContainer = Color(WearPalette.secondaryContainer),
    onSecondary = Color(WearPalette.onSecondary),
    onSecondaryContainer = Color(WearPalette.onSecondaryContainer),
    tertiary = Color(WearPalette.tertiary),
    tertiaryDim = Color(WearPalette.tertiaryDim),
    tertiaryContainer = Color(WearPalette.tertiaryContainer),
    onTertiary = Color(WearPalette.onTertiary),
    onTertiaryContainer = Color(WearPalette.onTertiaryContainer),
    surfaceContainerLow = Color(WearPalette.surfaceContainerLow),
    surfaceContainer = Color(WearPalette.surfaceContainer),
    surfaceContainerHigh = Color(WearPalette.surfaceContainerHigh),
    onSurface = Color(WearPalette.onSurface),
    onSurfaceVariant = Color(WearPalette.onSurfaceVariant),
    outline = Color(WearPalette.outline),
    outlineVariant = Color(WearPalette.outlineVariant),
    background = Color(WearPalette.background),
    onBackground = Color(WearPalette.onBackground),
    error = Color(WearPalette.error),
    errorDim = Color(WearPalette.errorDim),
    errorContainer = Color(WearPalette.errorContainer),
    onError = Color(WearPalette.onError),
    onErrorContainer = Color(WearPalette.onErrorContainer),
)

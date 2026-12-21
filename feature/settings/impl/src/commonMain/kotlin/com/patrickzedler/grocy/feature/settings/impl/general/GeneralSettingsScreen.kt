package com.patrickzedler.grocy.feature.settings.impl.general

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ConnectedButtonGroup
import com.patrickzedler.grocy.core.design.component.HueSlider
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.SegmentedTexts
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.design.dynamicColorFollowsSystemContrast
import com.patrickzedler.grocy.core.design.isDynamicColorAvailable
import com.patrickzedler.grocy.core.model.AppColor
import com.patrickzedler.grocy.core.model.AppContrast
import com.patrickzedler.grocy.core.model.AppDateFormat
import com.patrickzedler.grocy.core.model.AppPaletteStyle
import com.patrickzedler.grocy.core.model.AppTheme
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.resolveAppLanguage
import com.patrickzedler.grocy.core.model.text.formatDate
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.behavior_date_order_automatic
import com.patrickzedler.grocy.core.resources.ic_rounded_barcode_scanner
import com.patrickzedler.grocy.core.resources.ic_rounded_contrast
import com.patrickzedler.grocy.core.resources.ic_rounded_dashboard_customize
import com.patrickzedler.grocy.core.resources.ic_rounded_height
import com.patrickzedler.grocy.core.resources.ic_rounded_language
import com.patrickzedler.grocy.core.resources.ic_rounded_palette
import com.patrickzedler.grocy.core.resources.settings_contrast
import com.patrickzedler.grocy.core.resources.settings_contrast_description
import com.patrickzedler.grocy.core.resources.settings_contrast_dynamic
import com.patrickzedler.grocy.core.resources.settings_contrast_dynamic_unsupported
import com.patrickzedler.grocy.core.resources.settings_contrast_high
import com.patrickzedler.grocy.core.resources.settings_contrast_medium
import com.patrickzedler.grocy.core.resources.settings_contrast_standard
import com.patrickzedler.grocy.core.resources.settings_date_format
import com.patrickzedler.grocy.core.resources.settings_general
import com.patrickzedler.grocy.core.resources.settings_language
import com.patrickzedler.grocy.core.resources.settings_language_system
import com.patrickzedler.grocy.core.resources.settings_server_demo_keep
import com.patrickzedler.grocy.core.resources.settings_server_demo_switch
import com.patrickzedler.grocy.core.resources.settings_server_demo_switch_failed
import com.patrickzedler.grocy.core.resources.settings_server_demo_switch_message
import com.patrickzedler.grocy.core.resources.settings_server_demo_switch_title
import com.patrickzedler.grocy.core.resources.settings_style_monochrome
import com.patrickzedler.grocy.core.resources.settings_style_neutral
import com.patrickzedler.grocy.core.resources.settings_style_rainbow
import com.patrickzedler.grocy.core.resources.settings_style_tonal_spot
import com.patrickzedler.grocy.core.resources.settings_style_vibrant
import com.patrickzedler.grocy.core.resources.settings_tall_dialogs
import com.patrickzedler.grocy.core.resources.settings_tall_dialogs_description
import com.patrickzedler.grocy.core.resources.settings_theme
import com.patrickzedler.grocy.core.resources.settings_theme_auto
import com.patrickzedler.grocy.core.resources.settings_theme_dark
import com.patrickzedler.grocy.core.resources.settings_theme_description
import com.patrickzedler.grocy.core.resources.settings_theme_dynamic
import com.patrickzedler.grocy.core.resources.settings_theme_hue
import com.patrickzedler.grocy.core.resources.settings_theme_light
import com.patrickzedler.grocy.core.resources.settings_theme_static
import com.patrickzedler.grocy.core.resources.start_layout
import com.patrickzedler.grocy.core.resources.start_layout_description
import com.patrickzedler.grocy.core.resources.start_scan_button
import com.patrickzedler.grocy.core.resources.start_scan_button_description
import com.patrickzedler.grocy.feature.settings.impl.QuestionDialog
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun GeneralSettingsScreen(
    viewModel: GeneralSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showStartLayoutDialog by rememberSaveable { mutableStateOf(false) }
    val startLayout by viewModel.startLayout.collectAsStateWithLifecycle()
    val behavior by viewModel.behavior.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    if (showLanguageDialog) {
        LanguageDialog(
            selectedLanguage = language,
            onLanguageSelected = viewModel::selectLanguage,
            onDismissRequest = { showLanguageDialog = false },
        )
    }

    if (showStartLayoutDialog) {
        startLayout?.let { layout ->
            StartLayoutDialog(
                layout = layout,
                sections = viewModel.arrangeableSections(),
                onSave = { edited ->
                    showStartLayoutDialog = false
                    viewModel.saveStartLayout(edited)
                },
                onDismissRequest = { showStartLayoutDialog = false },
            )
        }
    }

    viewModel.demoServerOffer?.let { offer ->
        QuestionDialog(
            title = stringResource(Res.string.settings_server_demo_switch_title),
            message = stringResource(
                Res.string.settings_server_demo_switch_message,
                languageName(offer.server.languageTag),
            ),
            confirmText = stringResource(Res.string.settings_server_demo_switch),
            dismissText = stringResource(Res.string.settings_server_demo_keep),
            onConfirm = { viewModel.answerDemoServerOffer(switch = true) },
            onDismiss = { viewModel.answerDemoServerOffer(switch = false) },
            isConfirming = viewModel.isSwitchingDemoServer,
        )
    }

    LaunchedEffect(viewModel.demoServerSwitchFailed) {
        if (viewModel.demoServerSwitchFailed) {
            // Cleared afterwards, a new key would cancel the snackbar while it shows
            snackbarHostState.showNewestSnackbar(
                getString(Res.string.settings_server_demo_switch_failed),
            )
            viewModel.onDemoServerSwitchFailureShown()
        }
    }

    SettingsScaffold(
        title = stringResource(Res.string.settings_general),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
        snackbarHostState = snackbarHostState,
    ) {
        // Empty for the moment until the stored settings are read
        appearance?.let {
            generalSettings(
                appearance = it,
                language = language,
                onLanguageClick = { showLanguageDialog = true },
                onAppearanceChange = viewModel::updateAppearance,
                onStartLayoutClick = { showStartLayoutDialog = true },
                startScanButton = behavior?.startScanButton
                    .takeIf { viewModel.offersStartScanButton() },
                onStartScanButtonChange = viewModel::setStartScanButton,
            )
        }
    }
}

/** [startScanButton] is null where the server has no stock to consume from. */
private fun LazyListScope.generalSettings(
    appearance: AppearanceSettings,
    language: String?,
    onLanguageClick: () -> Unit,
    onAppearanceChange: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    onStartLayoutClick: () -> Unit,
    startScanButton: Boolean?,
    onStartScanButtonChange: (Boolean) -> Unit,
) {
    segmentedGroup(key = "language") {
        LanguageItem(language = language, onClick = onLanguageClick)
    }
    segmentedGroup(key = "appearance") {
        ThemeItem(
            appearance = appearance,
            onAppearanceChange = onAppearanceChange,
            index = 0,
            count = 3,
        )
        ContrastItem(
            appearance = appearance,
            onContrastChange = { contrast -> onAppearanceChange { it.copy(contrast = contrast) } },
            index = 1,
            count = 3,
        )
        SegmentedSwitchItem(
            headline = stringResource(Res.string.settings_tall_dialogs),
            supporting = stringResource(Res.string.settings_tall_dialogs_description),
            checked = appearance.tallDialogs,
            onCheckedChange = { tall -> onAppearanceChange { it.copy(tallDialogs = tall) } },
            index = 2,
            count = 3,
            leadingContent = { SettingIcon(Res.drawable.ic_rounded_height) },
        )
    }
    segmentedGroup(key = "date_format", title = Res.string.settings_date_format) {
        DateFormatChoices(
            selected = appearance.dateFormat,
            onSelect = { format -> onAppearanceChange { it.copy(dateFormat = format) } },
        )
    }
    segmentedGroup(key = "start_layout") {
        val count = if (startScanButton == null) 1 else 2
        StartLayoutItem(onClick = onStartLayoutClick, count = count)
        if (startScanButton != null) {
            SegmentedSwitchItem(
                headline = stringResource(Res.string.start_scan_button),
                supporting = stringResource(Res.string.start_scan_button_description),
                checked = startScanButton,
                onCheckedChange = onStartScanButtonChange,
                index = 1,
                count = count,
                leadingContent = { SettingIcon(Res.drawable.ic_rounded_barcode_scanner) },
            )
        }
    }
}

/** The date formats, each shown with today's date, the system one as the language writes it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DateFormatChoices(
    selected: AppDateFormat,
    onSelect: (AppDateFormat) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val today = remember { todayEpochDay() }
    val formats = AppDateFormat.entries
    // Announced together as one choice
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        formats.forEachIndexed { index, format ->
            SegmentedListItem(
                selected = format == selected,
                onClick = {
                    haptic.confirm()
                    onSelect(format)
                },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = formats.size),
                colors = SegmentedListDefaults.colors(),
                modifier = Modifier.fillMaxWidth().clickCursor(),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = {
                    LeadingTrailingContentWrapper {
                        // The item handles the click, the radio button only shows the choice
                        RadioButton(selected = format == selected, onClick = null)
                    }
                },
                content = {
                    val example = formatDate(today, format)
                    Text(
                        if (format == AppDateFormat.SYSTEM) {
                            stringResource(Res.string.behavior_date_order_automatic, example)
                        } else {
                            example
                        },
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StartLayoutItem(onClick: () -> Unit, count: Int) {
    val haptic = LocalHapticFeedback.current

    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { SettingIcon(Res.drawable.ic_rounded_dashboard_customize) },
        supportingContent = { Text(stringResource(Res.string.start_layout_description)) },
        content = { Text(stringResource(Res.string.start_layout)) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LanguageItem(
    language: String?,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    // A regional system language shows the translation the app uses for it
    val languageName = if (language == null) {
        stringResource(Res.string.settings_language_system)
    } else {
        languageName(resolveAppLanguage(language) ?: language)
    }

    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { SettingIcon(Res.drawable.ic_rounded_language) },
        supportingContent = { Text(languageName) },
        content = { Text(stringResource(Res.string.settings_language)) },
    )
}

@Composable
private fun ThemeItem(
    appearance: AppearanceSettings,
    onAppearanceChange: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    index: Int,
    count: Int,
) {
    val usesDynamicColor = isDynamicColorAvailable && appearance.color == AppColor.DYNAMIC

    ControlItem(icon = Res.drawable.ic_rounded_palette, index = index, count = count) {
        SegmentedTexts(
            headline = stringResource(Res.string.settings_theme),
            supporting = stringResource(Res.string.settings_theme_description),
        )
        // Wallpaper colors exist from Android 12 on
        if (isDynamicColorAvailable) {
            ConnectedButtonGroup(
                options = AppColor.entries,
                checked = appearance.color,
                onCheckedChange = { color -> onAppearanceChange { it.copy(color = color) } },
                label = {
                    stringResource(
                        when (it) {
                            AppColor.DYNAMIC -> Res.string.settings_theme_dynamic
                            AppColor.STATIC -> Res.string.settings_theme_static
                        },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        HueSlider(
            hue = appearance.hue,
            onHueChange = { hue -> onAppearanceChange { it.copy(hue = hue) } },
            contentDescription = stringResource(Res.string.settings_theme_hue),
            enabled = !usesDynamicColor,
            modifier = Modifier.fillMaxWidth(),
        )
        // How the scheme grows from the hue; the overflow menu holds the variants that do not fit
        ConnectedButtonGroup(
            options = AppPaletteStyle.entries,
            checked = appearance.style,
            onCheckedChange = { style -> onAppearanceChange { it.copy(style = style) } },
            enabled = !usesDynamicColor,
            label = { stringResource(it.label) },
            modifier = Modifier.fillMaxWidth(),
        )
        ConnectedButtonGroup(
            options = AppTheme.entries,
            checked = appearance.theme,
            onCheckedChange = { theme -> onAppearanceChange { it.copy(theme = theme) } },
            label = {
                stringResource(
                    when (it) {
                        AppTheme.SYSTEM -> Res.string.settings_theme_auto
                        AppTheme.LIGHT -> Res.string.settings_theme_light
                        AppTheme.DARK -> Res.string.settings_theme_dark
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ContrastItem(
    appearance: AppearanceSettings,
    onContrastChange: (AppContrast) -> Unit,
    index: Int,
    count: Int,
) {
    val usesDynamicColor = isDynamicColorAvailable && appearance.color == AppColor.DYNAMIC

    ControlItem(icon = Res.drawable.ic_rounded_contrast, index = index, count = count) {
        SegmentedTexts(
            headline = stringResource(Res.string.settings_contrast),
            supporting = stringResource(Res.string.settings_contrast_description),
        )
        if (usesDynamicColor) {
            Text(
                text = stringResource(
                    if (dynamicColorFollowsSystemContrast) {
                        Res.string.settings_contrast_dynamic
                    } else {
                        Res.string.settings_contrast_dynamic_unsupported
                    },
                ),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.error,
            )
        }
        ConnectedButtonGroup(
            options = AppContrast.entries,
            checked = appearance.contrast,
            onCheckedChange = onContrastChange,
            // The system decides the contrast of dynamic colors
            enabled = !usesDynamicColor,
            label = {
                stringResource(
                    when (it) {
                        AppContrast.STANDARD -> Res.string.settings_contrast_standard
                        AppContrast.MEDIUM -> Res.string.settings_contrast_medium
                        AppContrast.HIGH -> Res.string.settings_contrast_high
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A non-clickable item with an icon and controls below its texts. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ControlItem(
    icon: DrawableResource,
    index: Int,
    count: Int,
    content: @Composable () -> Unit,
) {
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        leadingContent = { SettingIcon(icon) },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
            }
        },
    )
}

@Composable
private fun SettingIcon(icon: DrawableResource) {
    LeadingTrailingContentWrapper {
        Icon(painter = painterResource(icon), contentDescription = null)
    }
}

@Preview
@Composable
private fun GeneralSettingsPreview() {
    GrocyTheme {
        SettingsScaffoldContent(
            title = stringResource(Res.string.settings_general),
            menuActions = SettingsMenuActions(
                onLogClick = {},
                logSource = LogSource.LOGCAT,
            ),
            onBackClick = {},
            onHelpClick = {},
            onFeedbackClick = {},
        ) {
            generalSettings(
                appearance = AppearanceSettings(),
                language = null,
                onLanguageClick = {},
                onAppearanceChange = {},
                onStartLayoutClick = {},
                startScanButton = true,
                onStartScanButtonChange = {},
            )
        }
    }
}

private val AppPaletteStyle.label: StringResource
    get() = when (this) {
        AppPaletteStyle.TONAL_SPOT -> Res.string.settings_style_tonal_spot
        AppPaletteStyle.NEUTRAL -> Res.string.settings_style_neutral
        AppPaletteStyle.VIBRANT -> Res.string.settings_style_vibrant
        AppPaletteStyle.RAINBOW -> Res.string.settings_style_rainbow
        AppPaletteStyle.MONOCHROME -> Res.string.settings_style_monochrome
    }

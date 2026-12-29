package com.patrickzedler.grocy.feature.settings.impl.behavior

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.model.BehaviorSettings
import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.ProductFactsSource
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.behavior_barcode_amount
import com.patrickzedler.grocy.core.resources.behavior_barcode_amount_hint
import com.patrickzedler.grocy.core.resources.behavior_cents_prices
import com.patrickzedler.grocy.core.resources.behavior_cents_prices_hint
import com.patrickzedler.grocy.core.resources.behavior_date_keyboard
import com.patrickzedler.grocy.core.resources.behavior_date_keyboard_hint
import com.patrickzedler.grocy.core.resources.behavior_date_order
import com.patrickzedler.grocy.core.resources.behavior_input
import com.patrickzedler.grocy.core.resources.behavior_product_databases
import com.patrickzedler.grocy.core.resources.behavior_shortcuts
import com.patrickzedler.grocy.core.resources.settings_behavior
import com.patrickzedler.grocy.feature.settings.impl.SettingDialogItem
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import org.jetbrains.compose.resources.stringResource

/**
 * The open product databases first, off until the user turns them on because barcodes then leave
 * the device, chosen in their dialog; below them how dates, barcodes and prices are entered and
 * what the app icon offers.
 */
@Composable
internal fun BehaviorSettingsScreen(
    viewModel: BehaviorSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    var showsShortcuts by rememberSaveable { mutableStateOf(false) }
    var showsDatabases by rememberSaveable { mutableStateOf(false) }
    var showsDateOrder by rememberSaveable { mutableStateOf(false) }

    val shownSettings = settings
    if (showsDatabases && shownSettings != null) {
        ProductDatabasesDialog(
            sources = shownSettings.productFactsSources,
            brandInProductName = shownSettings.brandInProductName,
            onSourceChange = viewModel::setSource,
            onBrandInNameChange = viewModel::setBrandInProductName,
            onDismissRequest = { showsDatabases = false },
        )
    }
    if (showsDateOrder && shownSettings != null) {
        DateOrderDialog(
            selected = shownSettings.dateInputOrder,
            onSelect = viewModel::setDateInputOrder,
            onDismissRequest = { showsDateOrder = false },
        )
    }

    val shownShortcuts = shortcuts
    if (showsShortcuts && shownShortcuts != null) {
        ShortcutsDialog(
            selection = shownShortcuts,
            onChange = viewModel::setShortcut,
            onDismissRequest = { showsShortcuts = false },
        )
    }

    SettingsScaffold(
        title = stringResource(Res.string.settings_behavior),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
    ) {
        // Empty for the moment until the stored settings are read
        settings?.let { current ->
            behaviorSettings(
                settings = current,
                onDatabasesClick = { showsDatabases = true },
                onDateKeyboardChange = viewModel::setDateKeyboard,
                onDateOrderClick = { showsDateOrder = true },
                onBarcodeUsesAmountChange = viewModel::setBarcodeUsesAmount,
                onCentsPricesChange = viewModel::setCentsPrices,
            )
            shortcuts?.let { shortcutSettings(it, onClick = { showsShortcuts = true }) }
        }
    }
}

private fun LazyListScope.behaviorSettings(
    settings: BehaviorSettings,
    onDatabasesClick: () -> Unit,
    onDateKeyboardChange: (Boolean) -> Unit,
    onDateOrderClick: () -> Unit,
    onBarcodeUsesAmountChange: (Boolean) -> Unit,
    onCentsPricesChange: (Boolean) -> Unit,
) {
    segmentedGroup(key = "databases") {
        SettingDialogItem(
            headline = stringResource(Res.string.behavior_product_databases),
            supporting = productDatabasesText(settings.productFactsSources),
            onClick = onDatabasesClick,
        )
    }
    segmentedGroup(key = "input", title = Res.string.behavior_input) {
        SegmentedSwitchItem(
            headline = stringResource(Res.string.behavior_date_keyboard),
            supporting = stringResource(Res.string.behavior_date_keyboard_hint),
            checked = settings.dateKeyboard,
            onCheckedChange = onDateKeyboardChange,
            index = 0,
            count = 4,
        )
        // Stays in its place, typed dates only follow it while the keyboard is on
        SettingDialogItem(
            headline = stringResource(Res.string.behavior_date_order),
            supporting = dateOrderText(settings.dateInputOrder),
            onClick = onDateOrderClick,
            index = 1,
            count = 4,
            enabled = settings.dateKeyboard,
        )
        SegmentedSwitchItem(
            headline = stringResource(Res.string.behavior_barcode_amount),
            supporting = stringResource(Res.string.behavior_barcode_amount_hint),
            checked = settings.barcodeUsesAmount,
            onCheckedChange = onBarcodeUsesAmountChange,
            index = 2,
            count = 4,
        )
        SegmentedSwitchItem(
            headline = stringResource(Res.string.behavior_cents_prices),
            supporting = stringResource(Res.string.behavior_cents_prices_hint),
            checked = settings.centsPrices,
            onCheckedChange = onCentsPricesChange,
            index = 3,
            count = 4,
        )
    }
}

/** One item for the app icon's shortcuts, they choose in their dialog. */
private fun LazyListScope.shortcutSettings(selection: ShortcutSelection, onClick: () -> Unit) {
    segmentedGroup(key = "shortcuts") {
        SettingDialogItem(
            headline = stringResource(Res.string.behavior_shortcuts),
            supporting = shortcutCountText(selection),
            onClick = onClick,
        )
    }
}

@Preview
@Composable
private fun BehaviorSettingsPreview() {
    GrocyTheme {
        SettingsScaffoldContent(
            title = stringResource(Res.string.settings_behavior),
            menuActions = SettingsMenuActions(
                onLogClick = {},
                logSource = LogSource.LOGCAT,
            ),
            onBackClick = {},
            onHelpClick = {},
            onFeedbackClick = {},
        ) {
            behaviorSettings(
                settings = BehaviorSettings(
                    productFactsSources = setOf(ProductFactsSource.FOOD),
                    dateKeyboard = true,
                ),
                onDatabasesClick = {},
                onDateKeyboardChange = {},
                onDateOrderClick = {},
                onBarcodeUsesAmountChange = {},
                onCentsPricesChange = {},
            )
            shortcutSettings(
                selection = ShortcutSelection.of(
                    config = ServerConfig(),
                    chosen = LauncherShortcut.DEFAULT,
                    max = 15,
                ),
                onClick = {},
            )
        }
    }
}

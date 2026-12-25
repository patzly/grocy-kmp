package com.patrickzedler.grocy.feature.settings.impl.behavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.withTabularNumbers
import com.patrickzedler.grocy.core.model.BehaviorSettings
import com.patrickzedler.grocy.core.model.DateInputOrder
import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.ProductFactsSource
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.text.languageDateOrder
import com.patrickzedler.grocy.core.model.text.typedDatePattern
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.behavior_barcode_amount
import com.patrickzedler.grocy.core.resources.behavior_barcode_amount_hint
import com.patrickzedler.grocy.core.resources.behavior_date_keyboard
import com.patrickzedler.grocy.core.resources.behavior_date_keyboard_hint
import com.patrickzedler.grocy.core.resources.behavior_date_order
import com.patrickzedler.grocy.core.resources.behavior_date_order_automatic
import com.patrickzedler.grocy.core.resources.behavior_input
import com.patrickzedler.grocy.core.resources.behavior_product_databases
import com.patrickzedler.grocy.core.resources.behavior_shortcuts
import com.patrickzedler.grocy.core.resources.settings_behavior
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import org.jetbrains.compose.resources.stringResource

/**
 * The open product databases first, off until the user turns them on because barcodes then leave
 * the device, chosen in their dialog; below them how dates and barcodes are entered and what the
 * app icon offers.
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
                onDateOrderChange = viewModel::setDateInputOrder,
                onBarcodeUsesAmountChange = viewModel::setBarcodeUsesAmount,
            )
            shortcuts?.let { shortcutSettings(it, onClick = { showsShortcuts = true }) }
        }
    }
}

private fun LazyListScope.behaviorSettings(
    settings: BehaviorSettings,
    onDatabasesClick: () -> Unit,
    onDateKeyboardChange: (Boolean) -> Unit,
    onDateOrderChange: (DateInputOrder) -> Unit,
    onBarcodeUsesAmountChange: (Boolean) -> Unit,
) {
    segmentedGroup(key = "databases") {
        DialogItem(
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
            count = 2,
        )
        SegmentedSwitchItem(
            headline = stringResource(Res.string.behavior_barcode_amount),
            supporting = stringResource(Res.string.behavior_barcode_amount_hint),
            checked = settings.barcodeUsesAmount,
            onCheckedChange = onBarcodeUsesAmountChange,
            index = 1,
            count = 2,
        )
    }
    if (settings.dateKeyboard) {
        segmentedGroup(key = "dateOrder", title = Res.string.behavior_date_order) {
            DateOrderChoices(settings.dateInputOrder, onDateOrderChange)
        }
    }
}

/** One item for the app icon's shortcuts, they choose in their dialog. */
private fun LazyListScope.shortcutSettings(selection: ShortcutSelection, onClick: () -> Unit) {
    segmentedGroup(key = "shortcuts") {
        DialogItem(
            headline = stringResource(Res.string.behavior_shortcuts),
            supporting = shortcutCountText(selection),
            onClick = onClick,
        )
    }
}

/** An item on its own that opens a dialog of switches, [supporting] telling which are on. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DialogItem(headline: String, supporting: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        supportingContent = {
            Text(text = supporting, style = LocalTextStyle.current.withTabularNumbers())
        },
        content = { Text(headline) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DateOrderChoices(
    selected: DateInputOrder,
    onSelect: (DateInputOrder) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val languagePattern = remember { typedDatePattern(languageDateOrder(), withTime = false) }
    val orders = DateInputOrder.entries
    // Announced together as one choice
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        orders.forEachIndexed { index, order ->
            SegmentedListItem(
                selected = order == selected,
                onClick = {
                    haptic.confirm()
                    onSelect(order)
                },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = orders.size),
                colors = SegmentedListDefaults.colors(),
                modifier = Modifier.fillMaxWidth().clickCursor(),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = {
                    LeadingTrailingContentWrapper {
                        // The item handles the click, the radio button only shows the choice
                        RadioButton(selected = order == selected, onClick = null)
                    }
                },
                content = {
                    Text(
                        order.fixed?.let { typedDatePattern(it, withTime = false) }
                            ?: stringResource(
                                Res.string.behavior_date_order_automatic,
                                languagePattern,
                            ),
                    )
                },
            )
        }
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
                onDateOrderChange = {},
                onBarcodeUsesAmountChange = {},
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

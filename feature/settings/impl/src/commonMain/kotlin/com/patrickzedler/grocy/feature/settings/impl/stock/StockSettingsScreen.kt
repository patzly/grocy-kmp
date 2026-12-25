package com.patrickzedler.grocy.feature.settings.impl.stock

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.design.component.ConnectedButtonGroup
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SearchableDropdownField
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.SegmentedTexts
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.connectedFields
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.model.masterdata.DueType
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.data_location
import com.patrickzedler.grocy.core.resources.data_none
import com.patrickzedler.grocy.core.resources.data_product_group
import com.patrickzedler.grocy.core.resources.data_quantity_unit
import com.patrickzedler.grocy.core.resources.product_due_type
import com.patrickzedler.grocy.core.resources.product_due_type_best_before
import com.patrickzedler.grocy.core.resources.product_due_type_expiration
import com.patrickzedler.grocy.core.resources.product_stock_label
import com.patrickzedler.grocy.core.resources.product_stock_label_none
import com.patrickzedler.grocy.core.resources.product_stock_label_per_unit
import com.patrickzedler.grocy.core.resources.product_stock_label_single
import com.patrickzedler.grocy.core.resources.product_treat_opened_as_out_of_stock
import com.patrickzedler.grocy.core.resources.products_presets
import com.patrickzedler.grocy.core.resources.settings_stock
import com.patrickzedler.grocy.core.resources.stock_settings_auto_decimal_separator
import com.patrickzedler.grocy.core.resources.stock_settings_auto_decimal_separator_hint
import com.patrickzedler.grocy.core.resources.stock_settings_common
import com.patrickzedler.grocy.core.resources.stock_settings_consume
import com.patrickzedler.grocy.core.resources.stock_settings_consume_amount
import com.patrickzedler.grocy.core.resources.stock_settings_decimals_amounts
import com.patrickzedler.grocy.core.resources.stock_settings_decimals_prices_display
import com.patrickzedler.grocy.core.resources.stock_settings_decimals_prices_input
import com.patrickzedler.grocy.core.resources.stock_settings_default_due_days
import com.patrickzedler.grocy.core.resources.stock_settings_due_date_warning
import com.patrickzedler.grocy.core.resources.stock_settings_due_soon_days
import com.patrickzedler.grocy.core.resources.stock_settings_overview
import com.patrickzedler.grocy.core.resources.stock_settings_purchase
import com.patrickzedler.grocy.core.resources.stock_settings_purchase_amount
import com.patrickzedler.grocy.core.resources.stock_settings_show_all_out_of_stock
import com.patrickzedler.grocy.core.resources.stock_settings_show_all_out_of_stock_hint
import com.patrickzedler.grocy.core.resources.stock_settings_show_icon
import com.patrickzedler.grocy.core.resources.stock_settings_show_purchased_date
import com.patrickzedler.grocy.core.resources.stock_settings_show_purchased_date_hint
import com.patrickzedler.grocy.core.resources.stock_settings_use_quick_consume
import com.patrickzedler.grocy.feature.settings.impl.SettingNumberItem
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.UserSettingEventEffect
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Grocy's stock settings of the user in its groups: presets for new products, stock overview,
 * purchase, consume and the decimal places. Settings of turned off features are hidden.
 */
@Composable
internal fun StockSettingsScreen(
    viewModel: StockSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val options by viewModel.options.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    UserSettingEventEffect(viewModel.events, snackbarHostState)

    SettingsScaffold(
        title = stringResource(Res.string.settings_stock),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
        // Opened from the user settings, it returns to them beside the categories too
        hasBackButton = true,
        snackbarHostState = snackbarHostState,
    ) {
        val form = viewModel.form
        val currentOptions = options
        // Empty for the moment until the stored settings are read
        if (form != null && currentOptions != null) {
            stockSettings(form, currentOptions, viewModel)
        }
    }
}

private fun LazyListScope.stockSettings(
    form: StockSettingsForm,
    options: StockSettingsOptions,
    viewModel: StockSettingsViewModel,
) {
    val config = options.config
    fun preset(label: StringResource, setting: StockPresetSetting, choices: List<DropdownOption>) =
        fieldItem { PresetItem(label, choices, setting, form, viewModel) }
    fun number(label: StringResource, setting: StockNumberSetting, enabled: Boolean = true) =
        fieldItem { NumberItem(label, setting, form, enabled) }
    fun switch(label: StringResource, setting: StockSwitchSetting, help: StringResource? = null) =
        rowItem { index, count -> SwitchItem(label, setting, form, viewModel, index, count, help) }

    segmentedGroup(key = "presets", title = Res.string.products_presets) {
        GroupItems(
            // The presets of new products' choices belong together
            connectedFields(
                if (config.stockLocationTracking) {
                    preset(
                        Res.string.data_location,
                        StockPresetSetting.LOCATION,
                        options.locations.map { DropdownOption(it.id, it.name) },
                    )
                } else {
                    null
                },
                preset(
                    Res.string.data_product_group,
                    StockPresetSetting.PRODUCT_GROUP,
                    options.productGroups.map { DropdownOption(it.id, it.name) },
                ),
                preset(
                    Res.string.data_quantity_unit,
                    StockPresetSetting.QUANTITY_UNIT,
                    options.quantityUnits.map { DropdownOption(it.id, it.name) },
                ),
            ),
            number(Res.string.stock_settings_default_due_days, StockNumberSetting.PRESET_DUE_DAYS),
            if (config.stockProductOpenedTracking) {
                switch(
                    Res.string.product_treat_opened_as_out_of_stock,
                    StockSwitchSetting.TREAT_OPENED_AS_OUT_OF_STOCK,
                )
            } else {
                null
            },
            if (config.stockBestBeforeDateTracking && options.hasDueTypePreset) {
                rowItem { index, count -> DueTypeItem(form, viewModel, index, count) }
            } else {
                null
            },
            if (config.labelPrinter) {
                rowItem { index, count -> LabelTypeItem(form, viewModel, index, count) }
            } else {
                null
            },
        )
    }

    segmentedGroup(key = "overview", title = Res.string.stock_settings_overview) {
        GroupItems(
            number(Res.string.stock_settings_due_soon_days, StockNumberSetting.DUE_SOON_DAYS),
            switch(
                Res.string.stock_settings_show_icon,
                StockSwitchSetting.SHOW_ICON_ON_SHOPPING_LIST,
            ),
            switch(
                Res.string.stock_settings_show_all_out_of_stock,
                StockSwitchSetting.SHOW_ALL_OUT_OF_STOCK,
                help = Res.string.stock_settings_show_all_out_of_stock_hint,
            ),
        )
    }

    segmentedGroup(key = "purchase", title = Res.string.stock_settings_purchase) {
        GroupItems(
            number(Res.string.stock_settings_purchase_amount, StockNumberSetting.PURCHASE_AMOUNT),
            switch(
                Res.string.stock_settings_show_purchased_date,
                StockSwitchSetting.SHOW_PURCHASED_DATE,
                help = Res.string.stock_settings_show_purchased_date_hint,
            ),
            switch(
                Res.string.stock_settings_due_date_warning,
                StockSwitchSetting.SHOW_DUE_DATE_WARNING,
            ),
        )
    }

    segmentedGroup(key = "consume", title = Res.string.stock_settings_consume) {
        GroupItems(
            number(
                Res.string.stock_settings_consume_amount,
                StockNumberSetting.CONSUME_AMOUNT,
                // The product's quick consume amount takes its place
                enabled = form.switches[StockSwitchSetting.USE_QUICK_CONSUME_AMOUNT] != true,
            ),
            switch(
                Res.string.stock_settings_use_quick_consume,
                StockSwitchSetting.USE_QUICK_CONSUME_AMOUNT,
            ),
        )
    }

    segmentedGroup(key = "common", title = Res.string.stock_settings_common) {
        val prices = config.stockPriceTracking
        GroupItems(
            // The decimal places belong together
            connectedFields(
                number(
                    Res.string.stock_settings_decimals_amounts,
                    StockNumberSetting.DECIMALS_AMOUNTS,
                ),
                if (prices) {
                    number(
                        Res.string.stock_settings_decimals_prices_input,
                        StockNumberSetting.DECIMALS_PRICES_INPUT,
                    )
                } else {
                    null
                },
                if (prices) {
                    number(
                        Res.string.stock_settings_decimals_prices_display,
                        StockNumberSetting.DECIMALS_PRICES_DISPLAY,
                    )
                } else {
                    null
                },
            ),
            if (prices) {
                switch(
                    Res.string.stock_settings_auto_decimal_separator,
                    StockSwitchSetting.AUTO_DECIMAL_SEPARATOR,
                    help = Res.string.stock_settings_auto_decimal_separator_hint,
                )
            } else {
                null
            },
        )
    }
}

@Composable
private fun PresetItem(
    label: StringResource,
    options: List<DropdownOption>,
    setting: StockPresetSetting,
    form: StockSettingsForm,
    viewModel: StockSettingsViewModel,
) {
    SearchableDropdownField(
        label = stringResource(label),
        options = options,
        selectedId = form.presets[setting],
        onSelectedIdChange = { viewModel.setPreset(setting, it) },
        modifier = Modifier.fillMaxWidth(),
        noneLabel = stringResource(Res.string.data_none),
    )
}

@Composable
private fun NumberItem(
    label: StringResource,
    setting: StockNumberSetting,
    form: StockSettingsForm,
    enabled: Boolean,
) {
    SettingNumberItem(
        label = stringResource(label),
        state = form.numbers.getValue(setting),
        stepper = NumberStepper(min = setting.min, max = setting.max),
        error = form.errors[setting],
        enabled = enabled,
    )
}

@Composable
private fun SwitchItem(
    label: StringResource,
    setting: StockSwitchSetting,
    form: StockSettingsForm,
    viewModel: StockSettingsViewModel,
    index: Int,
    count: Int,
    help: StringResource?,
) {
    SegmentedSwitchItem(
        headline = stringResource(label),
        help = help?.let { stringResource(it) },
        checked = form.switches[setting] == true,
        onCheckedChange = { viewModel.setSwitch(setting, it) },
        index = index,
        count = count,
    )
}

/** Grocy's "Due date type" of new products, like in the product form. */
@Composable
private fun DueTypeItem(
    form: StockSettingsForm,
    viewModel: StockSettingsViewModel,
    index: Int,
    count: Int,
) {
    SegmentedContainer(index = index, count = count) {
        SegmentedTexts(headline = stringResource(Res.string.product_due_type))
        Spacer(Modifier.height(12.dp))
        ConnectedButtonGroup(
            options = DueType.entries,
            checked = form.dueType,
            onCheckedChange = viewModel::setDueType,
            modifier = Modifier.fillMaxWidth(),
            label = { type ->
                stringResource(
                    when (type) {
                        DueType.BEST_BEFORE -> Res.string.product_due_type_best_before
                        DueType.EXPIRATION -> Res.string.product_due_type_expiration
                    },
                )
            },
        )
    }
}

/** Grocy's "Default stock entry label": no label, a single label or one per unit. */
@Composable
private fun LabelTypeItem(
    form: StockSettingsForm,
    viewModel: StockSettingsViewModel,
    index: Int,
    count: Int,
) {
    SegmentedContainer(index = index, count = count) {
        SegmentedTexts(headline = stringResource(Res.string.product_stock_label))
        Spacer(Modifier.height(12.dp))
        ConnectedButtonGroup(
            options = LabelTypes,
            checked = form.labelType,
            onCheckedChange = viewModel::setLabelType,
            modifier = Modifier.fillMaxWidth(),
            label = { type ->
                stringResource(
                    when (type) {
                        1 -> Res.string.product_stock_label_single
                        2 -> Res.string.product_stock_label_per_unit
                        else -> Res.string.product_stock_label_none
                    },
                )
            },
        )
    }
}

// Grocy's label types: none, single, per unit
private val LabelTypes = listOf(0, 1, 2)

package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.HelpButton
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedTexts
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.model.masterdata.DueType
import com.patrickzedler.grocy.core.model.masterdata.PurchasePriceType
import com.patrickzedler.grocy.core.model.masterdata.StockLabelType
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.product_due_type
import com.patrickzedler.grocy.core.resources.product_due_type_best_before
import com.patrickzedler.grocy.core.resources.product_due_type_best_before_hint
import com.patrickzedler.grocy.core.resources.product_due_type_expiration
import com.patrickzedler.grocy.core.resources.product_due_type_expiration_hint
import com.patrickzedler.grocy.core.resources.product_due_type_hint
import com.patrickzedler.grocy.core.resources.product_price_type_total
import com.patrickzedler.grocy.core.resources.product_price_type_unit
import com.patrickzedler.grocy.core.resources.product_price_type_unspecified
import com.patrickzedler.grocy.core.resources.product_stock_label_none
import com.patrickzedler.grocy.core.resources.product_stock_label_per_unit
import com.patrickzedler.grocy.core.resources.product_stock_label_single
import org.jetbrains.compose.resources.stringResource

/**
 * A single choice as segmented items: one with the [title] and [hint], then a radio button item
 * per option with its [optionLabel] and [optionHint], or [optionHelp] behind a question mark at
 * its end for a long explanation. For a choice of its own, so its options line up with the other
 * items; a choice that belongs to a field stands below it as buttons.
 */
fun <T> radioChoiceItems(
    title: @Composable () -> String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    hint: @Composable () -> String? = { null },
    optionHint: @Composable (T) -> String? = { null },
    optionHelp: @Composable (T) -> String? = { null },
    enabled: Boolean = true,
): Array<GroupItem> = arrayOf(
    rowItem { index, count ->
        SegmentedContainer(index = index, count = count) {
            SegmentedTexts(headline = title(), supporting = hint())
        }
    },
    *options.map { option ->
        rowItem(key = option) { index, count ->
            RadioChoiceItem(
                title = optionLabel(option),
                description = optionHint(option),
                help = optionHelp(option),
                selected = option == selected,
                index = index,
                count = count,
                onClick = { onSelect(option) },
                enabled = enabled,
            )
        }
    }.toTypedArray(),
)

/** Grocy's "Due date type" with its radio buttons, each explained behind a question mark. */
fun dueTypeItems(selected: DueType, onSelect: (DueType) -> Unit): Array<GroupItem> =
    radioChoiceItems(
        title = { stringResource(Res.string.product_due_type) },
        hint = { stringResource(Res.string.product_due_type_hint) },
        options = DueType.entries,
        selected = selected,
        onSelect = onSelect,
        optionLabel = {
            stringResource(
                when (it) {
                    DueType.BEST_BEFORE -> Res.string.product_due_type_best_before
                    DueType.EXPIRATION -> Res.string.product_due_type_expiration
                },
            )
        },
        optionHelp = {
            stringResource(
                when (it) {
                    DueType.BEST_BEFORE -> Res.string.product_due_type_best_before_hint
                    DueType.EXPIRATION -> Res.string.product_due_type_expiration_hint
                },
            )
        },
    )

/**
 * One option of a single choice: a segmented item with a radio button, the item takes clicks.
 * [help] explains the option behind a question mark at its end, for what is too long to stand
 * below the [title].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RadioChoiceItem(
    title: String,
    description: String?,
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
    help: String? = null,
) {
    val haptic = LocalHapticFeedback.current

    SegmentedListItem(
        selected = selected,
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(enabled = enabled),
        enabled = enabled,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                // The item handles the click, the radio button only shows the choice
                RadioButton(selected = selected, enabled = enabled, onClick = null)
            }
        },
        supportingContent = description?.let { { Text(it) } },
        // Stays usable while the option is off limits, it may explain why
        trailingContent = help?.let {
            { LeadingTrailingContentWrapper { HelpButton(title = title, text = it) } }
        },
        content = { Text(title) },
    )
}

/** Grocy's stock entry label as a choice field like Grocy's: none, single or one per unit. */
@Composable
fun StockLabelItem(
    label: String,
    selected: StockLabelType,
    onSelect: (StockLabelType) -> Unit,
    help: String? = null,
    fullLabel: String? = null,
) {
    EnumDropdownItem(
        label = label,
        fullLabel = fullLabel,
        entries = StockLabelType.entries,
        value = StockLabelType::value,
        selected = selected,
        onSelect = onSelect,
        help = help,
        optionLabel = {
            stringResource(
                when (it) {
                    StockLabelType.NONE -> Res.string.product_stock_label_none
                    StockLabelType.SINGLE -> Res.string.product_stock_label_single
                    StockLabelType.PER_UNIT -> Res.string.product_stock_label_per_unit
                },
            )
        },
    )
}

/** Grocy's default purchase price type of a product as a choice field like Grocy's. */
@Composable
fun PurchasePriceTypeItem(
    label: String,
    selected: PurchasePriceType,
    onSelect: (PurchasePriceType) -> Unit,
    help: String? = null,
    fullLabel: String? = null,
) {
    EnumDropdownItem(
        label = label,
        fullLabel = fullLabel,
        entries = PurchasePriceType.entries,
        value = PurchasePriceType::value,
        selected = selected,
        onSelect = onSelect,
        help = help,
        optionLabel = {
            stringResource(
                when (it) {
                    PurchasePriceType.UNSPECIFIED -> Res.string.product_price_type_unspecified
                    PurchasePriceType.UNIT_PRICE -> Res.string.product_price_type_unit
                    PurchasePriceType.TOTAL_PRICE -> Res.string.product_price_type_total
                },
            )
        },
    )
}

/** A choice field of [entries], each with its Grocy [value] as id; nothing to type. */
@Composable
private fun <T> EnumDropdownItem(
    label: String,
    entries: List<T>,
    value: (T) -> Int,
    selected: T,
    onSelect: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    help: String?,
    fullLabel: String?,
) {
    DropdownItem(
        label = label,
        fullLabel = fullLabel,
        options = entries.map { DropdownOption(value(it), optionLabel(it)) },
        selectedId = value(selected),
        onSelectedIdChange = { id -> entries.firstOrNull { value(it) == id }?.let(onSelect) },
        // Every option is one of the list, nothing typed stays unmatched
        onUnmatchedChange = {},
        help = help,
    )
}

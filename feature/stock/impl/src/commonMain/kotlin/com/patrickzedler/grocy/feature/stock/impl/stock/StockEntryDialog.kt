package com.patrickzedler.grocy.feature.stock.impl.stock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.input.KeyboardType
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.SegmentedGroup
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.forms.DateTextItem
import com.patrickzedler.grocy.core.forms.DropdownItem
import com.patrickzedler.grocy.core.forms.FieldRowDefaults
import com.patrickzedler.grocy.core.forms.FormDialog
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.UserfieldItems
import com.patrickzedler.grocy.core.forms.fieldErrorText
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.fieldRow
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.forms.saveMessage
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.data_amount
import com.patrickzedler.grocy.core.resources.data_due_date
import com.patrickzedler.grocy.core.resources.data_location
import com.patrickzedler.grocy.core.resources.data_never_overdue
import com.patrickzedler.grocy.core.resources.data_note
import com.patrickzedler.grocy.core.resources.data_per_stock_unit
import com.patrickzedler.grocy.core.resources.data_price
import com.patrickzedler.grocy.core.resources.data_purchased_date
import com.patrickzedler.grocy.core.resources.data_store
import com.patrickzedler.grocy.core.resources.product_location_required
import com.patrickzedler.grocy.core.resources.product_userfields
import com.patrickzedler.grocy.core.resources.stock_entry_due_required
import com.patrickzedler.grocy.core.resources.stock_entry_edit
import com.patrickzedler.grocy.core.resources.stock_entry_opened
import com.patrickzedler.grocy.core.resources.stock_entry_purchased_required
import com.patrickzedler.grocy.core.resources.stock_entry_reprint_label
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/** Grocy's "Edit stock entry" form as dialog, fields of turned off features hidden. */
@Composable
internal fun StockEntryDialog(
    state: StockEntryDialogState,
    onSave: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val config = state.config
    val errors = state.errors
    // Like Grocy, a changed due date gets a new label
    LaunchedEffect(state) {
        snapshotFlow { state.dueDate.text.toString() to state.neverOverdue }
            .drop(1)
            .collect { if (state.canPrintLabel) state.reprintLabel = true }
    }

    FormDialog(
        title = stringResource(Res.string.stock_entry_edit),
        subtitle = state.productName,
        isSaving = state.isSaving,
        error = state.error?.saveMessage(),
        onSave = onSave,
        onDismissRequest = onDismissRequest,
    ) {
        SegmentedGroup {
            GroupItems(
                fieldItem {
                    TextItem(
                        state = state.amount,
                        autoFocus = true,
                        label = stringResource(Res.string.data_amount),
                        required = true,
                        error = fieldErrorText(errors[StockEntryField.AMOUNT]),
                        suffix = state.stockUnitName,
                        keyboardType = KeyboardType.Decimal,
                        stepper = NumberStepper.Positive,
                    )
                },
                fieldRow(
                    fieldItem {
                        DateItem(
                            state = state,
                            field = StockEntryField.PURCHASED_DATE,
                            label = stringResource(Res.string.data_purchased_date),
                        )
                    },
                    if (config.stockBestBeforeDateTracking) {
                        fieldItem {
                            DateItem(
                                state = state,
                                field = StockEntryField.DUE_DATE,
                                label = stringResource(Res.string.data_due_date),
                            )
                        }
                    } else {
                        null
                    },
                    minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
                    connected = true,
                ),
                if (config.stockBestBeforeDateTracking) {
                    rowItem { index, count ->
                        SegmentedSwitchItem(
                            headline = stringResource(Res.string.data_never_overdue),
                            checked = state.neverOverdue,
                            onCheckedChange = { state.neverOverdue = it },
                            index = index,
                            count = count,
                        )
                    }
                } else {
                    null
                },
            )
        }
        SegmentedGroup {
            GroupItems(
                if (config.stockPriceTracking) {
                    fieldItem {
                        TextItem(
                            state = state.price,
                            label = stringResource(Res.string.data_price),
                            help = stringResource(Res.string.data_per_stock_unit),
                            error = fieldErrorText(errors[StockEntryField.PRICE]),
                            keyboardType = KeyboardType.Decimal,
                            stepper = NumberStepper(min = 0.0),
                        )
                    }
                } else {
                    null
                },
                fieldRow(
                    if (config.stockPriceTracking) {
                        fieldItem {
                            DropdownItem(
                                label = stringResource(Res.string.data_store),
                                options = state.stores.map { DropdownOption(it.id, it.name) },
                                selectedId = state.storeId,
                                onSelectedIdChange = { state.storeId = it },
                                onUnmatchedChange = { state.isStoreUnmatched = it },
                                optional = true,
                            )
                        }
                    } else {
                        null
                    },
                    if (config.stockLocationTracking) {
                        fieldItem {
                            DropdownItem(
                                label = stringResource(Res.string.data_location),
                                required = true,
                                options = state.locations.map { DropdownOption(it.id, it.name) },
                                selectedId = state.locationId,
                                onSelectedIdChange = { state.locationId = it },
                                onUnmatchedChange = { state.isLocationUnmatched = it },
                                error = fieldErrorText(
                                    errors[StockEntryField.LOCATION],
                                    Res.string.product_location_required,
                                ),
                            )
                        }
                    } else {
                        null
                    },
                    minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
                    connected = true,
                ),
                fieldItem {
                    TextItem(
                        state = state.note,
                        isLastField = true,
                        label = stringResource(Res.string.data_note),
                    )
                },
                if (config.stockProductOpenedTracking) {
                    rowItem { index, count ->
                        SegmentedSwitchItem(
                            headline = stringResource(Res.string.stock_entry_opened),
                            checked = state.open,
                            onCheckedChange = { state.open = it },
                            index = index,
                            count = count,
                        )
                    }
                } else {
                    null
                },
                if (state.canPrintLabel) {
                    rowItem { index, count ->
                        SegmentedSwitchItem(
                            headline = stringResource(Res.string.stock_entry_reprint_label),
                            checked = state.reprintLabel,
                            onCheckedChange = { state.reprintLabel = it },
                            index = index,
                            count = count,
                        )
                    }
                } else {
                    null
                },
            )
        }
        if (state.userfields.isNotEmpty()) {
            SegmentedGroup(title = stringResource(Res.string.product_userfields)) {
                UserfieldItems(
                    userfields = state.userfields,
                    errors = state.userfieldErrors,
                    lastIsLastField = false,
                )
            }
        }
    }
}

/** A date with the calendar button; the due date is off while it is never overdue. */
@Composable
private fun DateItem(
    state: StockEntryDialogState,
    field: StockEntryField,
    label: String,
) {
    val isDue = field == StockEntryField.DUE_DATE
    val text = if (isDue) state.dueDate else state.purchasedDate
    val enabled = !isDue || !state.neverOverdue
    DateTextItem(
        state = text,
        label = label,
        required = enabled,
        error = fieldErrorText(
            state.errors[field],
            if (isDue) {
                Res.string.stock_entry_due_required
            } else {
                Res.string.stock_entry_purchased_required
            },
        ).takeIf { enabled },
        enabled = enabled,
        scanDueDate = isDue,
    )
}

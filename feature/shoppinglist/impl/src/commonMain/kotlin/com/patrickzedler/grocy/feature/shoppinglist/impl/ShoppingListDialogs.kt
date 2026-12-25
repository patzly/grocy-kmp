@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.SegmentedGroup
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.forms.ChangeError
import com.patrickzedler.grocy.core.forms.DeleteDialog
import com.patrickzedler.grocy.core.forms.FormDialog
import com.patrickzedler.grocy.core.forms.FormDialogAction
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.saveMessage
import com.patrickzedler.grocy.core.model.text.dateTimeText
import com.patrickzedler.grocy.core.model.text.grocyDateTimeOf
import com.patrickzedler.grocy.core.model.text.localNowMillis
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_print
import com.patrickzedler.grocy.core.resources.data_amount
import com.patrickzedler.grocy.core.resources.data_note
import com.patrickzedler.grocy.core.resources.data_product
import com.patrickzedler.grocy.core.resources.shopping_list_clear
import com.patrickzedler.grocy.core.resources.shopping_list_clear_question
import com.patrickzedler.grocy.core.resources.shopping_list_clear_question_single
import com.patrickzedler.grocy.core.resources.shopping_list_delete_question
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.shopping_list_notes
import com.patrickzedler.grocy.core.resources.shopping_list_print_failed
import com.patrickzedler.grocy.core.resources.shopping_list_print_group
import com.patrickzedler.grocy.core.resources.shopping_list_print_layout
import com.patrickzedler.grocy.core.resources.shopping_list_print_list
import com.patrickzedler.grocy.core.resources.shopping_list_print_options
import com.patrickzedler.grocy.core.resources.shopping_list_print_show_header
import com.patrickzedler.grocy.core.resources.shopping_list_print_table
import com.patrickzedler.grocy.core.resources.shopping_list_print_time
import com.patrickzedler.grocy.core.resources.shopping_list_thermal_printer
import com.patrickzedler.grocy.core.resources.shopping_list_ungrouped
import com.patrickzedler.grocy.core.ui.printPage
import com.patrickzedler.grocy.core.ui.rememberDocumentPrinter
import org.jetbrains.compose.resources.stringResource

/** The questions of [viewModel] and the forms it opens over the list. */
@Composable
internal fun ShoppingListDialogs(viewModel: ShoppingListViewModel) {
    when (val dialog = viewModel.dialog) {
        is ShoppingListDialog.ClearList -> DeleteDialog(
            question = if (dialog.name != null) {
                stringResource(Res.string.shopping_list_clear_question, dialog.name)
            } else {
                stringResource(Res.string.shopping_list_clear_question_single)
            },
            hint = null,
            confirmText = stringResource(Res.string.shopping_list_clear),
            onDelete = { viewModel.clear(dialog.listId) },
            onDismissRequest = viewModel::dismissDialog,
        )
        is ShoppingListDialog.DeleteList -> DeleteDialog(
            question = stringResource(Res.string.shopping_list_delete_question, dialog.name),
            hint = null,
            onDelete = { viewModel.deleteList(dialog.listId) },
            onDismissRequest = viewModel::dismissDialog,
        )
        null -> Unit
    }
    viewModel.notes?.let { editor ->
        NotesDialog(
            editor = editor,
            onSave = { viewModel.saveNotes() },
            onDismissRequest = viewModel::dismissNotes,
        )
    }
    viewModel.print?.let { options ->
        val state by viewModel.state.collectAsStateWithLifecycle()
        val printList = rememberShoppingListPrint(state, options.layout)
        PrintDialog(
            options = options,
            onShowHeaderChange = viewModel::setPrintHeader,
            onGroupedChange = viewModel::setPrintGrouped,
            onAsListChange = viewModel::setPrintAsList,
            onPrint = {
                printList()
                viewModel.dismissPrint()
            },
            onPrintThermal = viewModel::printThermal
                .takeIf { state?.config?.thermalPrinter == true },
            onDismissRequest = viewModel::dismissPrint,
        )
    }
}

/**
 * Prints the shown list like Grocy's "Print" through the browser's or the system's print dialog:
 * every item, in [layout], with the time of printing.
 */
@Composable
private fun rememberShoppingListPrint(
    state: ShoppingListUiState?,
    layout: ShoppingListPrintLayout,
): () -> Unit {
    val printer = rememberDocumentPrinter()
    val language = LocalLocale.current.toLanguageTag()
    val title = stringResource(Res.string.shopping_list_list)
    val timeText = stringResource(Res.string.shopping_list_print_time)
    val product = stringResource(Res.string.data_product)
    val note = stringResource(Res.string.data_note)
    val amount = stringResource(Res.string.data_amount)
    val ungrouped = stringResource(Res.string.shopping_list_ungrouped)
    val notes = stringResource(Res.string.shopping_list_notes)
    return {
        if (state != null) {
            val listName = state.list?.name ?: title
            val time = dateTimeText(grocyDateTimeOf(localNowMillis()))
            val texts = ShoppingListPrintTexts(
                title = title,
                time = timeText.replace("%1\$s", time),
                product = product,
                note = note,
                amount = amount,
                ungrouped = ungrouped,
                notes = notes,
            )
            val body = shoppingListPrintBody(
                listName = listName,
                rows = state.allRows,
                notes = state.notes,
                layout = layout,
                texts = texts,
                userfieldColumns = state.printColumns,
            )
            printer.printHtml(listName, printPage(listName, language, body))
        }
    }
}

/** Grocy's "Notes" of the list, edited as plain text. */
@Composable
private fun NotesDialog(
    editor: NotesEditor,
    onSave: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val title = stringResource(Res.string.shopping_list_notes)
    // Saved offline too, so there is nothing to wait for
    FormDialog(
        title = title,
        isSaving = false,
        error = null,
        onSave = onSave,
        onDismissRequest = onDismissRequest,
    ) {
        SegmentedGroup {
            GroupItems(
                fieldItem {
                    TextItem(
                        state = editor.text,
                        label = title,
                        multiLine = true,
                        autoFocus = true,
                    )
                },
            )
        }
    }
}

/**
 * Grocy's print options: header, grouping and layout, kept as user settings; "Print" opens the
 * browser's or system's print dialog, "Thermal printer" lets the server print.
 */
@Composable
private fun PrintDialog(
    options: PrintOptions,
    onShowHeaderChange: (Boolean) -> Unit,
    onGroupedChange: (Boolean) -> Unit,
    onAsListChange: (Boolean) -> Unit,
    onPrint: () -> Unit,
    onPrintThermal: (() -> Unit)?,
    onDismissRequest: () -> Unit,
) {
    val layout = options.layout
    FormDialog(
        title = stringResource(Res.string.shopping_list_print_options),
        isSaving = options.isPrinting,
        error = options.error?.printMessage(),
        onSave = onPrint,
        onDismissRequest = onDismissRequest,
        saveText = stringResource(Res.string.action_print),
        extraAction = onPrintThermal?.let {
            FormDialogAction(stringResource(Res.string.shopping_list_thermal_printer), it)
        },
    ) {
        SegmentedGroup {
            SegmentedSwitchItem(
                headline = stringResource(Res.string.shopping_list_print_show_header),
                checked = layout.showHeader,
                onCheckedChange = onShowHeaderChange,
                index = 0,
                count = 2,
            )
            SegmentedSwitchItem(
                headline = stringResource(Res.string.shopping_list_print_group),
                checked = layout.groupByProductGroup,
                onCheckedChange = onGroupedChange,
                // Grocy groups only the table
                enabled = !layout.asList,
                index = 1,
                count = 2,
            )
        }
        // Announced together as one choice
        SegmentedGroup(
            title = stringResource(Res.string.shopping_list_print_layout),
            modifier = Modifier.selectableGroup(),
        ) {
            LayoutChoice(
                text = stringResource(Res.string.shopping_list_print_table),
                selected = !layout.asList,
                onClick = { onAsListChange(false) },
                index = 0,
            )
            LayoutChoice(
                text = stringResource(Res.string.shopping_list_print_list),
                selected = layout.asList,
                onClick = { onAsListChange(true) },
                index = 1,
            )
        }
    }
}

@Composable
private fun LayoutChoice(text: String, selected: Boolean, onClick: () -> Unit, index: Int) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        selected = selected,
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = 2),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                // The item handles the click, the radio button only shows the choice
                RadioButton(selected = selected, onClick = null)
            }
        },
        content = { Text(text) },
    )
}

/** Grocy's "Unable to print" with the server's explanation. */
@Composable
private fun ChangeError.printMessage(): String = when (this) {
    ChangeError.Offline -> saveMessage()
    is ChangeError.Failed -> listOfNotNull(
        stringResource(Res.string.shopping_list_print_failed),
        serverMessage,
    ).joinToString("\n")
}


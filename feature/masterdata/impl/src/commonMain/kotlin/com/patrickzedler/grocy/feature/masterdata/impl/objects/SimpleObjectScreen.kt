package com.patrickzedler.grocy.feature.masterdata.impl.objects

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.design.component.FloatingToolbarIconButton
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.forms.FieldRowDefaults
import com.patrickzedler.grocy.core.forms.FormFrame
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.ObjectAction
import com.patrickzedler.grocy.core.forms.ObjectActionsHost
import com.patrickzedler.grocy.core.forms.ObjectActionsViewModel
import com.patrickzedler.grocy.core.forms.ObjectField
import com.patrickzedler.grocy.core.forms.ObjectFormScreen
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.connectedFields
import com.patrickzedler.grocy.core.forms.fieldErrorText
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.fieldRow
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.battery_charge_interval
import com.patrickzedler.grocy.core.resources.battery_charge_interval_hint
import com.patrickzedler.grocy.core.resources.battery_form_title
import com.patrickzedler.grocy.core.resources.battery_form_title_new
import com.patrickzedler.grocy.core.resources.battery_used_in
import com.patrickzedler.grocy.core.resources.ic_rounded_edit_attributes
import com.patrickzedler.grocy.core.resources.ic_rounded_science
import com.patrickzedler.grocy.core.resources.location_form_title
import com.patrickzedler.grocy.core.resources.location_form_title_new
import com.patrickzedler.grocy.core.resources.location_is_freezer
import com.patrickzedler.grocy.core.resources.location_is_freezer_hint
import com.patrickzedler.grocy.core.resources.objects_default_conversions
import com.patrickzedler.grocy.core.resources.product_active
import com.patrickzedler.grocy.core.resources.product_description
import com.patrickzedler.grocy.core.resources.product_group_form_title
import com.patrickzedler.grocy.core.resources.product_group_form_title_new
import com.patrickzedler.grocy.core.resources.product_name
import com.patrickzedler.grocy.core.resources.product_name_required
import com.patrickzedler.grocy.core.resources.products_configure_userfields
import com.patrickzedler.grocy.core.resources.quantity_unit_form_title
import com.patrickzedler.grocy.core.resources.quantity_unit_form_title_new
import com.patrickzedler.grocy.core.resources.quantity_unit_name
import com.patrickzedler.grocy.core.resources.quantity_unit_name_plural
import com.patrickzedler.grocy.core.resources.quantity_unit_plural_forms
import com.patrickzedler.grocy.core.resources.quantity_unit_plural_forms_hint
import com.patrickzedler.grocy.core.resources.quantity_unit_save_hint
import com.patrickzedler.grocy.core.resources.quantity_unit_test_plural_forms
import com.patrickzedler.grocy.core.resources.store_form_title
import com.patrickzedler.grocy.core.resources.store_form_title_new
import com.patrickzedler.grocy.core.resources.task_category_form_title
import com.patrickzedler.grocy.core.resources.task_category_form_title_new
import com.patrickzedler.grocy.feature.masterdata.impl.conversion.ConversionDialog
import com.patrickzedler.grocy.feature.masterdata.impl.conversion.ConversionOwner
import com.patrickzedler.grocy.feature.masterdata.impl.conversion.ConversionsViewModel
import com.patrickzedler.grocy.feature.masterdata.impl.related.conversionsGroup
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Grocy's form of a location, store, quantity unit, product group, battery or task category;
 * a quantity unit's with its default [conversions] and what deletes them.
 */
@Composable
internal fun SimpleObjectScreen(
    viewModel: SimpleObjectViewModel,
    frame: FormFrame,
    onConfigureUserfieldsClick: (entity: String) -> Unit,
    modifier: Modifier = Modifier,
    conversions: ConversionsViewModel? = null,
    conversionActions: ObjectActionsViewModel? = null,
) {
    val kind = viewModel.kind
    val (createTitle, editTitle) = kind.formTitles
    val conversionItems = conversions?.items?.collectAsStateWithLifecycle()?.value.orEmpty()
    val snackbarHostState = remember { SnackbarHostState() }

    if (conversions != null) {
        // A created unit gets its conversions now
        LaunchedEffect(viewModel.objectId, viewModel.isNew) {
            if (!viewModel.isNew) conversions.showOwner(ConversionOwner.Unit(viewModel.objectId))
        }
        conversions.dialog?.let { dialog ->
            ConversionDialog(
                state = dialog,
                onSave = conversions::save,
                onDismissRequest = conversions::dismissDialog,
            )
        }
    }
    if (conversionActions != null) {
        ObjectActionsHost(conversionActions, snackbarHostState) {}
    }
    viewModel.pluralTest?.let { amount ->
        PluralTestDialog(
            amount = amount,
            result = viewModel.pluralTestResult,
            onDismissRequest = viewModel::dismissPluralTest,
        )
    }

    ObjectFormScreen(
        title = stringResource(if (viewModel.isNew) createTitle else editTitle),
        viewModel = viewModel,
        frame = frame,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        toolbarActions = {
            // Grocy's "Test plural forms", only where the unit has plural forms
            if (kind == ObjectListKind.QUANTITY_UNITS && viewModel.showPluralForms) {
                FloatingToolbarIconButton(
                    painter = painterResource(Res.drawable.ic_rounded_science),
                    contentDescription = stringResource(Res.string.quantity_unit_test_plural_forms),
                    onClick = viewModel::openPluralTest,
                )
            }
            kind.userfieldEntity?.let { entity ->
                FloatingToolbarIconButton(
                    painter = painterResource(Res.drawable.ic_rounded_edit_attributes),
                    contentDescription = stringResource(Res.string.products_configure_userfields),
                    onClick = { onConfigureUserfieldsClick(entity) },
                )
            }
        },
    ) { form ->
        val errors = viewModel.errors
        segmentedGroup(key = "general") {
            GroupItems(
                // A unit's names and plural forms belong together
                connectedFields(
                    fieldRow(
                        fieldItem {
                            TextItem(
                                state = form.name,
                                autoFocus = viewModel.isNew,
                                label = stringResource(
                                    if (kind == ObjectListKind.QUANTITY_UNITS) {
                                        Res.string.quantity_unit_name
                                    } else {
                                        Res.string.product_name
                                    },
                                ),
                                required = true,
                                error = fieldErrorText(
                                    errors[ObjectField.NAME],
                                    Res.string.product_name_required,
                                ),
                            )
                        },
                        if (kind == ObjectListKind.QUANTITY_UNITS) {
                            fieldItem {
                                TextItem(
                                    state = form.namePlural,
                                    label = stringResource(Res.string.quantity_unit_name_plural),
                                )
                            }
                        } else {
                            null
                        },
                        minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
                    ),
                    if (kind == ObjectListKind.QUANTITY_UNITS && viewModel.showPluralForms) {
                        fieldItem {
                            TextItem(
                                state = form.pluralForms,
                                label = stringResource(Res.string.quantity_unit_plural_forms),
                                hint = stringResource(
                                    Res.string.quantity_unit_plural_forms_hint,
                                    viewModel.pluralFormCount,
                                ),
                                multiLine = true,
                            )
                        }
                    } else {
                        null
                    },
                ),
                rowItem { index, count ->
                    SegmentedSwitchItem(
                        headline = stringResource(Res.string.product_active),
                        checked = form.active,
                        onCheckedChange = { form.active = it },
                        index = index,
                        count = count,
                    )
                },
                fieldItem {
                    TextItem(
                        state = form.description,
                        label = stringResource(Res.string.product_description),
                        multiLine = true,
                    )
                },
                if (kind == ObjectListKind.LOCATIONS && viewModel.showFreezer) {
                    rowItem { index, count ->
                        SegmentedSwitchItem(
                            headline = stringResource(Res.string.location_is_freezer),
                            help = stringResource(Res.string.location_is_freezer_hint),
                            checked = form.isFreezer,
                            onCheckedChange = { form.isFreezer = it },
                            index = index,
                            count = count,
                        )
                    }
                } else {
                    null
                },
                // Where a battery is used and how often it is charged belong together
                connectedFields(
                    if (kind == ObjectListKind.BATTERIES) {
                        fieldItem {
                            TextItem(
                                state = form.usedIn,
                                label = stringResource(Res.string.battery_used_in),
                            )
                        }
                    } else {
                        null
                    },
                    if (kind == ObjectListKind.BATTERIES) {
                        fieldItem {
                            TextItem(
                                state = form.chargeIntervalDays,
                                isLastField = !viewModel.hasUserfields,
                                label = stringResource(Res.string.battery_charge_interval),
                                required = true,
                                help = stringResource(Res.string.battery_charge_interval_hint),
                                error = fieldErrorText(errors[ObjectField.CHARGE_INTERVAL]),
                                keyboardType = KeyboardType.Number,
                                stepper = NumberStepper(min = 0.0),
                            )
                        }
                    } else {
                        null
                    },
                ),
            )
        }
        if (kind == ObjectListKind.QUANTITY_UNITS && conversions != null) {
            conversionsGroup(
                title = Res.string.objects_default_conversions,
                items = conversionItems,
                canAdd = !viewModel.isNew,
                disabledHint = Res.string.quantity_unit_save_hint,
                onConversionClick = conversions::open,
                onDeleteClick = { conversionActions?.request(ObjectAction.DELETE, it) },
                onAddClick = { conversions.open() },
            )
        }
    }
}

/** Titles of the form when it creates and when it edits an object of this kind. */
private val ObjectListKind.formTitles: Pair<StringResource, StringResource>
    get() = when (this) {
        ObjectListKind.LOCATIONS ->
            Res.string.location_form_title_new to Res.string.location_form_title
        ObjectListKind.STORES ->
            Res.string.store_form_title_new to Res.string.store_form_title
        ObjectListKind.QUANTITY_UNITS ->
            Res.string.quantity_unit_form_title_new to Res.string.quantity_unit_form_title
        ObjectListKind.PRODUCT_GROUPS ->
            Res.string.product_group_form_title_new to Res.string.product_group_form_title
        ObjectListKind.BATTERIES ->
            Res.string.battery_form_title_new to Res.string.battery_form_title
        ObjectListKind.TASK_CATEGORIES ->
            Res.string.task_category_form_title_new to Res.string.task_category_form_title
        else -> error("$this has a form of its own")
    }

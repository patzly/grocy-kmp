package com.patrickzedler.grocy.feature.masterdata.impl.objects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.FloatingToolbarIconButton
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.forms.ChoiceItem
import com.patrickzedler.grocy.core.forms.DropdownItem
import com.patrickzedler.grocy.core.forms.FieldRowDefaults
import com.patrickzedler.grocy.core.forms.FormFrame
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.ObjectField
import com.patrickzedler.grocy.core.forms.ObjectFormScreen
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.connectedFields
import com.patrickzedler.grocy.core.forms.fieldErrorText
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.fieldRow
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.data_none
import com.patrickzedler.grocy.core.resources.ic_rounded_edit_attributes
import com.patrickzedler.grocy.core.resources.objects_configure_fields
import com.patrickzedler.grocy.core.resources.product_description
import com.patrickzedler.grocy.core.resources.product_name
import com.patrickzedler.grocy.core.resources.userentity_form_title
import com.patrickzedler.grocy.core.resources.userentity_form_title_new
import com.patrickzedler.grocy.core.resources.userentity_icon
import com.patrickzedler.grocy.core.resources.userentity_icon_hint
import com.patrickzedler.grocy.core.resources.userentity_show_in_sidebar
import com.patrickzedler.grocy.core.resources.userfield_caption
import com.patrickzedler.grocy.core.resources.userfield_caption_hint
import com.patrickzedler.grocy.core.resources.userfield_caption_required
import com.patrickzedler.grocy.core.resources.userfield_config
import com.patrickzedler.grocy.core.resources.userfield_config_hint
import com.patrickzedler.grocy.core.resources.userfield_default_now
import com.patrickzedler.grocy.core.resources.userfield_default_value
import com.patrickzedler.grocy.core.resources.userfield_entity
import com.patrickzedler.grocy.core.resources.userfield_entity_required
import com.patrickzedler.grocy.core.resources.userfield_form_title
import com.patrickzedler.grocy.core.resources.userfield_form_title_new
import com.patrickzedler.grocy.core.resources.userfield_mandatory
import com.patrickzedler.grocy.core.resources.userfield_mandatory_hint
import com.patrickzedler.grocy.core.resources.userfield_name_hint
import com.patrickzedler.grocy.core.resources.userfield_name_invalid
import com.patrickzedler.grocy.core.resources.userfield_show_as_column
import com.patrickzedler.grocy.core.resources.userfield_sort_number
import com.patrickzedler.grocy.core.resources.userfield_sort_number_hint
import com.patrickzedler.grocy.core.resources.userfield_type
import com.patrickzedler.grocy.core.resources.userfield_type_required
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Grocy's userfield form: where the field appears, its names, type and options. */
@Composable
internal fun UserfieldScreen(
    viewModel: UserfieldViewModel,
    frame: FormFrame,
    modifier: Modifier = Modifier,
) {
    val entities by viewModel.entities.collectAsStateWithLifecycle()

    ObjectFormScreen(
        title = stringResource(
            if (viewModel.isNew) {
                Res.string.userfield_form_title_new
            } else {
                Res.string.userfield_form_title
            },
        ),
        viewModel = viewModel,
        frame = frame,
        modifier = modifier,
    ) { form ->
        val errors = viewModel.errors
        segmentedGroup(key = "general") {
            val type = form.type
            // An entity of a link stays choosable even when it is unknown here
            val entityOptions = (entities + listOfNotNull(form.entity)).distinct().sorted()
            GroupItems(
                fieldItem {
                    DropdownItem(
                        label = stringResource(Res.string.userfield_entity),
                        required = true,
                        options = entityOptions.mapIndexed { i, it -> DropdownOption(i, it) },
                        selectedId = entityOptions.indexOf(form.entity).takeIf { it >= 0 },
                        onSelectedIdChange = { id -> form.entity = id?.let(entityOptions::get) },
                        onUnmatchedChange = { form.setUnmatched(UserfieldChoice.ENTITY, it) },
                        error = fieldErrorText(
                            errors[ObjectField.ENTITY],
                            Res.string.userfield_entity_required,
                        ),
                    )
                },
                // The name and the caption users see belong together
                connectedFields(
                    fieldItem {
                        TextItem(
                            state = form.name,
                            autoFocus = viewModel.isNew,
                            label = stringResource(Res.string.product_name),
                            required = true,
                            help = stringResource(Res.string.userfield_name_hint),
                            error = fieldErrorText(
                                errors[ObjectField.NAME],
                                Res.string.userfield_name_invalid,
                            ),
                            keyboardType = KeyboardType.Ascii,
                        )
                    },
                    fieldItem {
                        TextItem(
                            state = form.caption,
                            label = stringResource(Res.string.userfield_caption),
                            required = true,
                            help = stringResource(Res.string.userfield_caption_hint),
                            error = fieldErrorText(
                                errors[ObjectField.CAPTION],
                                Res.string.userfield_caption_required,
                            ),
                        )
                    },
                ),
                // The options belong to the type
                connectedFields(
                    fieldRow(
                        fieldItem {
                            TextItem(
                                state = form.sortNumber,
                                label = stringResource(Res.string.userfield_sort_number),
                                help = stringResource(Res.string.userfield_sort_number_hint),
                                error = fieldErrorText(errors[ObjectField.SORT_NUMBER]),
                                keyboardType = KeyboardType.Number,
                                stepper = NumberStepper(min = 0.0),
                            )
                        },
                        fieldItem {
                            DropdownItem(
                                label = stringResource(Res.string.userfield_type),
                                required = true,
                                options = GrocyUserfieldTypes.map {
                                    DropdownOption(it.ordinal, stringResource(it.label))
                                },
                                selectedId = type?.ordinal,
                                onSelectedIdChange = { id ->
                                    form.type = GrocyUserfieldTypes.firstOrNull { it.ordinal == id }
                                },
                                onUnmatchedChange = { form.setUnmatched(UserfieldChoice.TYPE, it) },
                                error = fieldErrorText(
                                    errors[ObjectField.TYPE],
                                    Res.string.userfield_type_required,
                                ),
                            )
                        },
                        minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
                    ),
                    if (type?.hasOptions == true) {
                        fieldItem {
                            TextItem(
                                state = form.config,
                                label = stringResource(Res.string.userfield_config),
                                hint = stringResource(Res.string.userfield_config_hint),
                                multiLine = true,
                            )
                        }
                    } else {
                        null
                    },
                ),
                if (type?.hasDefaultValue == true) {
                    rowItem { index, count ->
                        ChoiceItem(
                            label = stringResource(Res.string.userfield_default_value),
                            options = listOf(null, USERFIELD_DEFAULT_NOW),
                            selected = form.defaultValue,
                            onSelect = { form.defaultValue = it },
                            optionLabel = {
                                stringResource(
                                    if (it == null) {
                                        Res.string.data_none
                                    } else {
                                        Res.string.userfield_default_now
                                    },
                                )
                            },
                            index = index,
                            count = count,
                        )
                    }
                } else {
                    null
                },
                rowItem { index, count ->
                    SegmentedSwitchItem(
                        headline = stringResource(Res.string.userfield_show_as_column),
                        checked = form.showAsColumnInTables,
                        onCheckedChange = { form.showAsColumnInTables = it },
                        index = index,
                        count = count,
                    )
                },
                rowItem { index, count ->
                    SegmentedSwitchItem(
                        headline = stringResource(Res.string.userfield_mandatory),
                        help = stringResource(Res.string.userfield_mandatory_hint),
                        checked = form.inputRequired,
                        onCheckedChange = { form.inputRequired = it },
                        index = index,
                        count = count,
                    )
                },
            )
        }
    }
}

/** Grocy's userentity form; its fields are configured as userfields of the entity. */
@Composable
internal fun UserentityScreen(
    viewModel: UserentityViewModel,
    frame: FormFrame,
    onConfigureFieldsClick: (entity: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ObjectFormScreen(
        title = stringResource(
            if (viewModel.isNew) {
                Res.string.userentity_form_title_new
            } else {
                Res.string.userentity_form_title
            },
        ),
        viewModel = viewModel,
        frame = frame,
        modifier = modifier,
        toolbarActions = {
            // The fields belong to the saved name
            val savedName = viewModel.savedName
            FloatingToolbarIconButton(
                painter = painterResource(Res.drawable.ic_rounded_edit_attributes),
                contentDescription = stringResource(Res.string.objects_configure_fields),
                onClick = {
                    savedName?.let {
                        onConfigureFieldsClick(MasterDataRepository.USERENTITY_PREFIX + it)
                    }
                },
                enabled = savedName != null,
            )
        },
    ) { form ->
        val errors = viewModel.errors
        segmentedGroup(key = "general") {
            GroupItems(
                // The name and the caption users see belong together
                connectedFields(
                    fieldItem {
                        TextItem(
                            state = form.name,
                            autoFocus = viewModel.isNew,
                            label = stringResource(Res.string.product_name),
                            required = true,
                            error = fieldErrorText(
                                errors[ObjectField.NAME],
                                Res.string.userfield_name_invalid,
                            ),
                            keyboardType = KeyboardType.Ascii,
                        )
                    },
                    fieldItem {
                        TextItem(
                            state = form.caption,
                            label = stringResource(Res.string.userfield_caption),
                            required = true,
                            error = fieldErrorText(
                                errors[ObjectField.CAPTION],
                                Res.string.userfield_caption_required,
                            ),
                        )
                    },
                ),
                fieldItem {
                    TextItem(
                        state = form.description,
                        label = stringResource(Res.string.product_description),
                        multiLine = true,
                    )
                },
                rowItem { index, count ->
                    SegmentedSwitchItem(
                        headline = stringResource(Res.string.userentity_show_in_sidebar),
                        checked = form.showInSidebarMenu,
                        onCheckedChange = { form.showInSidebarMenu = it },
                        index = index,
                        count = count,
                    )
                },
                fieldItem {
                    TextItem(
                        state = form.iconCssClass,
                        isLastField = true,
                        label = stringResource(Res.string.userentity_icon),
                        hint = stringResource(Res.string.userentity_icon_hint),
                        keyboardType = KeyboardType.Ascii,
                    )
                },
            )
        }
    }
}

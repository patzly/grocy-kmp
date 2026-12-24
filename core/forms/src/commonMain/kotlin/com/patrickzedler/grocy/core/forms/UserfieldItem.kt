@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.AppBarMenuItem
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.FieldLabel
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ListItemOverflowMenu
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.RequiredFieldEffect
import com.patrickzedler.grocy.core.design.component.RoundedTextField
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.SegmentedTexts
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.contextMenu
import com.patrickzedler.grocy.core.design.component.rememberContextMenuState
import com.patrickzedler.grocy.core.design.component.requiredLabel
import com.patrickzedler.grocy.core.model.masterdata.UserfieldType
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_delete
import com.patrickzedler.grocy.core.resources.data_date_invalid
import com.patrickzedler.grocy.core.resources.data_datetime_invalid
import com.patrickzedler.grocy.core.resources.data_number_invalid
import com.patrickzedler.grocy.core.resources.drop_file_here
import com.patrickzedler.grocy.core.resources.drop_picture_here
import com.patrickzedler.grocy.core.resources.equipment_manual_none
import com.patrickzedler.grocy.core.resources.equipment_manual_will_delete
import com.patrickzedler.grocy.core.resources.ic_rounded_check
import com.patrickzedler.grocy.core.resources.ic_rounded_description
import com.patrickzedler.grocy.core.resources.ic_rounded_image
import com.patrickzedler.grocy.core.resources.product_picture_choose
import com.patrickzedler.grocy.core.resources.product_picture_none
import com.patrickzedler.grocy.core.resources.product_picture_will_delete
import com.patrickzedler.grocy.core.resources.product_userfield_file
import com.patrickzedler.grocy.core.resources.product_userfield_link
import com.patrickzedler.grocy.core.resources.product_userfield_required
import com.patrickzedler.grocy.core.resources.product_userfield_title
import com.patrickzedler.grocy.core.resources.userfield_choose_file
import com.patrickzedler.grocy.core.ui.dropHighlight
import com.patrickzedler.grocy.core.ui.fileDropTarget
import com.patrickzedler.grocy.core.ui.imageDropTarget
import com.patrickzedler.grocy.core.ui.message
import com.patrickzedler.grocy.core.ui.rememberDropTargetState
import com.patrickzedler.grocy.core.ui.rememberFilePicker
import com.patrickzedler.grocy.core.ui.rememberImagePicker
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The inputs of [userfields] as one group, used by the forms of every object with userfields:
 * each by its type, a field or a segmented item. The last one submits the form when
 * [lastIsLastField]; [autoFocusFirst] focuses the first, e.g. in a form of userfields only.
 */
@Composable
fun UserfieldItems(
    userfields: List<UserfieldInput>,
    errors: Map<String, UserfieldError>,
    lastIsLastField: Boolean = true,
    autoFocusFirst: Boolean = false,
) {
    GroupItems(
        *userfields.mapIndexed { index, input ->
            userfieldItem(
                input = input,
                error = errors[input.userfield.name],
                isLastField = lastIsLastField && index == userfields.lastIndex,
                autoFocus = autoFocusFirst && index == 0,
            )
        }.toTypedArray(),
    )
}

/** The input of one userfield by its type. */
private fun userfieldItem(
    input: UserfieldInput,
    error: UserfieldError?,
    isLastField: Boolean,
    autoFocus: Boolean,
): GroupItem {
    val field = input.userfield
    val required = field.isRequired
    // The caption of a segmented item, which has no field label
    val caption: @Composable () -> String = {
        if (required) {
            RequiredFieldEffect()
            requiredLabel(field.caption)
        } else {
            field.caption
        }
    }
    return when (field.type) {
        UserfieldType.CHECKBOX -> rowItem { index, count ->
            SegmentedSwitchItem(
                headline = caption(),
                supporting = userfieldErrorText(error),
                checked = input.checked,
                onCheckedChange = { input.checked = it },
                index = index,
                count = count,
            )
        }

        UserfieldType.PRESET_LIST -> fieldItem {
            DropdownItem(
                label = field.caption,
                required = required,
                options = field.options.mapIndexed { optionIndex, option ->
                    DropdownOption(optionIndex, option)
                },
                selectedId = field.options.indexOf(input.selectedOption).takeIf { it >= 0 },
                onSelectedIdChange = { id -> input.selectedOption = id?.let { field.options[it] } },
                onUnmatchedChange = { input.isUnmatched = it },
                error = userfieldErrorText(error),
                optional = true,
            )
        }

        UserfieldType.PRESET_CHECKLIST -> rowItem { index, count ->
            ChecklistItem(input, caption(), userfieldErrorText(error), index, count)
        }

        // Grocy's two inputs below one caption, the error below the link
        UserfieldType.LINK_WITH_TITLE -> connectedFields(
            fieldItem {
                RoundedTextField(
                    state = input.title,
                    modifier = Modifier.fillMaxWidth(),
                    label = { FieldLabel(field.caption, required) },
                    placeholder = { Text(stringResource(Res.string.product_userfield_title)) },
                )
            },
            fieldItem {
                val errorText = userfieldErrorText(error)
                RoundedTextField(
                    state = input.link,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.product_userfield_link)) },
                    supportingText = errorText?.let { { Text(it) } },
                    isError = errorText != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        autoCorrectEnabled = false,
                    ),
                )
            },
        ) ?: error("Two fields connect")

        UserfieldType.FILE, UserfieldType.IMAGE -> rowItem { index, count ->
            if (input.filesEditable) {
                UserfieldFileItem(input, caption(), userfieldErrorText(error), index, count)
            } else {
                SegmentedContainer(index, count) {
                    SegmentedTexts(
                        headline = caption(),
                        supporting = stringResource(Res.string.product_userfield_file),
                    )
                }
            }
        }

        UserfieldType.DATE, UserfieldType.DATETIME -> fieldItem {
            DateTextItem(
                state = input.text,
                label = field.caption,
                required = required,
                withTime = field.type == UserfieldType.DATETIME,
                error = userfieldErrorText(error),
                autoFocus = autoFocus,
                isLastField = isLastField,
            )
        }

        else -> fieldItem {
            TextItem(
                state = input.text,
                label = field.caption,
                required = required,
                error = userfieldErrorText(error),
                keyboardType = when (field.type) {
                    UserfieldType.NUMBER_INTEGRAL -> KeyboardType.Number
                    UserfieldType.NUMBER_DECIMAL, UserfieldType.NUMBER_CURRENCY ->
                        KeyboardType.Decimal
                    UserfieldType.LINK -> KeyboardType.Uri
                    else -> KeyboardType.Text
                },
                multiLine = field.type == UserfieldType.TEXT_MULTI_LINE,
                autoFocus = autoFocus,
                isLastField = isLastField,
                stepper = if (field.type in NumberTypes) NumberStepper() else null,
            )
        }
    }
}

@Composable
private fun userfieldErrorText(error: UserfieldError?): String? = when (error) {
    null -> null
    UserfieldError.REQUIRED -> stringResource(Res.string.product_userfield_required)
    UserfieldError.INVALID_NUMBER -> stringResource(Res.string.data_number_invalid, "0", "4")
    UserfieldError.INVALID_DATE -> stringResource(Res.string.data_date_invalid)
    UserfieldError.INVALID_DATETIME -> stringResource(Res.string.data_datetime_invalid)
}

/** Grocy's checklist of a userfield, a chip for each of its options. */
@Composable
private fun ChecklistItem(
    input: UserfieldInput,
    caption: String,
    errorText: String?,
    index: Int,
    count: Int,
) {
    val haptic = LocalHapticFeedback.current
    SegmentedContainer(index = index, count = count) {
        SegmentedTexts(headline = caption, supporting = errorText)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            input.userfield.options.forEach { option ->
                val selected = option in input.checklist
                FilterChip(
                    selected = selected,
                    shapes = filterChipShapes(),
                    modifier = Modifier.clickCursor(),
                    onClick = {
                        haptic.confirm()
                        input.checklist = if (selected) {
                            input.checklist - option
                        } else {
                            input.checklist + option
                        }
                    },
                    label = { Text(option) },
                    elevation = filterChipElevation(),
                    leadingIcon = if (selected) {
                        { ChipIcon(Res.drawable.ic_rounded_check) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

// Grocy's number pickers, with their minus and plus buttons
private val NumberTypes = setOf(
    UserfieldType.NUMBER_INTEGRAL,
    UserfieldType.NUMBER_DECIMAL,
    UserfieldType.NUMBER_CURRENCY,
)

/**
 * A file or picture userfield: tapping chooses one (a picture through the photo picker), one
 * dragged onto it is taken alike, its menu deletes it; [savingFiles] uploads it on save.
 */
@Composable
private fun UserfieldFileItem(
    input: UserfieldInput,
    caption: String,
    errorText: String?,
    index: Int,
    count: Int,
) {
    val haptic = LocalHapticFeedback.current
    val isImage = input.userfield.type == UserfieldType.IMAGE
    val choose = { fileName: String, bytes: ByteArray ->
        input.fileChange = UserfieldFileChange.Replace(newUserfieldFile(fileName), bytes)
    }
    val pickFile = rememberFilePicker(mimeType = ANY_FILE) { choose(it.fileName, it.bytes) }
    val pickImage = rememberImagePicker { choose(it.fileName, it.bytes) }
    val dropState = rememberDropTargetState()
    val dropMessage = dropState.message(
        if (isImage) Res.string.drop_picture_here else Res.string.drop_file_here,
    )
    val change = input.fileChange
    val file = input.file
    val text = when {
        file != null -> file.name
        change == UserfieldFileChange.Delete -> stringResource(
            if (isImage) {
                Res.string.product_picture_will_delete
            } else {
                Res.string.equipment_manual_will_delete
            },
        )
        else -> stringResource(
            if (isImage) Res.string.product_picture_none else Res.string.equipment_manual_none,
        )
    }
    val contextMenu = rememberContextMenuState()
    val dropTarget = if (isImage) {
        Modifier.imageDropTarget(dropState) { choose(it.fileName, it.bytes) }
    } else {
        Modifier.fileDropTarget(ANY_FILE, dropState) { choose(it.fileName, it.bytes) }
    }

    SegmentedListItem(
        onClick = {
            haptic.confirm()
            if (isImage) pickImage() else pickFile()
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickCursor()
            .contextMenu(contextMenu, file != null)
            .dropHighlight(dropState, SegmentedListDefaults.contentShape(index, count))
            .then(dropTarget),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painterResource(
                        if (isImage) {
                            Res.drawable.ic_rounded_image
                        } else {
                            Res.drawable.ic_rounded_description
                        },
                    ),
                    contentDescription = null,
                )
            }
        },
        overlineContent = { Text(caption) },
        supportingContent = {
            Text(
                text = dropMessage ?: errorText ?: text,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        trailingContent = if (file != null) {
            {
                ListItemOverflowMenu(
                    groups = listOf(
                        listOf(
                            AppBarMenuItem(stringResource(Res.string.action_delete)) {
                                // A file only chosen yet leaves what is stored as it was
                                input.fileChange = if (change is UserfieldFileChange.Replace) {
                                    null
                                } else {
                                    UserfieldFileChange.Delete
                                }
                            },
                        ),
                    ),
                    contextMenu = contextMenu,
                )
            }
        } else {
            null
        },
    ) {
        Text(
            stringResource(
                if (isImage) {
                    Res.string.product_picture_choose
                } else {
                    Res.string.userfield_choose_file
                },
            ),
        )
    }
}

private const val ANY_FILE = "*/*"

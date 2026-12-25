package com.patrickzedler.grocy.feature.masterdata.impl.conversion

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.input.KeyboardType
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.SegmentedGroup
import com.patrickzedler.grocy.core.forms.DropdownItem
import com.patrickzedler.grocy.core.forms.FieldRowDefaults
import com.patrickzedler.grocy.core.forms.FormDialog
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.UserfieldItems
import com.patrickzedler.grocy.core.forms.fieldErrorText
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.fieldRow
import com.patrickzedler.grocy.core.forms.saveMessage
import com.patrickzedler.grocy.core.model.text.parseNumberInput
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.conversion_create
import com.patrickzedler.grocy.core.resources.conversion_default_for
import com.patrickzedler.grocy.core.resources.conversion_edit
import com.patrickzedler.grocy.core.resources.conversion_factor
import com.patrickzedler.grocy.core.resources.conversion_from
import com.patrickzedler.grocy.core.resources.conversion_means
import com.patrickzedler.grocy.core.resources.conversion_not_equal
import com.patrickzedler.grocy.core.resources.conversion_override_for
import com.patrickzedler.grocy.core.resources.conversion_qu_required
import com.patrickzedler.grocy.core.resources.conversion_to
import com.patrickzedler.grocy.core.resources.product_userfields
import org.jetbrains.compose.resources.stringResource

/** Grocy's form of a product's conversion override or a unit's default conversion. */
@Composable
internal fun ConversionDialog(
    state: ConversionDialogState,
    onSave: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val options = state.units.map { DropdownOption(it.id, it.name) }
    val from = state.units.firstOrNull { it.id == state.fromQuId }
    val to = state.units.firstOrNull { it.id == state.toQuId }
    val factor = parseNumberInput(state.factor.text.toString())?.takeIf { it > 0 }

    FormDialog(
        title = stringResource(
            if (state.isNew) Res.string.conversion_create else Res.string.conversion_edit,
        ),
        subtitle = stringResource(
            if (state.isProductOverride) {
                Res.string.conversion_override_for
            } else {
                Res.string.conversion_default_for
            },
            state.ownerName,
        ),
        isSaving = state.isSaving,
        error = state.error?.saveMessage(),
        onSave = onSave,
        onDismissRequest = onDismissRequest,
    ) {
        SegmentedGroup {
            GroupItems(
                // Both units of the conversion, side by side in wide windows, else connected
                fieldRow(
                    fieldItem {
                        DropdownItem(
                            label = stringResource(Res.string.conversion_from),
                            required = true,
                            options = options,
                            selectedId = state.fromQuId,
                            onSelectedIdChange = { state.fromQuId = it },
                            onUnmatchedChange = { state.isFromUnmatched = it },
                            error = state.errors[ConversionField.FROM]?.let { errorText(it, null) },
                            enabled = !state.isFromFixed,
                        )
                    },
                    fieldItem {
                        DropdownItem(
                            label = stringResource(Res.string.conversion_to),
                            required = true,
                            options = options,
                            selectedId = state.toQuId,
                            onSelectedIdChange = { state.toQuId = it },
                            onUnmatchedChange = { state.isToUnmatched = it },
                            error = state.errors[ConversionField.TO]?.let {
                                errorText(it, from?.name)
                            },
                        )
                    },
                    minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
                    connected = true,
                ),
                fieldItem {
                    TextItem(
                        state = state.factor,
                        // The units come first; with both chosen only the factor is left to type
                        autoFocus = state.fromQuId != null && state.toQuId != null,
                        isLastField = state.userfields.isEmpty(),
                        label = stringResource(Res.string.conversion_factor),
                        required = true,
                        error = state.errors[ConversionField.FACTOR]?.let { errorText(it, null) },
                        // Grocy explains the factor both ways once both units are chosen
                        hint = if (
                            from != null && to != null && factor != null && from.id != to.id
                        ) {
                            val separator = platformDecimalSeparator()
                            val language = LocalLocale.current.toLanguageTag()
                            listOf(false, true).map { inverse ->
                                val meaning = conversionMeaning(
                                    from, to, factor, state.decimals, separator, language, inverse,
                                )
                                stringResource(
                                    Res.string.conversion_means,
                                    meaning.from,
                                    meaning.amount,
                                    meaning.to,
                                )
                            }.joinToString("\n")
                        } else {
                            null
                        },
                        keyboardType = KeyboardType.Decimal,
                        stepper = NumberStepper.Positive,
                    )
                },
            )
        }
        if (state.userfields.isNotEmpty()) {
            SegmentedGroup(title = stringResource(Res.string.product_userfields)) {
                UserfieldItems(
                    userfields = state.userfields,
                    errors = state.userfieldErrors,
                )
            }
        }
    }
}

@Composable
private fun errorText(error: ConversionError, fromName: String?): String? = when (error) {
    ConversionError.Required -> stringResource(Res.string.conversion_qu_required)
    ConversionError.SameUnit -> stringResource(Res.string.conversion_not_equal, fromName.orEmpty())
    is ConversionError.Number -> fieldErrorText(error.error)
}

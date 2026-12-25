package com.patrickzedler.grocy.feature.masterdata.impl.objects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.data_amount
import com.patrickzedler.grocy.core.resources.quantity_unit_plural_result
import com.patrickzedler.grocy.core.resources.quantity_unit_plural_testing
import org.jetbrains.compose.resources.stringResource

/**
 * Grocy's "Quantity unit plural form testing" of the unit in the form: the amount, focused, and
 * the unit's name for it, which follows every change. Unlike Grocy it tests the forms as typed,
 * so nothing is saved first.
 */
@Composable
internal fun PluralTestDialog(
    amount: TextFieldState,
    result: String?,
    onDismissRequest: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        PluralTestContent(
            amount = amount,
            result = result,
            onCloseClick = {
                haptic.confirm()
                onDismissRequest()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PluralTestContent(
    amount: TextFieldState,
    result: String?,
    onCloseClick: () -> Unit,
) {
    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.quantity_unit_plural_testing)) },
        confirmButton = {
            TextButton(
                onClick = onCloseClick,
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.action_close))
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.GroupSpacing),
        ) {
            GroupItems(
                fieldItem {
                    TextItem(
                        state = amount,
                        label = stringResource(Res.string.data_amount),
                        keyboardType = KeyboardType.Decimal,
                        stepper = NumberStepper(min = 0.0),
                        // The dialog's only input, like Grocy's page
                        autoFocus = true,
                        isLastField = true,
                    )
                },
            )
            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                colors = SegmentedListDefaults.colors(),
                overlineContent = { Text(stringResource(Res.string.quantity_unit_plural_result)) },
                content = {
                    Text(
                        text = result.orEmpty(),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
            )
        }
    }
}

package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.Preview
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.model.masterdata.nameFor
import com.patrickzedler.grocy.core.model.text.parseNumberInput
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.shopping_list_duplicate_add
import com.patrickzedler.grocy.core.resources.shopping_list_duplicate_message
import com.patrickzedler.grocy.core.resources.shopping_list_duplicate_separate
import com.patrickzedler.grocy.core.resources.shopping_list_duplicate_title
import org.jetbrains.compose.resources.stringResource

/**
 * Asks whether a new item of a product that is on the list already adds to it or stands on its
 * own. Two buttons are enough, tapping outside goes back to the form (`docs/design.md`).
 */
@Composable
internal fun DuplicateListItemDialog(
    duplicate: DuplicateListItem,
    onAddAmount: () -> Unit,
    onAddSeparately: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        DuplicateListItemDialogContent(
            duplicate = duplicate,
            onAddAmountClick = {
                haptic.confirm()
                onAddAmount()
            },
            onAddSeparatelyClick = {
                haptic.confirm()
                onAddSeparately()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DuplicateListItemDialogContent(
    duplicate: DuplicateListItem,
    onAddAmountClick: () -> Unit = {},
    onAddSeparatelyClick: () -> Unit = {},
) {
    val language = LocalLocale.current.toLanguageTag()
    val unit = duplicate.unit?.unit?.nameFor(parseNumberInput(duplicate.amount) ?: 0.0, language)

    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.shopping_list_duplicate_title)) },
        confirmButton = {
            TextButton(
                onClick = onAddAmountClick,
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.shopping_list_duplicate_add))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onAddSeparatelyClick,
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.shopping_list_duplicate_separate))
            }
        },
    ) {
        Text(
            text = stringResource(
                Res.string.shopping_list_duplicate_message,
                duplicate.productName,
                listOfNotNull(duplicate.amount, unit).joinToString(" "),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview
@Composable
private fun DuplicateListItemDialogPreview() {
    GrocyTheme {
        DuplicateListItemDialogContent(DuplicateListItem("Butter", "2", unit = null))
    }
}

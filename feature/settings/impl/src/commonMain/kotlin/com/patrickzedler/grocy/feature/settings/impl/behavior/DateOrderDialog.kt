package com.patrickzedler.grocy.feature.settings.impl.behavior

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.model.DateInputOrder
import com.patrickzedler.grocy.core.model.text.languageDateOrder
import com.patrickzedler.grocy.core.model.text.typedDatePattern
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.behavior_date_order
import com.patrickzedler.grocy.core.resources.behavior_date_order_automatic
import com.patrickzedler.grocy.feature.settings.impl.ChoiceDialog
import com.patrickzedler.grocy.feature.settings.impl.ChoiceDialogContent
import org.jetbrains.compose.resources.stringResource

/** The order of typed dates as a single choice. */
@Composable
internal fun DateOrderDialog(
    selected: DateInputOrder,
    onSelect: (DateInputOrder) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ChoiceDialog(
        title = stringResource(Res.string.behavior_date_order),
        options = DateInputOrder.entries,
        selected = selected,
        label = { dateOrderText(it) },
        onSelect = onSelect,
        onDismissRequest = onDismissRequest,
    )
}

/**
 * The typed pattern of [order], e.g. "DD.MM.YYYY", the automatic one with the language's: also
 * the supporting text of the item that opens the dialog.
 */
@Composable
internal fun dateOrderText(order: DateInputOrder): String {
    val languagePattern = remember { typedDatePattern(languageDateOrder(), withTime = false) }
    val automatic = stringResource(Res.string.behavior_date_order_automatic, languagePattern)
    return order.fixed?.let { typedDatePattern(it, withTime = false) } ?: automatic
}

@Preview
@Composable
private fun DateOrderPreview() {
    GrocyTheme {
        ChoiceDialogContent(
            title = stringResource(Res.string.behavior_date_order),
            options = DateInputOrder.entries,
            selected = DateInputOrder.AUTOMATIC,
            label = { dateOrderText(it) },
            description = { null },
            onSelect = {},
            onCloseClick = {},
        )
    }
}

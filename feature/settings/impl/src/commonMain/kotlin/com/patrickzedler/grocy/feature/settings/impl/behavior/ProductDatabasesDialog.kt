package com.patrickzedler.grocy.feature.settings.impl.behavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedGroup
import com.patrickzedler.grocy.core.design.component.SegmentedHint
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.model.ProductFactsSource
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.behavior_brand_in_name
import com.patrickzedler.grocy.core.resources.behavior_brand_in_name_hint
import com.patrickzedler.grocy.core.resources.behavior_product_databases
import com.patrickzedler.grocy.core.resources.behavior_product_databases_hint
import com.patrickzedler.grocy.core.resources.behavior_source_beauty
import com.patrickzedler.grocy.core.resources.behavior_source_food
import com.patrickzedler.grocy.core.resources.behavior_source_pet_food
import com.patrickzedler.grocy.core.resources.behavior_source_products
import com.patrickzedler.grocy.core.resources.data_none
import org.jetbrains.compose.resources.stringResource

/**
 * The open product databases, each off until the user turns it on because barcodes then leave
 * the device, and the brand in the names they fill in. Every switch counts at once, the dialog
 * only closes.
 */
@Composable
internal fun ProductDatabasesDialog(
    sources: Set<ProductFactsSource>,
    brandInProductName: Boolean,
    onSourceChange: (ProductFactsSource, Boolean) -> Unit,
    onBrandInNameChange: (Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ProductDatabasesContent(
            sources = sources,
            brandInProductName = brandInProductName,
            onSourceChange = onSourceChange,
            onBrandInNameChange = onBrandInNameChange,
            onCloseClick = onDismissRequest,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProductDatabasesContent(
    sources: Set<ProductFactsSource>,
    brandInProductName: Boolean,
    onSourceChange: (ProductFactsSource, Boolean) -> Unit,
    onBrandInNameChange: (Boolean) -> Unit,
    onCloseClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.behavior_product_databases)) },
        confirmButton = {
            TextButton(
                onClick = {
                    haptic.confirm()
                    onCloseClick()
                },
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.action_close))
            }
        },
    ) {
        val all = ProductFactsSource.entries
        val count = all.size + 1
        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.GroupSpacing)) {
            SegmentedHint(stringResource(Res.string.behavior_product_databases_hint))
            SegmentedGroup {
                all.forEachIndexed { index, source ->
                    SegmentedSwitchItem(
                        headline = source.title,
                        supporting = stringResource(source.description),
                        checked = source in sources,
                        onCheckedChange = { onSourceChange(source, it) },
                        index = index,
                        count = count,
                    )
                }
                // Only what a database filled in gets the brand, so it waits for one
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.behavior_brand_in_name),
                    supporting = stringResource(Res.string.behavior_brand_in_name_hint),
                    checked = brandInProductName,
                    onCheckedChange = onBrandInNameChange,
                    index = count - 1,
                    count = count,
                    enabled = sources.isNotEmpty(),
                )
            }
        }
    }
}

/**
 * The databases turned on, in their order, e.g. "Open Food Facts, Open Pet Food Facts", or
 * "None": the supporting text of the item that opens the dialog.
 */
@Composable
internal fun productDatabasesText(sources: Set<ProductFactsSource>): String =
    sourceTitles(sources) ?: stringResource(Res.string.data_none)

/** The titles of the [sources] in their order, null for none. */
internal fun sourceTitles(sources: Set<ProductFactsSource>): String? =
    ProductFactsSource.entries.filter { it in sources }
        .takeIf { it.isNotEmpty() }
        ?.joinToString { it.title }

private val ProductFactsSource.description
    get() = when (this) {
        ProductFactsSource.FOOD -> Res.string.behavior_source_food
        ProductFactsSource.BEAUTY -> Res.string.behavior_source_beauty
        ProductFactsSource.PET_FOOD -> Res.string.behavior_source_pet_food
        ProductFactsSource.PRODUCTS -> Res.string.behavior_source_products
    }

@Preview
@Composable
private fun ProductDatabasesPreview() {
    GrocyTheme {
        ProductDatabasesContent(
            sources = setOf(ProductFactsSource.FOOD),
            brandInProductName = false,
            onSourceChange = { _, _ -> },
            onBrandInNameChange = {},
            onCloseClick = {},
        )
    }
}

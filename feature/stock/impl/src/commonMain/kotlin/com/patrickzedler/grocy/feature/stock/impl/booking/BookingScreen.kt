package com.patrickzedler.grocy.feature.stock.impl.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.design.component.AppBarMenuItem
import com.patrickzedler.grocy.core.design.component.ConnectedButtonGroup
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.FloatingToolbarIconButton
import com.patrickzedler.grocy.core.design.component.FloatingToolbarWithFab
import com.patrickzedler.grocy.core.design.component.FocusRequestEffect
import com.patrickzedler.grocy.core.design.component.FormTextFieldDefaults
import com.patrickzedler.grocy.core.design.component.HandedOverSnackbar
import com.patrickzedler.grocy.core.design.component.HandedOverSnackbarEffect
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.LocalFormFocus
import com.patrickzedler.grocy.core.design.component.LocalSnackbarHandover
import com.patrickzedler.grocy.core.design.component.NavigateBackButton
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListScreen
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.StatusColors
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.rememberFormFocus
import com.patrickzedler.grocy.core.design.component.rememberStatusColors
import com.patrickzedler.grocy.core.design.component.requiredFieldsNote
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.forms.ChangeError
import com.patrickzedler.grocy.core.forms.DateTextItem
import com.patrickzedler.grocy.core.forms.DropdownItem
import com.patrickzedler.grocy.core.forms.ExternalLookupResult
import com.patrickzedler.grocy.core.forms.FieldChip
import com.patrickzedler.grocy.core.forms.FieldChipView
import com.patrickzedler.grocy.core.forms.FieldRowDefaults
import com.patrickzedler.grocy.core.forms.FormFocusTarget
import com.patrickzedler.grocy.core.forms.GroupItem
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.KeyboardPass
import com.patrickzedler.grocy.core.forms.ProductFormRequest
import com.patrickzedler.grocy.core.forms.ScannerBackHandler
import com.patrickzedler.grocy.core.forms.ScannerToggleButton
import com.patrickzedler.grocy.core.forms.StockLabelItem
import com.patrickzedler.grocy.core.forms.TextItem
import com.patrickzedler.grocy.core.forms.UnknownProductDialog
import com.patrickzedler.grocy.core.forms.UserfieldItems
import com.patrickzedler.grocy.core.forms.actionMessage
import com.patrickzedler.grocy.core.forms.connectedFields
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.fieldRow
import com.patrickzedler.grocy.core.forms.labelled
import com.patrickzedler.grocy.core.forms.rememberKeyboardPass
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.StockLabelType
import com.patrickzedler.grocy.core.model.masterdata.nameFor
import com.patrickzedler.grocy.core.model.stock.BookingKind
import com.patrickzedler.grocy.core.model.stock.DueStatus
import com.patrickzedler.grocy.core.model.stock.StockEntry
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.model.text.formatCurrency
import com.patrickzedler.grocy.core.model.text.formatDate
import com.patrickzedler.grocy.core.model.text.formatDecimal
import com.patrickzedler.grocy.core.model.text.formatRelativeTime
import com.patrickzedler.grocy.core.model.text.parseNumberInput
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.model.text.timeSpanBetween
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.productcard.LabelPrintEffect
import com.patrickzedler.grocy.core.productcard.ProductOverviewHost
import com.patrickzedler.grocy.core.productcard.StockPageActions
import com.patrickzedler.grocy.core.productcard.title
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_scroll_to_top
import com.patrickzedler.grocy.core.resources.action_undo
import com.patrickzedler.grocy.core.resources.booking_add_barcode_hint
import com.patrickzedler.grocy.core.resources.booking_amount_not_equal
import com.patrickzedler.grocy.core.resources.booking_applies_to_added
import com.patrickzedler.grocy.core.resources.booking_consumed
import com.patrickzedler.grocy.core.resources.booking_date_before_today
import com.patrickzedler.grocy.core.resources.booking_due_date_required
import com.patrickzedler.grocy.core.resources.booking_due_earlier
import com.patrickzedler.grocy.core.resources.booking_entry
import com.patrickzedler.grocy.core.resources.booking_entry_required
import com.patrickzedler.grocy.core.resources.booking_exact_amount
import com.patrickzedler.grocy.core.resources.booking_external_lookup_nothing_found
import com.patrickzedler.grocy.core.resources.booking_from_location
import com.patrickzedler.grocy.core.resources.booking_frozen
import com.patrickzedler.grocy.core.resources.booking_inventoried
import com.patrickzedler.grocy.core.resources.booking_inventory_adds
import com.patrickzedler.grocy.core.resources.booking_inventory_removes
import com.patrickzedler.grocy.core.resources.booking_label
import com.patrickzedler.grocy.core.resources.booking_location_required
import com.patrickzedler.grocy.core.resources.booking_mark_as_opened
import com.patrickzedler.grocy.core.resources.booking_moved_to
import com.patrickzedler.grocy.core.resources.booking_new_amount
import com.patrickzedler.grocy.core.resources.booking_no_stock_at_location
import com.patrickzedler.grocy.core.resources.booking_not_in_stock
import com.patrickzedler.grocy.core.resources.booking_not_opened
import com.patrickzedler.grocy.core.resources.booking_opened
import com.patrickzedler.grocy.core.resources.booking_price_means
import com.patrickzedler.grocy.core.resources.booking_product_required
import com.patrickzedler.grocy.core.resources.booking_purchased
import com.patrickzedler.grocy.core.resources.booking_purchased_date_required
import com.patrickzedler.grocy.core.resources.booking_recipe
import com.patrickzedler.grocy.core.resources.booking_recipe_hint
import com.patrickzedler.grocy.core.resources.booking_scan_mode
import com.patrickzedler.grocy.core.resources.booking_scan_mode_hint
import com.patrickzedler.grocy.core.resources.booking_scan_mode_incomplete
import com.patrickzedler.grocy.core.resources.booking_shopping_list_hint
import com.patrickzedler.grocy.core.resources.booking_should_not_be_frozen
import com.patrickzedler.grocy.core.resources.booking_stock_amount
import com.patrickzedler.grocy.core.resources.booking_tare_info
import com.patrickzedler.grocy.core.resources.booking_thawed
import com.patrickzedler.grocy.core.resources.booking_to_location
import com.patrickzedler.grocy.core.resources.booking_total_price
import com.patrickzedler.grocy.core.resources.booking_transferred
import com.patrickzedler.grocy.core.resources.booking_undone
import com.patrickzedler.grocy.core.resources.booking_unit_price
import com.patrickzedler.grocy.core.resources.booking_unit_required
import com.patrickzedler.grocy.core.resources.booking_use_specific_entry
import com.patrickzedler.grocy.core.resources.booking_use_specific_entry_hint
import com.patrickzedler.grocy.core.resources.data_amount
import com.patrickzedler.grocy.core.resources.data_date_invalid
import com.patrickzedler.grocy.core.resources.data_due_date
import com.patrickzedler.grocy.core.resources.data_load_failed
import com.patrickzedler.grocy.core.resources.data_location
import com.patrickzedler.grocy.core.resources.data_never_overdue
import com.patrickzedler.grocy.core.resources.data_note
import com.patrickzedler.grocy.core.resources.data_number_invalid
import com.patrickzedler.grocy.core.resources.data_number_range_invalid
import com.patrickzedler.grocy.core.resources.data_offline
import com.patrickzedler.grocy.core.resources.data_price
import com.patrickzedler.grocy.core.resources.data_product
import com.patrickzedler.grocy.core.resources.data_purchased_date
import com.patrickzedler.grocy.core.resources.data_quantity_unit
import com.patrickzedler.grocy.core.resources.data_store
import com.patrickzedler.grocy.core.resources.data_this_equals
import com.patrickzedler.grocy.core.resources.grocycode_stock_entry
import com.patrickzedler.grocy.core.resources.ic_rounded_box
import com.patrickzedler.grocy.core.resources.ic_rounded_check
import com.patrickzedler.grocy.core.resources.ic_rounded_event
import com.patrickzedler.grocy.core.resources.ic_rounded_functions
import com.patrickzedler.grocy.core.resources.ic_rounded_info
import com.patrickzedler.grocy.core.resources.ic_rounded_inventory_2
import com.patrickzedler.grocy.core.resources.ic_rounded_shopping_cart
import com.patrickzedler.grocy.core.resources.ic_rounded_vertical_align_top
import com.patrickzedler.grocy.core.resources.product_overview
import com.patrickzedler.grocy.core.resources.product_overview_opened
import com.patrickzedler.grocy.core.resources.product_overview_stock_amount
import com.patrickzedler.grocy.core.resources.product_overview_with_sub_products
import com.patrickzedler.grocy.core.resources.product_picker_workflow_hint
import com.patrickzedler.grocy.core.resources.product_userfields
import com.patrickzedler.grocy.core.resources.shopping_list_add_to_stock
import com.patrickzedler.grocy.core.resources.shopping_list_adding_item
import com.patrickzedler.grocy.core.resources.shopping_list_skip
import com.patrickzedler.grocy.core.resources.stock_booking_failed
import com.patrickzedler.grocy.core.resources.stock_entry_due_soon
import com.patrickzedler.grocy.core.resources.stock_entry_expired
import com.patrickzedler.grocy.core.resources.stock_entry_opened
import com.patrickzedler.grocy.core.resources.stock_entry_overdue
import com.patrickzedler.grocy.core.resources.stock_entry_spoiled
import com.patrickzedler.grocy.core.resources.stock_overview_default_location
import com.patrickzedler.grocy.core.resources.stock_overview_next_due_date
import com.patrickzedler.grocy.core.scanner.BarcodeScanner
import com.patrickzedler.grocy.core.scanner.ExternalScanEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * One of Grocy's stock pages: the form in Grocy's field order as segmented groups, the product
 * chosen by name, barcode or grocycode (typed or scanned), the booking as FAB and its message
 * with "Undo" as snackbar. [actions] show the chosen product's overview like Grocy's card.
 * [pane] while it shows beside the start screen or the shopping list, without back button
 * unless it lies on the page it came from ([hasBackButton]). [onSkip] is Grocy's "Skip"
 * of "Add all list items to stock": the item stays on the list, the next one's purchase opens.
 */
@Composable
internal fun BookingScreen(
    viewModel: BookingViewModel,
    actions: StockPageActions,
    menuItems: List<AppBarMenuItem>,
    onBackClick: () -> Unit,
    onOpenProduct: (ProductFormRequest) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
    hasBackButton: Boolean = pane == null,
    onSkip: (() -> Unit)? = null,
) {
    val options by viewModel.options.collectAsStateWithLifecycle()
    val form = viewModel.form
    val kind = viewModel.kind
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val currentOptions = options
    val formFocus = rememberFormFocus(listState, saveLabel = stringResource(kind.title)) {
        viewModel.book() || !form.hasInvalidFields
    }
    // The next object starts at the top, also after booking from the end of a long form
    val startsOver = viewModel.scanner.isOpen ||
        viewModel.scanner.focusTarget == FormFocusTarget.CODE_FIELD
    LaunchedEffect(startsOver) {
        if (startsOver && listState.canScrollBackward) listState.animateScrollToItem(0)
    }

    BookingEvents(viewModel, snackbarHostState, onOpenProduct, onDone)
    LabelPrintEffect(actions.labels, snackbarHostState)
    BookingUnknownProductDialog(viewModel, currentOptions, onOpenProduct)

    CompositionLocalProvider(LocalFormFocus provides formFocus) {
        SegmentedListScreen(
            title = stringResource(kind.title),
            modifier = modifier,
            // Beside the start screen it needs no back button of its own
            navigationIcon = { if (hasBackButton) NavigateBackButton(onClick = onBackClick) },
            menuItems = menuItems,
            pane = pane,
            listState = listState,
            snackbarHostState = snackbarHostState,
            floatingToolbar = { scrollBehavior, toolbarModifier ->
                FloatingToolbarWithFab(
                    scrollBehavior = scrollBehavior,
                    modifier = toolbarModifier,
                    fabPainter = painterResource(Res.drawable.ic_rounded_check),
                    fabDescription = stringResource(kind.title),
                    onFabClick = formFocus::submit,
                ) {
                    if (kind == BookingKind.CONSUME && currentOptions != null &&
                        currentOptions.config.stockProductOpenedTracking
                    ) {
                        FloatingToolbarIconButton(
                            painter = painterResource(Res.drawable.ic_rounded_box),
                            contentDescription = stringResource(Res.string.booking_mark_as_opened),
                            onClick = { viewModel.markAsOpened() },
                            enabled = viewModel.canOpen(currentOptions),
                        )
                    }
                    // Grocy's product card, once a product is chosen
                    val product = form.product
                    FloatingToolbarIconButton(
                        painter = painterResource(Res.drawable.ic_rounded_info),
                        contentDescription = stringResource(Res.string.product_overview),
                        onClick = { product?.let { actions.overview.show(it.id) } },
                        enabled = product != null,
                    )
                    FloatingToolbarIconButton(
                        painter = painterResource(Res.drawable.ic_rounded_vertical_align_top),
                        contentDescription = stringResource(Res.string.action_scroll_to_top),
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        enabled = listState.canScrollBackward,
                    )
                }
            },
        ) {
            if (currentOptions == null) return@SegmentedListScreen
            requiredFieldsNote(formFocus)
            bookingForm(viewModel = viewModel, options = currentOptions, onSkip = onSkip)
        }

    }
    ProductOverviewHost(
        overview = actions.overview,
        shoppingList = actions.shoppingList,
        labels = actions.labels,
        snackbarHostState = snackbarHostState,
        links = actions.links,
        nameOf = { id -> currentOptions?.products?.firstOrNull { it.id == id }?.name.orEmpty() },
    )
}

/** Grocy's "Create or assign product" of the page's product field. */
@Composable
private fun BookingUnknownProductDialog(
    viewModel: BookingViewModel,
    options: BookingOptions?,
    onOpenProduct: (ProductFormRequest) -> Unit,
) {
    UnknownProductDialog(
        flow = viewModel.unknownProduct,
        products = options?.products.orEmpty(),
        lookupPlugin = options?.config?.barcodeLookupPlugin,
        onOpenProduct = onOpenProduct,
        onBarcodeAssigned = viewModel::onBarcodeAssigned,
        onScanAgain = viewModel::scanAgain,
        onLookUp = viewModel::lookUpExternally,
        onDismissRequest = viewModel::dismissUnknownProduct,
    )
}

/**
 * The page's form in Grocy's field order. [onSkip] skips the shopping list item of the purchase.
 */
private fun LazyListScope.bookingForm(
    viewModel: BookingViewModel,
    options: BookingOptions,
    onSkip: (() -> Unit)? = null,
) {
    val kind = viewModel.kind
    val form = viewModel.form
    viewModel.shoppingListItem?.let { item ->
        segmentedGroup(key = "shopping-list-item") { ShoppingListItemHint(item, onSkip) }
    }
    if (kind == BookingKind.PURCHASE || kind == BookingKind.CONSUME) {
        segmentedGroup(key = "scan-mode") {
            SegmentedSwitchItem(
                headline = stringResource(Res.string.booking_scan_mode),
                help = stringResource(Res.string.booking_scan_mode_hint),
                checked = viewModel.isScanMode(options),
                onCheckedChange = viewModel::setScanMode,
                index = 0,
                count = 1,
            )
        }
    }
    segmentedGroup(key = "product") {
        // The keyboard goes from the amount past a chosen unit, it rarely changes. Every item has
        // its key: the stock chips appear after a scan, and the amount, focused by then, would
        // otherwise be composed anew and lose the focus and the keyboard (issue #36)
        val unitPass = rememberKeyboardPass()
        GroupItems(
            productItem(viewModel, options),
            stockItem(viewModel, options),
            exactAmountItem(viewModel),
            fieldRow(
                amountItem(viewModel, options, unitPass),
                unitItem(viewModel, unitPass),
                minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
            ),
        )
    }
    when (kind) {
        BookingKind.CONSUME, BookingKind.TRANSFER -> segmentedGroup(key = "source") {
            GroupItems(
                // A transfer's from and to belong together
                connectedFields(
                    sourceLocationItem(viewModel, options),
                    toLocationItem(viewModel, options),
                ),
                specificEntrySwitchItem(viewModel),
                specificEntryItem(viewModel, options),
                spoiledItem(viewModel),
                recipeItem(viewModel, options),
            )
        }

        BookingKind.PURCHASE, BookingKind.INVENTORY -> {
            val title = Res.string.booking_applies_to_added.takeIf { kind == BookingKind.INVENTORY }
            segmentedGroup(key = "additions", title = title) {
                GroupItems(
                    fieldRow(
                        purchasedDateItem(viewModel, options),
                        dueDateItem(viewModel, options),
                        minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
                    ),
                    neverOverdueItem(viewModel, options),
                    priceItem(viewModel, options),
                    fieldRow(
                        storeItem(viewModel, options),
                        locationItem(viewModel, options),
                        minFieldWidth = FieldRowDefaults.WideMinFieldWidth,
                    ),
                    labelTypeItem(viewModel, options),
                    noteItem(viewModel),
                )
            }
            if (form.userfields.isNotEmpty()) {
                segmentedGroup(key = "userfields", title = Res.string.product_userfields) {
                    UserfieldItems(
                        userfields = form.userfields,
                        errors = form.userfieldErrors,
                    )
                }
            }
        }
    }
}

private fun productItem(
    viewModel: BookingViewModel,
    options: BookingOptions,
): GroupItem = fieldItem(key = "product") {
    val form = viewModel.form
    val scanner = viewModel.scanner
    val context = form.context
    val focusRequester = remember { FocusRequester() }
    FocusRequestEffect(
        scanner.focusTarget == FormFocusTarget.CODE_FIELD,
        focusRequester,
        scanner::onFocusHandled,
    )
    ExternalScanEffect(onScanned = viewModel::onScanned)
    DropdownItem(
        label = stringResource(Res.string.data_product),
        required = true,
        options = viewModel.offeredProducts(options).map { DropdownOption(it.id, it.name) },
        selectedId = form.product?.id,
        onSelectedIdChange = viewModel::selectProduct,
        onChosen = scanner::onChosen,
        onUnmatchedChange = { form.isProductUnmatched = it },
        hint = viewModel.unknownProduct.pendingBarcode
            ?.let { stringResource(Res.string.booking_add_barcode_hint, it) },
        help = stringResource(Res.string.product_picker_workflow_hint),
        error = when {
            viewModel.unknownProduct.isNotOffered ->
                stringResource(Res.string.booking_not_in_stock)
            context is ProductContext.Failed -> stringResource(
                if (context.error == ChangeError.Offline) {
                    Res.string.data_offline
                } else {
                    Res.string.data_load_failed
                },
            )
            form.errors[BookingField.PRODUCT] != null ->
                stringResource(Res.string.booking_product_required)
            else -> null
        },
        focusRequester = focusRequester,
        onSubmitText = viewModel::onTextSubmitted,
        submitsTextOnLeave = true,
        textResetKey = viewModel.unknownProduct.fieldResetKey,
        // The amount takes the focus only with a product, without one typing goes on here
        onKeyboardNext = viewModel::goToAmount,
        onFocusChange = scanner::onFieldFocusChange,
        below = if (scanner.isOpen) {
            {
                ScannerBackHandler(onClose = scanner::onBack)
                BarcodeScanner(
                    onBarcodeScanned = { barcode -> viewModel.onScanned(barcode.value) },
                )
            }
        } else {
            null
        },
        trailingAction = {
            ScannerToggleButton(
                isScannerOpen = scanner.isOpen,
                onClick = scanner::toggle,
            )
        },
    )
}

/**
 * The chosen product's stock to decide by, like Grocy's product card beside its stock pages:
 * chips below the product field like the stock overview's, which leave its hint line to hints
 * and errors. Nothing until the server told the stock.
 */
private fun stockItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    val form = viewModel.form
    val summary = stockSummaryOf(
        context = form.context,
        product = form.product,
        config = options.config,
        dueSoonDays = options.settings.stockDueSoonDays,
        today = todayEpochDay(),
    ) ?: return null
    return fieldItem(key = "stock") {
        val chips = stockChips(summary, form.stockUnit, options)
        Column {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(StockChipGap),
                verticalArrangement = Arrangement.spacedBy(StockChipGap),
            ) {
                chips.forEach { FieldChipView(it) }
            }
            // The room of a field's hint line, the spacing to the field below
            Spacer(Modifier.height(FormTextFieldDefaults.Spacing))
        }
    }
}

/** "5 Pieces (1 opened)", with sub products, and the next due date with how far it is. */
@Composable
private fun stockChips(
    summary: StockSummary,
    unit: QuantityUnit?,
    options: BookingOptions,
): List<FieldChip> {
    val decimals = options.settings.stockDecimalPlacesAmounts
    val language = LocalLocale.current.toLanguageTag()
    val separator = platformDecimalSeparator()
    val colors = rememberStatusColors()
    val today = remember { todayEpochDay() }
    val stockLabel = stringResource(Res.string.product_overview_stock_amount)
    val dueLabel = stringResource(Res.string.stock_overview_next_due_date)
    @Composable
    fun amount(value: Double, opened: Double?): String {
        val text = amountText(value, unit, decimals, language)
        val openedText = opened?.let {
            val number = formatDecimal(it, decimals, separator)
            stringResource(Res.string.product_overview_opened, number)
        }
        return openedText?.let { "$text ($it)" } ?: text
    }
    val own = amount(summary.amount, summary.opened)
    return listOfNotNull(
        FieldChip(own, labelled(stockLabel, own), Res.drawable.ic_rounded_inventory_2),
        summary.aggregated?.let {
            val text = amount(it, summary.aggregatedOpened)
            FieldChip(
                text = text,
                description = stringResource(Res.string.product_overview_with_sub_products, text),
                // Grocy's sigma before the amount including sub products
                icon = Res.drawable.ic_rounded_functions,
            )
        },
        if (summary.neverOverdue) {
            val text = stringResource(Res.string.data_never_overdue)
            FieldChip(text, labelled(dueLabel, text), Res.drawable.ic_rounded_event)
        } else {
            summary.dueDay?.let { day -> dueChip(day, summary.dueStatus, today, colors, dueLabel) }
        },
    )
}

/** The next due date and how far from today, colored by its status like the stock overview's. */
@Composable
private fun dueChip(
    day: Long,
    status: DueStatus?,
    today: Long,
    colors: StatusColors,
    label: String,
): FieldChip {
    val span = timeSpanBetween(today, day)
    val statusText = when (status) {
        DueStatus.DUE_SOON -> stringResource(Res.string.stock_entry_due_soon)
        DueStatus.OVERDUE -> stringResource(Res.string.stock_entry_overdue)
        DueStatus.EXPIRED -> stringResource(Res.string.stock_entry_expired)
        null -> null
    }
    val date = formatDate(day)
    val relative = formatRelativeTime(span)
    return FieldChip(
        // The date to find the package by its print, relative to see how soon (issue #33)
        text = "$date ($relative)",
        description = labelled(
            label,
            listOfNotNull(date, relative, statusText)
                .joinToString(", "),
        ),
        icon = Res.drawable.ic_rounded_event,
        status = when (status) {
            DueStatus.DUE_SOON -> colors.warning
            DueStatus.OVERDUE, DueStatus.EXPIRED -> colors.critical
            null -> null
        },
    )
}

private val StockChipGap = 8.dp

private fun exactAmountItem(viewModel: BookingViewModel): GroupItem? {
    val product = viewModel.form.product
    if (viewModel.kind != BookingKind.CONSUME || product?.enableTareWeightHandling != true) {
        return null
    }
    return rowItem(key = "exact-amount") { index, count ->
        SegmentedSwitchItem(
            headline = stringResource(Res.string.booking_exact_amount),
            checked = viewModel.form.exactAmount,
            onCheckedChange = { viewModel.form.exactAmount = it },
            index = index,
            count = count,
        )
    }
}

private fun amountItem(
    viewModel: BookingViewModel,
    options: BookingOptions,
    unitPass: KeyboardPass,
): GroupItem =
    fieldItem(key = "amount") {
        val form = viewModel.form
        val limits = viewModel.limits(options)
        val language = LocalLocale.current.toLanguageTag()
        val decimals = options.settings.stockDecimalPlacesAmounts
        val separator = platformDecimalSeparator()
        val typed = parseNumberInput(form.amount.text.toString())
        val stockUnit = form.stockUnit
        val focusRequester = remember { FocusRequester() }
        FocusRequestEffect(
            viewModel.scanner.focusTarget == FormFocusTarget.NEXT_FIELD && form.product != null,
            focusRequester,
            viewModel.scanner::onFocusHandled,
        )
        val hint = when {
            form.product?.enableTareWeightHandling == true &&
                !(viewModel.kind == BookingKind.CONSUME && form.exactAmount) ->
                stringResource(Res.string.booking_tare_info)

            viewModel.kind == BookingKind.INVENTORY -> when (
                val change = viewModel.inventoryChange()
            ) {
                is InventoryChange.Added -> stringResource(
                    Res.string.booking_inventory_adds,
                    amountText(change.amount, stockUnit, decimals, language),
                )
                is InventoryChange.Removed -> stringResource(
                    Res.string.booking_inventory_removes,
                    amountText(change.amount, stockUnit, decimals, language),
                )
                else -> null
            }

            typed != null && stockUnit != null && form.unit?.unit?.id != stockUnit.id -> {
                val converted = viewModel.stockAmountOf(typed)
                stringResource(
                    Res.string.data_this_equals,
                    formatDecimal(converted, decimals, separator),
                    stockUnit.nameFor(converted, language),
                )
            }

            else -> null
        }
        TextItem(
            state = form.amount,
            label = stringResource(
                if (viewModel.kind == BookingKind.INVENTORY) {
                    Res.string.booking_new_amount
                } else {
                    Res.string.data_amount
                },
            ),
            required = true,
            hint = hint,
            error = form.errors[BookingField.AMOUNT]?.let { bookingErrorText(it, decimals) },
            enabled = form.product != null,
            keyboardType = KeyboardType.Decimal,
            stepper = NumberStepper(min = limits?.min, max = limits?.max),
            focusRequester = focusRequester,
            isLastField = keyboardEndField(viewModel.kind, options.config) == BookingField.AMOUNT,
            keyboardPass = unitPass,
        )
    }

private fun unitItem(viewModel: BookingViewModel, unitPass: KeyboardPass): GroupItem =
    fieldItem(key = "unit") {
        val form = viewModel.form
        DropdownItem(
            label = stringResource(Res.string.data_quantity_unit),
            required = true,
            options = form.units.map { DropdownOption(it.unit.id, it.unit.name) },
            selectedId = form.quId,
            onSelectedIdChange = viewModel::setUnit,
            onUnmatchedChange = { form.isUnitUnmatched = it },
            error = form.errors[BookingField.UNIT]?.let {
                stringResource(Res.string.booking_unit_required)
            },
            // Tare weight handling weighs in the stock unit, a single unit leaves no choice
            enabled = form.units.size > 1 && form.product?.enableTareWeightHandling != true,
            keyboardPass = unitPass,
        )
    }

private fun sourceLocationItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.config.stockLocationTracking) return null
    return fieldItem {
        val form = viewModel.form
        val product = form.product
        val amounts = (form.context as? ProductContext.Ready)?.locationAmounts.orEmpty()
        val default = product?.let { defaultLocationOf(it, viewModel.kind == BookingKind.CONSUME) }
        val defaultSuffix = stringResource(Res.string.stock_overview_default_location)
        DropdownItem(
            label = stringResource(
                if (viewModel.kind == BookingKind.TRANSFER) {
                    Res.string.booking_from_location
                } else {
                    Res.string.data_location
                },
            ),
            required = true,
            options = amounts.map {
                val name = if (it.locationId == default) {
                    "${it.locationName} ($defaultSuffix)"
                } else {
                    it.locationName
                }
                DropdownOption(it.locationId, name)
            },
            selectedId = form.locationId,
            onSelectedIdChange = viewModel::setLocation,
            onUnmatchedChange = { form.isLocationUnmatched = it },
            error = form.errors[BookingField.LOCATION]?.let {
                stringResource(Res.string.booking_location_required)
            },
            enabled = product != null,
        )
    }
}

private fun toLocationItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (viewModel.kind != BookingKind.TRANSFER) return null
    return fieldItem {
        val form = viewModel.form
        DropdownItem(
            label = stringResource(Res.string.booking_to_location),
            required = true,
            options = options.locations
                .filter { it.active && it.id != form.locationId }
                .map { DropdownOption(it.id, it.name) },
            selectedId = form.toLocationId,
            onSelectedIdChange = { form.toLocationId = it },
            onUnmatchedChange = { form.isLocationUnmatched = it },
            isLastField = true,
            error = form.errors[BookingField.TO_LOCATION]?.let {
                stringResource(Res.string.booking_location_required)
            },
            enabled = form.product != null,
        )
    }
}

private fun specificEntrySwitchItem(viewModel: BookingViewModel): GroupItem =
    rowItem { index, count ->
        SegmentedSwitchItem(
            headline = stringResource(Res.string.booking_use_specific_entry),
            help = stringResource(Res.string.booking_use_specific_entry_hint),
            checked = viewModel.form.useSpecificEntry,
            onCheckedChange = viewModel::setUseSpecificEntry,
            enabled = viewModel.form.context is ProductContext.Ready,
            index = index,
            count = count,
        )
    }

private fun specificEntryItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    val form = viewModel.form
    if (!form.useSpecificEntry) return null
    return fieldItem {
        val ready = form.context as? ProductContext.Ready
        val trackLocations = options.config.stockLocationTracking
        val entries = ready?.entries.orEmpty()
            .filter { !trackLocations || it.locationId == form.locationId }
        DropdownItem(
            label = stringResource(Res.string.grocycode_stock_entry),
            required = true,
            options = entries.map { DropdownOption(it.id, entryText(it, options)) },
            selectedId = entries.firstOrNull { it.stockId == form.stockId }?.id,
            onSelectedIdChange = { id ->
                form.stockId = entries.firstOrNull { it.id == id }?.stockId
            },
            onUnmatchedChange = {},
            error = form.errors[BookingField.STOCK_ENTRY]?.let {
                stringResource(Res.string.booking_entry_required)
            },
        )
    }
}

/** Grocy's text of a stock entry in its consume and transfer choices. */
@Composable
private fun entryText(entry: StockEntry, options: BookingOptions): String {
    val decimals = options.settings.stockDecimalPlacesAmounts
    val never = stringResource(Res.string.data_never_overdue)
    fun date(value: String?): String = when {
        value == null -> ""
        value == StockEntry.NEVER_OVERDUE -> never
        else -> epochDayOf(value)?.let { formatDate(it) } ?: value
    }
    val opened = stringResource(
        if (entry.open) Res.string.stock_entry_opened else Res.string.booking_not_opened,
    )
    return listOfNotNull(
        stringResource(
            Res.string.booking_entry,
            formatDecimal(entry.amount, decimals, platformDecimalSeparator()),
            date(entry.bestBeforeDate),
            date(entry.purchasedDate),
        ),
        opened,
        entry.note,
    ).joinToString("; ")
}

private fun spoiledItem(viewModel: BookingViewModel): GroupItem? {
    if (viewModel.kind != BookingKind.CONSUME) return null
    return rowItem { index, count ->
        SegmentedSwitchItem(
            headline = stringResource(Res.string.stock_entry_spoiled),
            checked = viewModel.form.spoiled,
            onCheckedChange = { viewModel.form.spoiled = it },
            index = index,
            count = count,
        )
    }
}

private fun recipeItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (viewModel.kind != BookingKind.CONSUME || !options.config.recipes) return null
    return fieldItem {
        val form = viewModel.form
        DropdownItem(
            label = stringResource(Res.string.booking_recipe),
            searchable = true,
            options = viewModel.recipes.entries
                .sortedBy { it.value.lowercase() }
                .map { DropdownOption(it.key, it.value) },
            selectedId = form.recipeId,
            onSelectedIdChange = { form.recipeId = it },
            onUnmatchedChange = { form.isRecipeUnmatched = it },
            help = stringResource(Res.string.booking_recipe_hint),
            optional = true,
        )
    }
}

private fun purchasedDateItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.settings.showPurchasedDateOnPurchase) return null
    return fieldItem {
        val form = viewModel.form
        DateTextItem(
            state = form.purchasedDate,
            label = stringResource(Res.string.data_purchased_date),
            required = true,
            error = form.errors[BookingField.PURCHASED_DATE]?.let {
                dateErrorText(it, Res.string.booking_purchased_date_required)
            },
        )
    }
}

private fun dueDateItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.config.stockBestBeforeDateTracking) return null
    return fieldItem {
        val form = viewModel.form
        val date = form.dueDate.text.toString()
        val neverOverdue = date == NEVER_OVERDUE_DATE
        DateTextItem(
            state = form.dueDate,
            isLastField = keyboardEndField(viewModel.kind, options.config) == BookingField.DUE_DATE,
            label = stringResource(Res.string.data_due_date),
            required = true,
            hint = stringResource(Res.string.booking_date_before_today)
                .takeIf { viewModel.isBeforeToday(date) },
            error = form.errors[BookingField.DUE_DATE]?.let {
                dateErrorText(it, Res.string.booking_due_date_required)
            },
            enabled = !neverOverdue,
            scanDueDate = true,
        )
    }
}

private fun neverOverdueItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.config.stockBestBeforeDateTracking) return null
    return rowItem { index, count ->
        SegmentedSwitchItem(
            headline = stringResource(Res.string.data_never_overdue),
            checked = viewModel.form.dueDate.text.toString() == NEVER_OVERDUE_DATE,
            onCheckedChange = viewModel::setNeverOverdue,
            index = index,
            count = count,
        )
    }
}

private fun priceItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.config.stockPriceTracking) return null
    return fieldItem {
        val form = viewModel.form
        val decimals = options.settings.stockDecimalPlacesPricesInput
        val price = parseNumberInput(form.price.text.toString())
        val amount = parseNumberInput(form.amount.text.toString())
        val stockUnit = form.stockUnit
        val language = LocalLocale.current.toLanguageTag()
        val otherUnit = form.unit?.unit?.id != stockUnit?.id
        val showsMeaning = price != null && price > 0 && stockUnit != null &&
            (otherUnit || (form.isTotalPrice && viewModel.kind == BookingKind.PURCHASE)) &&
            (amount ?: 0.0) > 0
        val hint = if (showsMeaning) {
            val product = form.product
            val perStockUnit = pricePerStockUnit(
                price = price,
                factor = form.unit?.factor ?: 1.0,
                isTotalPrice = form.isTotalPrice && viewModel.kind == BookingKind.PURCHASE,
                displayAmount = amount ?: 0.0,
                tareWeight = product?.tareWeight?.takeIf { product.enableTareWeightHandling }
                    ?: 0.0,
            )
            stringResource(
                Res.string.booking_price_means,
                formatCurrency(
                    perStockUnit,
                    options.config.currency,
                    options.settings.stockDecimalPlacesPricesDisplay,
                ),
                stockUnit.nameFor(1.0, language),
            )
        } else {
            null
        }
        // Whether the price is per unit or the total belongs to the field, right below it
        Column {
            TextItem(
                state = form.price,
                isLastField =
                    keyboardEndField(viewModel.kind, options.config) == BookingField.PRICE,
                label = stringResource(Res.string.data_price),
                hint = hint,
                error = form.errors[BookingField.PRICE]?.let {
                    stringResource(Res.string.data_number_invalid, "0", decimals.toString())
                },
                suffix = options.config.currency,
                keyboardType = KeyboardType.Decimal,
                priceDecimals = decimals,
            )
            if (viewModel.kind == BookingKind.PURCHASE) {
                PriceTypeButtons(viewModel.form)
                // The spacing below a field, which the buttons end now
                Spacer(Modifier.height(FormTextFieldDefaults.Spacing))
            }
        }
    }
}

@Composable
private fun PriceTypeButtons(form: BookingForm) {
    ConnectedButtonGroup(
        options = listOf(false, true),
        checked = form.isTotalPrice,
        onCheckedChange = { form.isTotalPrice = it },
        modifier = Modifier.fillMaxWidth(),
        onBackground = true,
        label = { total ->
            stringResource(
                if (total) Res.string.booking_total_price else Res.string.booking_unit_price,
            )
        },
    )
}

private fun storeItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.config.stockPriceTracking) return null
    return fieldItem {
        val form = viewModel.form
        DropdownItem(
            label = stringResource(Res.string.data_store),
            options = options.stores
                .filter { it.active || it.id == form.storeId }
                .map { DropdownOption(it.id, it.name) },
            selectedId = form.storeId,
            onSelectedIdChange = { form.storeId = it },
            onUnmatchedChange = { form.isStoreUnmatched = it },
            optional = true,
        )
    }
}

private fun locationItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.config.stockLocationTracking) return null
    return fieldItem {
        val form = viewModel.form
        DropdownItem(
            label = stringResource(Res.string.data_location),
            required = true,
            options = options.locations
                .filter { it.active || it.id == form.locationId }
                .map { DropdownOption(it.id, it.name) },
            selectedId = form.locationId,
            onSelectedIdChange = viewModel::setLocation,
            onUnmatchedChange = { form.isLocationUnmatched = it },
            error = form.errors[BookingField.LOCATION]?.let {
                stringResource(Res.string.booking_location_required)
            },
            // Grocy's purchase takes the product's default location without one
            optional = viewModel.kind == BookingKind.PURCHASE,
        )
    }
}

/**
 * What a purchase from the shopping list does: Grocy's "Adding shopping list item 1 of 4" (or
 * "Add this item to stock" for one item) and that booking it removes the item from the list.
 * Not clickable, in the secondary container colors, so it reads as note and not as setting;
 * [onSkip] adds Grocy's "Skip" at its bottom end.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShoppingListItemHint(item: ShoppingListItemPurchase, onSkip: (() -> Unit)?) {
    val contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    val haptic = LocalHapticFeedback.current
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_shopping_cart),
                    contentDescription = null,
                )
            }
        },
        supportingContent = {
            Column {
                Text(stringResource(Res.string.booking_shopping_list_hint))
                if (onSkip != null) {
                    Button(
                        onClick = {
                            haptic.confirm()
                            onSkip()
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 12.dp)
                            .clickCursor(),
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                    ) {
                        Text(stringResource(Res.string.shopping_list_skip))
                    }
                }
            }
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = contentColor,
            leadingContentColor = contentColor,
            supportingContentColor = contentColor,
        ),
    ) {
        Text(
            text = if (item.position != null && item.count != null) {
                stringResource(
                    Res.string.shopping_list_adding_item,
                    item.position.toString(),
                    item.count.toString(),
                )
            } else {
                stringResource(Res.string.shopping_list_add_to_stock)
            },
            modifier = Modifier.semantics { heading() },
        )
    }
}

private fun labelTypeItem(viewModel: BookingViewModel, options: BookingOptions): GroupItem? {
    if (!options.config.labelPrinter) return null
    return fieldItem {
        StockLabelItem(
            label = stringResource(Res.string.booking_label),
            selected = StockLabelType.of(viewModel.form.labelType),
            onSelect = { viewModel.form.labelType = it.value },
        )
    }
}

private fun noteItem(viewModel: BookingViewModel): GroupItem = fieldItem {
    TextItem(
        state = viewModel.form.note,
        label = stringResource(Res.string.data_note),
    )
}

private suspend fun noteText(note: BookingNote): String = when (note) {
    BookingNote.DueEarlier -> getString(Res.string.booking_due_earlier)
    is BookingNote.Frozen -> listOfNotNull(
        getString(Res.string.booking_frozen),
        getString(Res.string.booking_should_not_be_frozen).takeIf { note.shouldNotBeFrozen },
    ).joinToString("\n")
    BookingNote.Thawed -> getString(Res.string.booking_thawed)
}

/** Shows the page's messages: bookings with "Undo" and Grocy's warnings, errors. */
@Composable
private fun BookingEvents(
    viewModel: BookingViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenProduct: (ProductFormRequest) -> Unit,
    onDone: () -> Unit,
) {
    val language = LocalLocale.current.toLanguageTag()
    val handover = LocalSnackbarHandover.current
    // A purchase before this one of "Add all list items to stock" has its "Undo" here
    HandedOverSnackbarEffect(snackbarHostState)
    LaunchedEffect(viewModel) {
        var shown: Job? = null
        // The message and transaction of the last booking, for the page that follows
        var lastBooking: Pair<String, String?>? = null
        viewModel.events.collect { event ->
            // Leaving at once, the next page shows the booking with its "Undo"; its snackbar
            // here would wait for it forever
            if (event == BookingEvent.Done) {
                shown?.cancel()
                lastBooking?.let { (message, transactionId) ->
                    val undo = transactionId?.let(viewModel::undoLater)
                    val undone = getString(Res.string.booking_undone)
                    handover.handOver(
                        HandedOverSnackbar(
                            message = message,
                            actionLabel = undo?.let { getString(Res.string.action_undo) },
                        ) {
                            undo?.invoke()?.actionMessage(Res.string.stock_booking_failed) ?: undone
                        },
                    )
                }
                onDone()
                return@collect
            }
            shown?.cancel()
            val decimals = viewModel.options.value?.settings?.stockDecimalPlacesAmounts ?: 4
            fun amount(value: Double, unit: QuantityUnit?) =
                amountText(value, unit, decimals, language)
            suspend fun withUndo(message: String, transactionId: String?) {
                lastBooking = message to transactionId
                val result = snackbarHostState.showNewestSnackbar(
                    message = message,
                    actionLabel = transactionId?.let { getString(Res.string.action_undo) },
                    withDismissAction = true,
                    // Like the app's other undo messages, Grocy's close by themselves too
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed && transactionId != null) {
                    viewModel.undo(transactionId)
                }
            }
            shown = launch {
                when (event) {
                    is BookingEvent.Booked -> withUndo(
                        listOfNotNull(
                            when (event.kind) {
                                BookingKind.PURCHASE -> getString(
                                    Res.string.booking_purchased,
                                    amount(event.amount, event.unit),
                                    event.productName,
                                )
                                BookingKind.CONSUME -> getString(
                                    Res.string.booking_consumed,
                                    amount(event.amount, event.unit),
                                    event.productName,
                                )
                                BookingKind.TRANSFER -> getString(
                                    Res.string.booking_transferred,
                                    amount(event.amount, event.unit),
                                    event.productName,
                                    event.fromLocation.orEmpty(),
                                    event.toLocation.orEmpty(),
                                )
                                BookingKind.INVENTORY -> getString(
                                    Res.string.booking_inventoried,
                                    event.productName,
                                    amount(event.amount, event.unit),
                                )
                            },
                            event.stockAmount?.let {
                                getString(Res.string.booking_stock_amount, amount(it, event.unit))
                            },
                            event.note?.let { noteText(it) },
                        ).joinToString("\n"),
                        event.transactionId,
                    )

                    is BookingEvent.Opened -> {
                        val opened = getString(
                            Res.string.booking_opened,
                            amount(event.amount, event.unit),
                            event.productName,
                        )
                        val moved = event.movedTo?.let {
                            getString(Res.string.booking_moved_to, it)
                        }
                        withUndo(
                            listOfNotNull(opened, moved).joinToString("\n"),
                            event.transactionId,
                        )
                    }

                    is BookingEvent.ExternalLookup -> when (val result = event.result) {
                        is ExternalLookupResult.Found ->
                            onOpenProduct(ProductFormRequest(productId = result.productId))
                        ExternalLookupResult.NotFound -> snackbarHostState.showNewestSnackbar(
                            getString(Res.string.booking_external_lookup_nothing_found),
                        )
                        is ExternalLookupResult.Failed -> snackbarHostState.showNewestSnackbar(
                            result.message(),
                        )
                    }
                    BookingEvent.ScanModeIncomplete -> snackbarHostState.showNewestSnackbar(
                        getString(Res.string.booking_scan_mode_incomplete),
                    )
                    is BookingEvent.Failed -> snackbarHostState.showNewestSnackbar(
                        event.error.actionMessage(Res.string.stock_booking_failed),
                    )
                    BookingEvent.Undone ->
                        snackbarHostState.showNewestSnackbar(getString(Res.string.booking_undone))
                    is BookingEvent.UndoFailed -> snackbarHostState.showNewestSnackbar(
                        event.error.actionMessage(Res.string.stock_booking_failed),
                    )
                    BookingEvent.Done -> Unit
                }
            }
        }
    }
}

/** [amount] with the unit's name for it, like Grocy's messages. */
private fun amountText(amount: Double, unit: QuantityUnit?, decimals: Int, language: String) =
    listOfNotNull(
        formatDecimal(amount, decimals, platformDecimalSeparator()),
        unit?.nameFor(amount, language),
    ).joinToString(" ")

@Composable
private fun bookingErrorText(error: BookingError, decimals: Int): String? {
    val separator = platformDecimalSeparator()
    fun number(value: Double) = formatDecimal(value, decimals, separator)
    return when (error) {
        is BookingError.InvalidAmount -> when {
            error.notEqual != null -> stringResource(
                Res.string.booking_amount_not_equal,
                number(error.min),
                number(error.notEqual),
                error.decimals.toString(),
            )
            error.max != null -> stringResource(
                Res.string.data_number_range_invalid,
                number(error.min),
                number(error.max),
                error.decimals.toString(),
            )
            else -> stringResource(
                Res.string.data_number_invalid,
                number(error.min),
                error.decimals.toString(),
            )
        }
        BookingError.NoStockAtLocation -> stringResource(Res.string.booking_no_stock_at_location)
        else -> null
    }
}

@Composable
private fun dateErrorText(error: BookingError, required: StringResource): String? = when (error) {
    BookingError.Required -> stringResource(required)
    BookingError.InvalidDate -> stringResource(Res.string.data_date_invalid)
    else -> null
}

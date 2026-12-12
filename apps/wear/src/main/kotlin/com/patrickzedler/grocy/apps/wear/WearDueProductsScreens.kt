package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.patrickzedler.grocy.core.model.text.dateTimeWithRelative
import com.patrickzedler.grocy.core.model.text.relativeDateTimeLabel
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_undo
import com.patrickzedler.grocy.core.resources.ic_rounded_box
import com.patrickzedler.grocy.core.resources.ic_rounded_delete
import com.patrickzedler.grocy.core.resources.ic_rounded_restaurant
import com.patrickzedler.grocy.core.resources.ic_rounded_undo
import com.patrickzedler.grocy.core.resources.product_overview_stock_amount
import com.patrickzedler.grocy.core.resources.stock_consume
import com.patrickzedler.grocy.core.resources.stock_entry_due_soon
import com.patrickzedler.grocy.core.resources.stock_entry_expired
import com.patrickzedler.grocy.core.resources.stock_entry_opened
import com.patrickzedler.grocy.core.resources.stock_entry_overdue
import com.patrickzedler.grocy.core.resources.stock_entry_spoiled
import com.patrickzedler.grocy.core.resources.stock_overview_consume
import com.patrickzedler.grocy.core.resources.stock_overview_consume_all
import com.patrickzedler.grocy.core.resources.stock_overview_consume_spoiled
import com.patrickzedler.grocy.core.resources.stock_overview_default_location
import com.patrickzedler.grocy.core.resources.stock_overview_next_due_date
import com.patrickzedler.grocy.core.resources.stock_overview_open
import com.patrickzedler.grocy.core.resources.wear_booking_failed
import com.patrickzedler.grocy.core.resources.wear_consumed
import com.patrickzedler.grocy.core.resources.wear_login_failed
import com.patrickzedler.grocy.core.resources.wear_nothing_due
import com.patrickzedler.grocy.core.resources.wear_offline
import com.patrickzedler.grocy.core.resources.wear_open
import com.patrickzedler.grocy.core.resources.wear_undo_failed
import com.patrickzedler.grocy.core.resources.wear_undone
import com.patrickzedler.grocy.core.wear.WearDueProduct
import com.patrickzedler.grocy.core.wear.WearDueProductsViewModel
import com.patrickzedler.grocy.core.wear.WearProductEvent
import com.patrickzedler.grocy.core.wear.WearProductGroup
import com.patrickzedler.grocy.core.wear.WearProductViewModel
import com.patrickzedler.grocy.core.wear.WearSection
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The products that are expired, overdue or due soon, grouped like Grocy's stock overview filters
 * them in the status colors; a product opens its quick buttons.
 */
@Composable
internal fun WearDueProductsScreen(
    viewModel: WearDueProductsViewModel,
    onProductClick: (id: Int, name: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val today = remember { todayEpochDay() }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding.withCenteredEnd(),
        ) {
            item(key = "title") {
                ListHeader(
                    modifier = Modifier
                        .transformedHeight(this, spec)
                        .semantics { heading() },
                ) {
                    Text(stringResource(WearSection.DUE_PRODUCTS.title))
                }
            }
            when {
                state.isLoading -> item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                state.sections.isEmpty() -> item(key = "empty") {
                    Text(
                        text = stringResource(
                            if (state.isFailed) {
                                Res.string.wear_login_failed
                            } else {
                                Res.string.wear_nothing_due
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            state.sections.forEach { section ->
                item(key = section.group.name) {
                    ListHeader(
                        modifier = Modifier
                            .animateItem()
                            .transformedHeight(this, spec)
                            .semantics { heading() },
                    ) {
                        Text(stringResource(section.group.title))
                    }
                }
                items(section.items, key = { it.id }) { product ->
                    DueProductButton(
                        product = product,
                        group = section.group,
                        today = today,
                        onClick = { onProductClick(product.id, product.name) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                    )
                }
            }
        }
    }
}

private val WearProductGroup.title
    get() = when (this) {
        WearProductGroup.EXPIRED -> Res.string.stock_entry_expired
        WearProductGroup.OVERDUE -> Res.string.stock_entry_overdue
        WearProductGroup.DUE_SOON -> Res.string.stock_entry_due_soon
    }

/** A product: its name, amount, when it is due and where it is, in its group's color. */
@Composable
private fun DueProductButton(
    product: WearDueProduct,
    group: WearProductGroup,
    today: Long,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val haptic = LocalHapticFeedback.current
    val colors = LocalWearStatusColors.current
    val details = listOfNotNull(
        product.amount,
        relativeDateTimeLabel(product.dueDate, today, dateOnly = true),
        product.location,
    ).joinToString(" · ")
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier,
        transformation = transformation,
        colors = when (group) {
            WearProductGroup.EXPIRED, WearProductGroup.OVERDUE -> colors.overdue.buttonColors()
            WearProductGroup.DUE_SOON -> colors.dueSoon.buttonColors()
        },
        secondaryLabel = { Text(details, maxLines = 3) },
        label = { Text(product.name, maxLines = 3) },
    )
}

/**
 * A product with its amount, due date and location, and Grocy's quick buttons: consume on the
 * edge, open and spoiled side by side above it, consume all after asking, and "Undo" of what was
 * booked here until the page is left.
 */
@Composable
internal fun WearProductScreen(viewModel: WearProductViewModel, title: String?) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val today = remember { todayEpochDay() }
    var asksConsumeAll by rememberSaveable { mutableStateOf(false) }

    val current = detail
    if (current == null) {
        DetailSkeleton(
            title = title,
            edge = SkeletonEdge(Res.drawable.ic_rounded_restaurant, Res.string.stock_consume),
        )
        return
    }
    val consumeDescription = stringResource(Res.string.stock_overview_consume, current.quickConsume)
    val sideBySide = quickButtonsSideBySide(
        screenWidthDp = LocalWindowInfo.current.containerDpSize.width.value,
        fontScale = LocalDensity.current.fontScale,
    )
    val open = QuickAction(
        key = "open",
        icon = Res.drawable.ic_rounded_box,
        label = stringResource(Res.string.wear_open),
        description = stringResource(Res.string.stock_overview_open, current.quickOpen),
        enabled = current.canOpen && !isBusy,
        onClick = viewModel::open,
    )
    val spoiled = QuickAction(
        key = "spoiled",
        icon = Res.drawable.ic_rounded_delete,
        label = stringResource(Res.string.stock_entry_spoiled),
        description = stringResource(
            Res.string.stock_overview_consume_spoiled,
            current.quickConsume,
        ),
        enabled = current.canConsume && !isBusy,
        onClick = viewModel::consumeSpoiled,
    )
    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    viewModel.consume()
                },
                modifier = Modifier.semantics { contentDescription = consumeDescription },
                enabled = current.canConsume && !isBusy,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_restaurant),
                    contentDescription = null,
                )
                Text(stringResource(Res.string.stock_consume))
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item(key = "title") {
                ListHeader(
                    modifier = Modifier
                        .transformedHeight(this, spec)
                        .semantics { heading() },
                ) {
                    Text(current.name, maxLines = 3, textAlign = TextAlign.Center)
                }
            }
            item(key = "facts") {
                Facts(
                    listOfNotNull(
                        stringResource(Res.string.product_overview_stock_amount) to current.amount,
                        current.opened?.let { stringResource(Res.string.stock_entry_opened) to it },
                        current.dueDate?.let { due ->
                            listOfNotNull(
                                stringResource(Res.string.stock_overview_next_due_date),
                                current.group?.let { stringResource(it.title) },
                            ).joinToString(" · ") to
                                dateTimeWithRelative(due, today, dateOnly = true)
                        },
                        current.location?.let {
                            stringResource(Res.string.stock_overview_default_location) to it
                        },
                    ),
                )
            }
            if (canUndo) {
                item(key = "undo") {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            viewModel.undo()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        enabled = !isBusy,
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_undo),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(Res.string.action_undo)) },
                    )
                }
            }
            if (sideBySide) {
                item(key = "open-spoiled") {
                    val openSource = remember { MutableInteractionSource() }
                    val spoiledSource = remember { MutableInteractionSource() }
                    // Two equal actions side by side, the pressed one widens
                    ButtonGroup(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                    ) {
                        QuickButton(
                            action = open,
                            interactionSource = openSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(openSource),
                        )
                        QuickButton(
                            action = spoiled,
                            interactionSource = spoiledSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(spoiledSource),
                        )
                    }
                }
            } else {
                // Large text or a small watch: one below the other, so the labels are whole
                listOf(open, spoiled).forEach { action ->
                    item(key = action.key) {
                        QuickButton(
                            action = action,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            transformation = SurfaceTransformation(spec),
                            maxLines = 2,
                        )
                    }
                }
            }
            item(key = "consume-all") {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        asksConsumeAll = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    enabled = current.canConsumeAll && !isBusy,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_restaurant),
                            contentDescription = null,
                        )
                    },
                    secondaryLabel = { Text(current.consumeAll) },
                    label = { Text(stringResource(Res.string.stock_overview_consume_all)) },
                )
            }
        }
    }

    // Consuming everything empties the stock, so it asks first like Grocy's dialogs of it
    AlertDialog(
        visible = asksConsumeAll,
        onDismissRequest = { asksConsumeAll = false },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    asksConsumeAll = false
                    viewModel.consumeAll()
                },
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    asksConsumeAll = false
                },
            )
        },
        title = { Text(stringResource(Res.string.stock_overview_consume_all)) },
        text = { Text("${current.name}: ${current.consumeAll}", textAlign = TextAlign.Center) },
    )
    ProductEventConfirmation(event, viewModel::onEventShown)
}

/** A quick action of a product: icon and short label, the amount read aloud. */
private class QuickAction(
    val key: String,
    val icon: DrawableResource,
    val label: String,
    val description: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

/** A quick button, one of two side by side or one of them on its own row. */
@Composable
private fun QuickButton(
    action: QuickAction,
    modifier: Modifier,
    interactionSource: MutableInteractionSource? = null,
    transformation: SurfaceTransformation? = null,
    maxLines: Int = 1,
) {
    val haptic = LocalHapticFeedback.current
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            action.onClick()
        },
        modifier = modifier.semantics { contentDescription = action.description },
        enabled = action.enabled,
        colors = ButtonDefaults.filledTonalButtonColors(),
        interactionSource = interactionSource,
        transformation = transformation,
        icon = { Icon(painter = painterResource(action.icon), contentDescription = null) },
        label = { Text(action.label, maxLines = maxLines) },
    )
}

/**
 * Whether the two quick buttons fit side by side with whole labels: not on a watch narrower than
 * [SIDE_BY_SIDE_MIN_WIDTH] dp or with text larger than [SIDE_BY_SIDE_MAX_FONT_SCALE].
 */
internal fun quickButtonsSideBySide(screenWidthDp: Float, fontScale: Float): Boolean =
    screenWidthDp >= SIDE_BY_SIDE_MIN_WIDTH && fontScale <= SIDE_BY_SIDE_MAX_FONT_SCALE

private const val SIDE_BY_SIDE_MIN_WIDTH = 200f
private const val SIDE_BY_SIDE_MAX_FONT_SCALE = 1.15f

/** The confirmation of a booking: success with its animation, or what failed. */
@Composable
private fun ProductEventConfirmation(event: WearProductEvent?, onShown: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    // The text stays while the dialog fades out after the event was shown
    val lastEvent = remember { mutableStateOf(event) }
    SideEffect { if (event != null) lastEvent.value = event }
    val text = when (event ?: lastEvent.value) {
        WearProductEvent.CONSUMED -> stringResource(Res.string.wear_consumed)
        WearProductEvent.OPENED -> stringResource(Res.string.stock_entry_opened)
        WearProductEvent.SPOILED -> stringResource(Res.string.stock_entry_spoiled)
        WearProductEvent.UNDONE -> stringResource(Res.string.wear_undone)
        WearProductEvent.BOOKING_FAILED -> stringResource(Res.string.wear_booking_failed)
        WearProductEvent.UNDO_FAILED -> stringResource(Res.string.wear_undo_failed)
        WearProductEvent.OFFLINE -> stringResource(Res.string.wear_offline)
        null -> ""
    }
    val failed = event == WearProductEvent.BOOKING_FAILED ||
        event == WearProductEvent.UNDO_FAILED || event == WearProductEvent.OFFLINE
    LaunchedEffect(failed) {
        if (failed) haptic.performHapticFeedback(HapticFeedbackType.Reject)
    }
    val style = ConfirmationDialogDefaults.curvedTextStyle
    SuccessConfirmationDialog(
        visible = event != null && !failed,
        onDismissRequest = onShown,
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
    FailureConfirmationDialog(
        visible = failed,
        onDismissRequest = onShown,
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
}

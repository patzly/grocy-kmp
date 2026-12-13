package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.patrickzedler.grocy.core.model.recipes.RecipeStatus
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_undo
import com.patrickzedler.grocy.core.resources.data_amount
import com.patrickzedler.grocy.core.resources.ic_rounded_check
import com.patrickzedler.grocy.core.resources.ic_rounded_restaurant
import com.patrickzedler.grocy.core.resources.ic_rounded_undo
import com.patrickzedler.grocy.core.resources.meal_plan_done
import com.patrickzedler.grocy.core.resources.meal_plan_mark_done
import com.patrickzedler.grocy.core.resources.meal_plan_mark_undone
import com.patrickzedler.grocy.core.resources.meal_plan_nothing_planned
import com.patrickzedler.grocy.core.resources.meal_plan_title
import com.patrickzedler.grocy.core.resources.meal_plan_today
import com.patrickzedler.grocy.core.resources.recipe_consume
import com.patrickzedler.grocy.core.resources.recipe_ingredients
import com.patrickzedler.grocy.core.resources.recipe_servings
import com.patrickzedler.grocy.core.resources.recipes_servings
import com.patrickzedler.grocy.core.resources.recipes_status_enough
import com.patrickzedler.grocy.core.resources.recipes_status_not_enough
import com.patrickzedler.grocy.core.resources.recipes_status_on_list
import com.patrickzedler.grocy.core.resources.stock_consume
import com.patrickzedler.grocy.core.resources.wear_booking_failed
import com.patrickzedler.grocy.core.resources.wear_consumed
import com.patrickzedler.grocy.core.resources.wear_cook
import com.patrickzedler.grocy.core.resources.wear_login_failed
import com.patrickzedler.grocy.core.resources.wear_offline
import com.patrickzedler.grocy.core.resources.wear_step
import com.patrickzedler.grocy.core.resources.wear_tomorrow
import com.patrickzedler.grocy.core.wear.WearIngredient
import com.patrickzedler.grocy.core.wear.WearMealDay
import com.patrickzedler.grocy.core.wear.WearMealEntry
import com.patrickzedler.grocy.core.wear.WearMealEntryViewModel
import com.patrickzedler.grocy.core.wear.WearMealEvent
import com.patrickzedler.grocy.core.wear.WearMealKind
import com.patrickzedler.grocy.core.wear.WearMealPlanViewModel
import com.patrickzedler.grocy.core.wear.cookingAmbientStep
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Today's and tomorrow's meal plan in the sections of Grocy's meal plan, every entry a card;
 * done ones faded with a check mark.
 */
@Composable
internal fun WearMealPlanScreen(
    viewModel: WearMealPlanViewModel,
    onEntryClick: (id: Int, name: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current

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
                    Text(stringResource(Res.string.meal_plan_title))
                }
            }
            if (state.isLoading || state.isFailed) {
                item(key = "status") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator()
                        } else {
                            Text(
                                text = stringResource(Res.string.wear_login_failed),
                                modifier = Modifier.semantics {
                                    liveRegion = LiveRegionMode.Polite
                                },
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            val days = if (state.isLoading || state.isFailed) emptyList() else state.days
            days.forEach { day ->
                item(key = day.day.name) {
                    ListHeader(
                        modifier = Modifier
                            .transformedHeight(this, spec)
                            .semantics { heading() },
                    ) {
                        Text(
                            stringResource(
                                when (day.day) {
                                    WearMealDay.TODAY -> Res.string.meal_plan_today
                                    WearMealDay.TOMORROW -> Res.string.wear_tomorrow
                                },
                            ),
                        )
                    }
                }
                if (day.sections.isEmpty()) {
                    item(key = "${day.day}-empty") {
                        Text(
                            text = stringResource(Res.string.meal_plan_nothing_planned),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                day.sections.forEachIndexed { index, section ->
                    section.name?.let { name ->
                        item(key = "${day.day}-section-$index") {
                            ListSubHeader(Modifier.transformedHeight(this, spec)) {
                                Text(listOfNotNull(name, section.time).joinToString(" · "))
                            }
                        }
                    }
                    items(section.entries, key = { "${day.day}-${it.id}" }) { entry ->
                        MealEntryCard(
                            entry = entry,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onEntryClick(entry.id, entry.title)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            transformation = SurfaceTransformation(spec),
                        )
                    }
                }
            }
        }
    }
}

/** An entry: what is planned and, for a recipe, whether the stock covers it. */
@Composable
private fun MealEntryCard(
    entry: WearMealEntry,
    onClick: () -> Unit,
    modifier: Modifier,
    transformation: SurfaceTransformation,
) {
    val doneText = stringResource(Res.string.meal_plan_done)
    TitleCard(
        onClick = onClick,
        title = {
            Text(
                text = entry.title,
                maxLines = 2,
                modifier = Modifier.alpha(if (entry.done) DONE_ALPHA else 1f),
            )
        },
        modifier = modifier,
        transformation = transformation,
        time = {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                entry.sync?.let { SyncIcon(it, Modifier.size(16.dp)) }
                if (entry.done) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_rounded_check),
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .semantics { contentDescription = doneText },
                    )
                }
            }
        },
    ) {
        entryDetails(entry)?.let {
            Text(
                text = it,
                maxLines = 2,
                modifier = Modifier.alpha(if (entry.done) DONE_ALPHA else 1f),
            )
        }
    }
}

/** What a card says below the title: servings and stock of a recipe, amount of a product. */
@Composable
private fun entryDetails(entry: WearMealEntry): String? = when (entry.kind) {
    WearMealKind.RECIPE -> listOfNotNull(
        entry.servings?.let {
            pluralStringResource(Res.plurals.recipes_servings, servingsCount(it), it)
        },
        entry.status?.let { stringResource(it.text) },
    ).joinToString(" · ")
    WearMealKind.PRODUCT -> entry.amount
    WearMealKind.NOTE -> null
}

// Plural forms need a whole number; "1.5 servings" reads like the other form
private fun servingsCount(servings: String): Int =
    servings.toIntOrNull() ?: Int.MAX_VALUE

private val RecipeStatus.text
    get() = when (this) {
        RecipeStatus.ENOUGH_IN_STOCK -> Res.string.recipes_status_enough
        RecipeStatus.ON_SHOPPING_LIST -> Res.string.recipes_status_on_list
        RecipeStatus.NOT_ENOUGH_IN_STOCK -> Res.string.recipes_status_not_enough
    }

private const val DONE_ALPHA = 0.6f

/**
 * An entry: a recipe with its servings, ingredients at those servings (what the stock does not
 * cover in the error color), "Cook" for its steps and Grocy's "Consume"; a product with its
 * amount; a note. The edge button marks it done or undone, offline too.
 */
@Composable
internal fun WearMealEntryScreen(
    viewModel: WearMealEntryViewModel,
    title: String?,
    onCookClick: () -> Unit,
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    var asksConsume by rememberSaveable { mutableStateOf(false) }

    val current = detail
    if (current == null) {
        DetailSkeleton(
            title = title,
            edge = SkeletonEdge(Res.drawable.ic_rounded_check, Res.string.meal_plan_done),
        )
        return
    }
    val entry = current.entry
    val markText = stringResource(
        if (entry.done) Res.string.meal_plan_mark_undone else Res.string.meal_plan_mark_done,
    )
    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(toggleFeedback(!entry.done))
                    viewModel.setDone(!entry.done)
                },
                modifier = Modifier.semantics { contentDescription = markText },
            ) {
                val (icon, text) = if (entry.done) {
                    Res.drawable.ic_rounded_undo to Res.string.action_undo
                } else {
                    Res.drawable.ic_rounded_check to Res.string.meal_plan_done
                }
                Icon(painter = painterResource(icon), contentDescription = null)
                Text(stringResource(text))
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        entry.sync?.let { SyncIcon(it) }
                        Text(entry.title, maxLines = 3, textAlign = TextAlign.Center)
                    }
                }
            }
            if (entry.servings != null || entry.amount != null) {
                item(key = "facts") {
                    Facts(
                        listOfNotNull(
                            entry.servings?.let {
                                stringResource(Res.string.recipe_servings) to it
                            },
                            entry.amount?.let { stringResource(Res.string.data_amount) to it },
                        ),
                    )
                }
            }
            entry.status?.let { status ->
                item(key = "status") {
                    Text(
                        text = stringResource(status.text),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .padding(horizontal = 12.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status == RecipeStatus.ENOUGH_IN_STOCK) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
            }
            if (current.steps.isNotEmpty()) {
                item(key = "cook") {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onCookClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        icon = {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_restaurant),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(Res.string.wear_cook)) },
                    )
                }
            }
            if (current.ingredients.isNotEmpty()) {
                item(key = "ingredients") {
                    ListSubHeader(Modifier.transformedHeight(this, spec)) {
                        Text(stringResource(Res.string.recipe_ingredients))
                    }
                }
                items(current.ingredients.withIndex().toList(), key = { "i-${it.index}" }) {
                    IngredientRow(it.value, Modifier.transformedHeight(this, spec))
                }
            }
            if (current.canConsume) {
                item(key = "consume") {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            asksConsume = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        enabled = !isBusy,
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_restaurant),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(Res.string.stock_consume)) },
                    )
                }
            }
        }
    }

    // Consuming books the whole recipe, so it asks first like Grocy
    AlertDialog(
        visible = asksConsume,
        onDismissRequest = { asksConsume = false },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    asksConsume = false
                    viewModel.consume()
                },
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    asksConsume = false
                },
            )
        },
        title = { Text(stringResource(Res.string.stock_consume)) },
        text = { Text(stringResource(Res.string.recipe_consume), textAlign = TextAlign.Center) },
    )
    MealEventConfirmation(event, viewModel::onEventShown)
}

/** An ingredient with its note; what the stock does not cover says so in the error color. */
@Composable
private fun IngredientRow(ingredient: WearIngredient, modifier: Modifier) {
    val missing = stringResource(Res.string.recipes_status_not_enough).takeIf { ingredient.missing }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = ingredient.text,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = if (ingredient.missing) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        listOfNotNull(ingredient.note, missing).joinToString(" · ").ifEmpty { null }?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The recipe's steps, one page each in large type with the page indicator; with the wrist down
 * the watch keeps showing the current step in white on black instead of the watch face.
 */
@Composable
internal fun WearCookingScreen(viewModel: WearMealEntryViewModel) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val steps = detail?.steps.orEmpty()
    val pagerState = rememberPagerState { steps.size }

    if (steps.isEmpty()) {
        DetailSkeleton(title = null, edge = null)
        return
    }
    AmbientAware(
        ambient = {
            cookingAmbientStep(steps, pagerState.currentPage)?.let { step ->
                AmbientStep(step, stringResource(Res.string.wear_step, step.number, step.count))
            }
        },
    ) {
        CookingSteps(steps, pagerState)
    }
}

@Composable
private fun CookingSteps(steps: List<String>, pagerState: PagerState) {
    HorizontalPagerScaffold(pagerState = pagerState) {
        HorizontalPager(state = pagerState) { page ->
            AnimatedPage(pageIndex = page, pagerState = pagerState) {
                val listState = rememberTransformingLazyColumnState()
                val spec = rememberTransformationSpec()
                ScreenScaffold(scrollState = listState) { contentPadding ->
                    TransformingLazyColumn(
                        state = listState,
                        contentPadding = contentPadding.withCenteredEnd(),
                    ) {
                        item(key = "number") {
                            ListHeader(
                                modifier = Modifier
                                    .transformedHeight(this, spec)
                                    .semantics { heading() },
                            ) {
                                Text(stringResource(Res.string.wear_step, page + 1, steps.size))
                            }
                        }
                        item(key = "step") {
                            Text(
                                text = steps[page],
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .transformedHeight(this, spec)
                                    .padding(horizontal = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The confirmation of consuming a recipe: success with its animation, or what failed. */
@Composable
private fun MealEventConfirmation(event: WearMealEvent?, onShown: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    // The text stays while the dialog fades out after the event was shown
    val lastEvent = remember { mutableStateOf(event) }
    SideEffect { if (event != null) lastEvent.value = event }
    val text = when (event ?: lastEvent.value) {
        WearMealEvent.CONSUMED -> stringResource(Res.string.wear_consumed)
        WearMealEvent.CONSUME_FAILED -> stringResource(Res.string.wear_booking_failed)
        WearMealEvent.OFFLINE -> stringResource(Res.string.wear_offline)
        null -> ""
    }
    val failed = event == WearMealEvent.CONSUME_FAILED || event == WearMealEvent.OFFLINE
    LaunchedEffect(failed) {
        if (failed) haptic.performHapticFeedback(HapticFeedbackType.Reject)
    }
    val style = ConfirmationDialogDefaults.curvedTextStyle
    SuccessConfirmationDialog(
        visible = event == WearMealEvent.CONSUMED,
        onDismissRequest = onShown,
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
    FailureConfirmationDialog(
        visible = failed,
        onDismissRequest = onShown,
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
}

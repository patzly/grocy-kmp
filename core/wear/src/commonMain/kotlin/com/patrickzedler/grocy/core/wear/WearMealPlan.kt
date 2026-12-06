package com.patrickzedler.grocy.core.wear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.nameFor
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntryType
import com.patrickzedler.grocy.core.model.recipes.MealPlanRecipe
import com.patrickzedler.grocy.core.model.recipes.MealPlanRecipeType
import com.patrickzedler.grocy.core.model.recipes.MealPlanSection
import com.patrickzedler.grocy.core.model.recipes.Recipe
import com.patrickzedler.grocy.core.model.recipes.RecipeStatus
import com.patrickzedler.grocy.core.model.recipes.ResolvedRecipeIngredient
import com.patrickzedler.grocy.core.model.recipes.mealPlanShadowRecipeName
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.formatDecimal
import com.patrickzedler.grocy.core.model.text.htmlToPlainText
import com.patrickzedler.grocy.core.model.text.isoDateOf
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The days the watch plans: today and tomorrow. */
enum class WearMealDay { TODAY, TOMORROW }

/** What an entry of the meal plan is, as Grocy's three kinds of entries. */
enum class WearMealKind { RECIPE, PRODUCT, NOTE }

/** An entry of the meal plan as the watch lists it. */
data class WearMealEntry(
    val id: Int,
    val kind: WearMealKind,
    /** The recipe's or product's name, or the note. */
    val title: String,
    /** The planned servings of a recipe, e.g. "2". */
    val servings: String? = null,
    /** The planned amount of a product with its unit, e.g. "2 Pieces". */
    val amount: String? = null,
    /** Whether the stock covers a recipe at its servings, null without stock or not a recipe. */
    val status: RecipeStatus? = null,
    val done: Boolean = false,
    /** Marked here and not on the server yet. */
    val sync: SyncState? = null,
)

/** A section of a day; [name] null for Grocy's default section without one. */
data class WearMealSection(val name: String?, val time: String?, val entries: List<WearMealEntry>)

/** A planned day with its sections in Grocy's order. */
data class WearMealPlanDay(val day: WearMealDay, val sections: List<WearMealSection>)

/** The meal plan of today and tomorrow. */
data class WearMealPlanState(
    val days: List<WearMealPlanDay> = emptyList(),
    /** Nothing is stored and the first download has not answered yet. */
    val isLoading: Boolean = true,
    /** Nothing is stored and the download failed, e.g. without a network. */
    val isFailed: Boolean = false,
)

/** An ingredient of a planned recipe at the planned servings. */
data class WearIngredient(
    /** "200 g Flour", or the variable amount instead of amount and unit. */
    val text: String,
    val note: String?,
    /** Not enough in stock for the planned servings; false without stock. */
    val missing: Boolean,
)

/** An entry with what its detail page shows: a recipe's ingredients and cooking steps. */
data class WearMealEntryDetail(
    val entry: WearMealEntry,
    val ingredients: List<WearIngredient> = emptyList(),
    /** The recipe's preparation, one step per list item or paragraph. */
    val steps: List<String> = emptyList(),
    /** Grocy's "Consume all ingredients needed by this recipe" is possible. */
    val canConsume: Boolean = false,
)

/** How an action of the detail page ended, for the watch's confirmation. */
enum class WearMealEvent { CONSUMED, CONSUME_FAILED, OFFLINE }

/** Everything the meal plan is built from, as the database has it. */
internal data class WearMealData(
    val entries: List<MealPlanEntry> = emptyList(),
    val sections: List<MealPlanSection> = emptyList(),
    val syncStates: Map<Int, SyncState> = emptyMap(),
    val recipes: List<Recipe> = emptyList(),
    val mealPlanRecipes: List<MealPlanRecipe> = emptyList(),
    val resolved: List<ResolvedRecipeIngredient> = emptyList(),
    val products: List<Product> = emptyList(),
    val units: List<QuantityUnit> = emptyList(),
    val conversions: List<ResolvedQuantityUnitConversion> = emptyList(),
    val config: ServerConfig = ServerConfig(),
    val settings: UserSettings = UserSettings(),
)

/**
 * The meal plan of the watch: today and tomorrow as last downloaded with the recipes Grocy keeps
 * for it. Marking an entry done works offline through the queue of [MealPlanRepository],
 * consuming a recipe is online only.
 */
class WearMealPlan(
    private val mealPlan: MealPlanRepository,
    private val recipes: RecipesRepository,
    private val masterData: MasterDataRepository,
    /** The app language, whose rules name the units. */
    private val language: String,
    private val decimalSeparator: Char = platformDecimalSeparator(),
) {
    private val plan = combine(
        mealPlan.entries,
        mealPlan.sections,
        mealPlan.syncStates,
        mealPlan.mealPlanRecipes,
    ) { entries, sections, syncStates, mealPlanRecipes ->
        WearMealData(
            entries = entries,
            sections = sections,
            syncStates = syncStates,
            mealPlanRecipes = mealPlanRecipes,
        )
    }

    private val cookbook = combine(
        recipes.recipes,
        masterData.products,
        masterData.quantityUnits,
        masterData.resolvedQuantityUnitConversions,
    ) { recipes, products, units, conversions ->
        WearMealData(
            recipes = recipes,
            products = products,
            units = units,
            conversions = conversions,
        )
    }

    internal val data: Flow<WearMealData> = combine(
        plan,
        cookbook,
        masterData.serverConfig,
        masterData.userSettings,
    ) { plan, cookbook, config, settings ->
        plan.copy(
            recipes = cookbook.recipes,
            products = cookbook.products,
            units = cookbook.units,
            conversions = cookbook.conversions,
            config = config,
            settings = settings,
        )
    }

    internal fun format() = WearMealFormat(language, decimalSeparator)

    /** Entry [id] with a recipe's ingredients as Grocy resolved them. */
    @OptIn(ExperimentalCoroutinesApi::class)
    internal fun detail(id: Int): Flow<WearMealEntryDetail?> = data
        .map { data -> data to data.entries.firstOrNull { it.id == id }?.recipeId }
        .flatMapLatest { (data, recipeId) ->
            val resolved = recipeId?.let(recipes::resolvedIngredients) ?: flowOf(emptyList())
            resolved.map { wearMealEntryDetail(data.copy(resolved = it), id, format()) }
        }

    /**
     * Sends what is queued, downloads the meal plan and the recipes with what Grocy computed for
     * them, the products when one is new.
     *
     * @throws GrocyApiException e.g. when offline; what is stored stays.
     */
    internal suspend fun refresh() = coroutineScope {
        val cookbook = async { recipes.refresh() }
        mealPlan.refresh()
        cookbook.await()
        val known = masterData.products.first().map { it.id }.toSet()
        val planned = mealPlan.entries.first().mapNotNull { it.productId }
        if (planned.any { it !in known }) masterData.refreshShoppingListNames()
    }

    /**
     * Sends what is queued and downloads only the meal plan, what the widget needs.
     *
     * @throws GrocyApiException e.g. when offline; what is stored stays.
     */
    internal suspend fun refreshPlan() = mealPlan.refresh()

    /** Grocy's "Mark this item as done" or "... as undone", offline too. */
    internal suspend fun setDone(id: Int, done: Boolean) = mealPlan.setDone(id, done)

    /**
     * Consumes the planned recipe's ingredients at its servings, then the entry is done.
     *
     * @throws GrocyApiException e.g. when offline; nothing is booked then.
     */
    internal suspend fun consume(entryId: Int) {
        val data = data.first()
        val entry = data.entries.firstOrNull { it.id == entryId } ?: return
        val shadow = data.shadowOf(entry) ?: return
        mealPlan.consumeRecipe(entryId, shadow.id)
    }
}

/** How amounts are written: the app language's units and decimal separator. */
internal data class WearMealFormat(val language: String, val decimalSeparator: Char)

private fun WearMealData.shadowOf(entry: MealPlanEntry): MealPlanRecipe? {
    val name = mealPlanShadowRecipeName(entry.day, entry.id)
    return mealPlanRecipes.firstOrNull { it.type == MealPlanRecipeType.SHADOW && it.name == name }
}

/**
 * Today ([today]) and tomorrow like Grocy's meal plan shows a day: the entries in the order of
 * their sections, then as planned; entries of deleted recipes or products are left out.
 */
internal fun wearMealPlanDays(
    data: WearMealData,
    today: Long,
    format: WearMealFormat,
): List<WearMealPlanDay> {
    val sectionOrder =
        data.sections.withIndex().associate { (index, section) -> section.id to index }
    val sections = data.sections.associateBy { it.id }
    return WearMealDay.entries.map { day ->
        val date = isoDateOf(today + day.ordinal)
        val entries = data.entries
            .filter { it.day == date }
            .mapNotNull { entry -> wearMealEntry(entry, data, format)?.let { entry to it } }
            .sortedWith(
                compareBy<Pair<MealPlanEntry, WearMealEntry>> {
                    sectionOrder[it.first.sectionId] ?: -1
                }.thenBy { it.first.id },
            )
        WearMealPlanDay(
            day = day,
            sections = entries
                .groupBy { (entry, _) ->
                    sections[entry.sectionId]?.id ?: MealPlanSection.DEFAULT_ID
                }
                .map { (sectionId, items) ->
                    val section = sections[sectionId]
                    WearMealSection(
                        name = section?.name?.takeIf {
                            sectionId != MealPlanSection.DEFAULT_ID && it.isNotBlank()
                        },
                        time = section?.timeInfo?.takeIf { it.isNotBlank() },
                        entries = items.map { it.second },
                    )
                },
        )
    }
}

private fun wearMealEntry(
    entry: MealPlanEntry,
    data: WearMealData,
    format: WearMealFormat,
): WearMealEntry? {
    val base = WearMealEntry(
        id = entry.id,
        kind = WearMealKind.NOTE,
        title = entry.note.orEmpty(),
        done = entry.done,
        sync = data.syncStates[entry.id],
    )
    val decimals = data.settings.stockDecimalPlacesAmounts
    return when (entry.type) {
        MealPlanEntryType.RECIPE -> {
            val recipe = data.recipes.firstOrNull { it.id == entry.recipeId } ?: return null
            base.copy(
                kind = WearMealKind.RECIPE,
                title = recipe.name,
                servings = formatDecimal(entry.recipeServings, decimals, format.decimalSeparator),
                status = data.shadowOf(entry)?.fulfillment?.status?.takeIf { data.config.stock },
            )
        }
        MealPlanEntryType.PRODUCT -> {
            val product = data.products.firstOrNull { it.id == entry.productId } ?: return null
            val unit = product.quIdStock?.let { id -> data.units.firstOrNull { it.id == id } }
            base.copy(
                kind = WearMealKind.PRODUCT,
                title = product.name,
                amount = listOfNotNull(
                    formatDecimal(entry.productAmount, decimals, format.decimalSeparator),
                    unit?.nameFor(entry.productAmount, format.language),
                ).joinToString(" "),
            )
        }
        MealPlanEntryType.NOTE -> base
    }
}

/**
 * Entry [id] with, for a recipe, its ingredients at the planned servings and its cooking steps;
 * null while it is unknown.
 */
internal fun wearMealEntryDetail(
    data: WearMealData,
    id: Int,
    format: WearMealFormat,
): WearMealEntryDetail? {
    val entry = data.entries.firstOrNull { it.id == id } ?: return null
    val shown = wearMealEntry(entry, data, format) ?: return null
    if (shown.kind != WearMealKind.RECIPE) return WearMealEntryDetail(shown)
    val recipe = data.recipes.first { it.id == entry.recipeId }
    // Grocy resolves the ingredients at the recipe's desired servings
    val scale = recipe.desiredServings.takeIf { it > 0 }?.let { entry.recipeServings / it } ?: 1.0
    val products = data.products.associateBy { it.id }
    val units = data.units.associateBy { it.id }
    val ingredients = data.resolved
        .filter { it.recipeId == recipe.id }
        .sortedWith(
            compareBy<ResolvedRecipeIngredient, String?>(nullsFirst()) { it.ingredientGroup }
                .thenBy { it.ingredientId },
        )
        .map { row ->
            val product = products[row.productId]
            val factor = if (row.onlyCheckSingleUnitInStock || row.quId == product?.quIdStock) {
                1.0
            } else {
                data.conversions.firstOrNull {
                    it.productId == row.productId && it.fromQuId == product?.quIdStock &&
                        it.toQuId == row.quId
                }?.factor ?: 1.0
            }
            val amount = row.recipeAmount * scale
            val shownAmount = amount * factor
            val quantity = row.variableAmount ?: listOfNotNull(
                formatDecimal(
                    shownAmount,
                    data.settings.stockDecimalPlacesAmounts,
                    format.decimalSeparator,
                ),
                row.quId?.let { units[it] }?.nameFor(shownAmount, format.language),
            ).joinToString(" ")
            WearIngredient(
                text = "$quantity ${product?.name.orEmpty()}".trim(),
                note = row.note?.let(::htmlToPlainText)?.ifBlank { null },
                // Grocy's check at the planned servings: any amount, or all of it in stock
                missing = data.config.stock && if (row.onlyCheckSingleUnitInStock) {
                    row.stockAmount <= 0
                } else {
                    row.stockAmount < amount
                },
            )
        }
    return WearMealEntryDetail(
        entry = shown,
        ingredients = ingredients,
        steps = cookingSteps(recipe.description),
        canConsume = data.config.stock && data.shadowOf(entry) != null,
    )
}

/**
 * The cooking steps of a recipe's preparation (Grocy keeps it as HTML): every list item and
 * every paragraph or heading a step of its own, nested lists' items too; plain text by its
 * blank lines. Empty without a preparation.
 */
fun cookingSteps(description: String?): List<String> {
    if (description.isNullOrBlank()) return emptyList()
    if (!HTML_TAG.containsMatchIn(description)) {
        return description.split(BLANK_LINES).map { it.trim() }.filter { it.isNotEmpty() }
    }
    // Line breaks of HTML's source are spaces
    val html = description.replace(WHITESPACE, " ")
    val steps = mutableListOf<String>()
    val current = StringBuilder()
    fun flush() {
        val text = htmlToPlainText(current.toString())
        if (text.isNotBlank()) steps += text
        current.clear()
    }
    var last = 0
    for (tag in HTML_TAG_FULL.findAll(html)) {
        current.append(html, last, tag.range.first)
        if (tag.groupValues[1].lowercase() in STEP_TAGS) flush() else current.append(tag.value)
        last = tag.range.last + 1
    }
    current.append(html, last, html.length)
    flush()
    return steps
}

private val HTML_TAG = Regex("</?[a-zA-Z]")
private val HTML_TAG_FULL = Regex("</?([a-zA-Z][a-zA-Z0-9]*)[^>]*>")
private val WHITESPACE = Regex("\\s+")
private val BLANK_LINES = Regex("\n\\s*\n")

// Tags that start or end a step; <br> only breaks a line within one
private val STEP_TAGS =
    setOf("p", "div", "li", "ul", "ol", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote")

/** Today's and tomorrow's meal plan; downloads it when it opens, offline the stored one stays. */
class WearMealPlanViewModel(
    private val source: WearMealPlan,
    private val today: () -> Long = ::todayEpochDay,
) : ViewModel() {

    // Null until the first download answered, then whether it worked
    private val downloaded = MutableStateFlow<Boolean?>(null)

    val state: StateFlow<WearMealPlanState> = combine(source.data, downloaded) { data, downloaded ->
        val empty = data.entries.isEmpty()
        WearMealPlanState(
            days = wearMealPlanDays(data, today(), source.format()),
            isLoading = empty && downloaded == null,
            isFailed = empty && downloaded == false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = WearMealPlanState(),
    )

    init {
        viewModelScope.launch {
            downloaded.value = try {
                source.refresh()
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException) {
                false
            }
        }
    }
}

/**
 * Entry [id] of the meal plan: marking it done or undone (offline too) and, for a recipe, its
 * ingredients, cooking steps and Grocy's "Consume" online.
 */
class WearMealEntryViewModel(private val source: WearMealPlan, private val id: Int) : ViewModel() {

    /** Null while loading or when the entry is gone. */
    val detail: StateFlow<WearMealEntryDetail?> = source.detail(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val mutableIsBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = mutableIsBusy.asStateFlow()

    private val mutableEvent = MutableStateFlow<WearMealEvent?>(null)
    val event: StateFlow<WearMealEvent?> = mutableEvent.asStateFlow()

    fun setDone(done: Boolean) {
        viewModelScope.launch { source.setDone(id, done) }
    }

    /** Grocy's "Consume all ingredients needed by this recipe", then the entry is done. */
    fun consume() {
        if (mutableIsBusy.value) return
        mutableIsBusy.value = true
        viewModelScope.launch {
            mutableEvent.value = try {
                source.consume(id)
                WearMealEvent.CONSUMED
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException.Unreachable) {
                WearMealEvent.OFFLINE
            } catch (_: GrocyApiException) {
                WearMealEvent.CONSUME_FAILED
            } finally {
                mutableIsBusy.value = false
            }
        }
    }

    fun onEventShown() {
        mutableEvent.value = null
    }
}

private const val STOP_TIMEOUT_MILLIS = 5_000L

package com.patrickzedler.grocy.core.wear

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.masterdata.nameFor
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.text.formatDecimal
import com.patrickzedler.grocy.core.model.text.normalizedForSearch
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What was said or typed for the list: [amount] in front of the [name], 1 without one. */
internal data class WearSpokenItem(val amount: Int, val name: String)

/** What the user picks for what was said: one of the products or the text as a note. */
sealed interface WearAddChoice {
    data class Product(val productId: Int) : WearAddChoice

    data object Note : WearAddChoice
}

/** A product that matches what was said, with what is in stock (null when nothing is). */
data class WearProductSuggestion(
    val productId: Int,
    val name: String,
    val stock: String?,
)

/** The page that adds what was said to the shown shopping list. */
data class WearAddState(
    /** What was said, which a note keeps as it is. */
    val text: String = "",
    val amount: Int = 1,
    /** The purchase unit of the chosen product for [amount], null for a note. */
    val unit: String? = null,
    val suggestions: List<WearProductSuggestion> = emptyList(),
    /** Null until something is chosen, or one exact match or no match at all chose itself. */
    val choice: WearAddChoice? = null,
    val isSaving: Boolean = false,
)

/**
 * How adding ended, for the watch's confirmation. Offline the item is queued like on the phone,
 * so that counts as added too.
 */
enum class WearAddEvent { ADDED, FAILED }

/** The master data that names and converts what is added. */
internal data class WearAddCatalog(
    val products: List<Product> = emptyList(),
    val units: List<QuantityUnit> = emptyList(),
    val conversions: List<ResolvedQuantityUnitConversion> = emptyList(),
    val stock: List<StockAmount> = emptyList(),
    val settings: UserSettings = UserSettings(),
)

/** What the user entered and chose so far. */
internal data class WearAddInput(
    val text: String,
    val amount: Int,
    val chosen: WearAddChoice? = null,
)

/**
 * Adds products and notes to the watch's shopping list like Grocy's "Add to shopping list": the
 * server adds the amount to an item of the product on the list. Offline too, queued until the
 * server can be reached ([ShoppingListRepository.addProduct]).
 */
class WearShoppingAdd(
    private val shopping: ShoppingListRepository,
    private val masterData: MasterDataRepository,
    private val shoppingList: WearShoppingList,
    /** The app language, whose rules name the units. */
    internal val language: String,
    internal val decimalSeparator: Char = platformDecimalSeparator(),
) {
    // The shopping list downloads the products and units once per process
    internal val catalog: Flow<WearAddCatalog> = combine(
        masterData.products,
        masterData.quantityUnits,
        masterData.resolvedQuantityUnitConversions,
        masterData.stock,
        masterData.userSettings,
        ::WearAddCatalog,
    )

    /**
     * Puts [amount] of the product in its purchase unit on the shown list, offline too.
     *
     * @throws GrocyApiException e.g. when the server refuses it; nothing is added then.
     */
    suspend fun addProduct(productId: Int, amount: Int) {
        val catalog = catalog.first()
        val product = catalog.products.firstOrNull { it.id == productId }
        val unit = product?.purchaseUnitId()
        // Grocy takes the amount in the stock unit and shows it in the given one
        val factor = catalog.conversions.firstOrNull {
            it.productId == productId && it.fromQuId == product?.quIdStock && it.toQuId == unit
        }?.factor?.takeIf { it > 0 } ?: 1.0
        shopping.addProduct(
            productId = productId,
            listId = listId(),
            amount = amount / factor,
            quId = unit,
            note = null,
            userfields = emptyMap(),
        )
    }

    /**
     * Puts [note] as an item without product on the shown list, offline too.
     *
     * @throws GrocyApiException e.g. when the server refuses it; nothing is added then.
     */
    suspend fun addNote(note: String) {
        val item = ShoppingListItem(
            id = MasterDataRepository.NEW_OBJECT_ID,
            listId = listId(),
            productId = null,
            note = note,
            amount = 1.0,
            quId = null,
            done = false,
        )
        shopping.saveItem(item, userfields = emptyMap())
    }

    // Grocy's first list while none is downloaded yet, like the phone
    private suspend fun listId(): Int =
        shoppingList.state.first().listId ?: ShoppingList.DEFAULT_ID
}

/**
 * The page of adding what was said: asks for the system's input first, then shows the matching
 * products and the note to choose from, with the amount. What was said, the amount and the choice
 * are kept in [savedState], so the pages show them again after the system ended the process.
 */
class WearAddViewModel(
    private val source: WearShoppingAdd,
    private val savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val input = MutableStateFlow(
        wearAddInputOf(
            text = savedState[TEXT_KEY],
            amount = savedState[AMOUNT_KEY],
            choice = savedState[CHOICE_KEY],
        ),
    )
    private val isSaving = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            input.collect { current ->
                savedState[TEXT_KEY] = current?.text
                savedState[AMOUNT_KEY] = current?.amount
                savedState[CHOICE_KEY] = current?.chosen?.stored()
            }
        }
    }

    val state: StateFlow<WearAddState> = combine(
        input,
        source.catalog,
        isSaving,
    ) { input, catalog, isSaving ->
        input?.let {
            wearAddState(it, catalog, source.language, source.decimalSeparator)
                .copy(isSaving = isSaving)
        } ?: WearAddState()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = WearAddState(),
    )

    private val mutableEvent = MutableStateFlow<WearAddEvent?>(null)
    val event: StateFlow<WearAddEvent?> = mutableEvent.asStateFlow()

    /** Starts over with what the system's input returned. */
    fun start(text: String) {
        val spoken = parseSpokenItem(text)
        input.value = WearAddInput(text.trim(), spoken.amount)
        mutableEvent.value = null
    }

    fun select(choice: WearAddChoice) {
        input.update { it?.copy(chosen = choice) }
    }

    fun setAmount(amount: Int) {
        input.update { it?.copy(amount = amount.coerceIn(WEAR_ADD_AMOUNTS)) }
    }

    fun add() {
        val entered = input.value ?: return
        if (isSaving.value) return
        isSaving.value = true
        viewModelScope.launch {
            mutableEvent.value = try {
                // From what was entered, not the shown state, which may not have caught up yet
                val shown = wearAddState(
                    entered,
                    source.catalog.first(),
                    source.language,
                    source.decimalSeparator,
                )
                when (val choice = shown.choice) {
                    is WearAddChoice.Product -> source.addProduct(choice.productId, shown.amount)
                    WearAddChoice.Note -> source.addNote(shown.text)
                    null -> return@launch
                }
                WearAddEvent.ADDED
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException) {
                WearAddEvent.FAILED
            } finally {
                isSaving.value = false
            }
        }
    }

    fun onEventShown() {
        mutableEvent.value = null
    }
}

/** What was entered as [WearAddViewModel] kept it, null without a text. */
internal fun wearAddInputOf(text: String?, amount: Int?, choice: String?): WearAddInput? =
    text?.let {
        WearAddInput(
            text = it,
            amount = amount?.takeIf { value -> value in WEAR_ADD_AMOUNTS } ?: 1,
            chosen = wearAddChoiceOf(choice),
        )
    }

/** A kept choice: "note" or "product:" with its id; null for anything else. */
internal fun wearAddChoiceOf(stored: String?): WearAddChoice? = when {
    stored == NOTE_CHOICE -> WearAddChoice.Note
    stored?.startsWith(PRODUCT_CHOICE) == true ->
        stored.removePrefix(PRODUCT_CHOICE).toIntOrNull()?.let { WearAddChoice.Product(it) }
    else -> null
}

/** How [wearAddChoiceOf] reads the choice back. */
internal fun WearAddChoice.stored(): String = when (this) {
    WearAddChoice.Note -> NOTE_CHOICE
    is WearAddChoice.Product -> "$PRODUCT_CHOICE$productId"
}

// The keys and values of what the add page keeps; stored, so they never change
internal const val TEXT_KEY = "add_text"
internal const val AMOUNT_KEY = "add_amount"
internal const val CHOICE_KEY = "add_choice"
private const val NOTE_CHOICE = "note"
private const val PRODUCT_CHOICE = "product:"

/** What the amount can be set to on the watch. */
val WEAR_ADD_AMOUNTS: IntRange = 1..99

/** A leading whole number ("2 milk", "2x milk") is the amount, the rest the name. */
internal fun parseSpokenItem(text: String): WearSpokenItem {
    val trimmed = text.trim()
    val match = LEADING_AMOUNT.matchEntire(trimmed)
    val amount = match?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in WEAR_ADD_AMOUNTS }
    return if (match != null && amount != null) {
        WearSpokenItem(amount, match.groupValues[2].trim())
    } else {
        WearSpokenItem(1, trimmed)
    }
}

private val LEADING_AMOUNT = Regex("""(\d{1,3})(?:\s*[x×])?\s+(\S[\s\S]*)""")

/** A product that matches what was said, [exact] when its whole name was said. */
internal data class WearProductMatch(val product: Product, val exact: Boolean)

/**
 * The active products whose names match [name], ignoring case and accents: exact matches first,
 * then names with a word starting with it, then names containing it, then names said within it
 * ("fresh milk" finds "Milk"); by name within each, at most [limit].
 */
internal fun matchProducts(
    products: List<Product>,
    name: String,
    limit: Int = MAX_SUGGESTIONS,
): List<WearProductMatch> {
    val query = name.normalizedForSearch()
    if (query.isEmpty()) return emptyList()
    return products.asSequence()
        .filter { it.active }
        .mapNotNull { product ->
            val normalized = product.name.normalizedForSearch()
            matchRank(normalized, query)?.let { Triple(product, normalized, it) }
        }
        .sortedWith(compareBy({ it.third }, { it.second }, { it.first.id }))
        .take(limit)
        .map { (product, _, rank) -> WearProductMatch(product, exact = rank == RANK_EXACT) }
        .toList()
}

private fun matchRank(name: String, query: String): Int? = when {
    name.isEmpty() -> null
    name == query -> RANK_EXACT
    name.startsWith(query) || " $query" in name -> RANK_WORD_START
    query in name -> RANK_CONTAINS
    " $name " in " $query " -> RANK_SAID_WITHIN
    else -> null
}

/** The page for what was entered, with the products the catalog has for it. */
internal fun wearAddState(
    input: WearAddInput,
    catalog: WearAddCatalog,
    language: String,
    decimalSeparator: Char,
): WearAddState {
    val spoken = parseSpokenItem(input.text)
    val matches = matchProducts(catalog.products, spoken.name)
    val ids = matches.map { it.product.id }.toSet()
    val chosen = input.chosen?.takeIf { it !is WearAddChoice.Product || it.productId in ids }
    val choice = chosen ?: when {
        // Saying the name of exactly one product, or of none, leaves nothing to choose
        matches.count { it.exact } == 1 -> WearAddChoice.Product(matches.first().product.id)
        matches.isEmpty() -> WearAddChoice.Note
        else -> null
    }
    val units = catalog.units.associateBy { it.id }
    val stock = catalog.stock.associateBy { it.productId }
    val decimals = catalog.settings.stockDecimalPlacesAmounts
    val product = (choice as? WearAddChoice.Product)?.let { chosenProduct ->
        matches.first { it.product.id == chosenProduct.productId }.product
    }
    return WearAddState(
        text = input.text,
        amount = input.amount,
        unit = product?.purchaseUnitId()?.let { units[it] }
            ?.nameFor(input.amount.toDouble(), language),
        suggestions = matches.map { match ->
            val amount = stock[match.product.id]?.amount?.takeIf { it > 0 }
            WearProductSuggestion(
                productId = match.product.id,
                name = match.product.name,
                stock = amount?.let {
                    listOfNotNull(
                        formatDecimal(it, decimals, decimalSeparator),
                        match.product.quIdStock?.let { id -> units[id] }?.nameFor(it, language),
                    ).joinToString(" ")
                },
            )
        },
        choice = choice,
    )
}

// Grocy's "Add to shopping list" opens in the purchase unit
private fun Product.purchaseUnitId(): Int? = quIdPurchase ?: quIdStock

private const val MAX_SUGGESTIONS = 5
private const val RANK_EXACT = 0
private const val RANK_WORD_START = 1
private const val RANK_CONTAINS = 2
private const val RANK_SAID_WITHIN = 3
private const val STOP_TIMEOUT_MILLIS = 5_000L

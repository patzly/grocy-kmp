package com.patrickzedler.grocy.feature.recipes.impl.list

import com.patrickzedler.grocy.core.forms.UserfieldCell
import com.patrickzedler.grocy.core.forms.textOf
import com.patrickzedler.grocy.core.forms.userfieldCells
import com.patrickzedler.grocy.core.forms.userfieldTextOrder
import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.model.recipes.Recipe
import com.patrickzedler.grocy.core.model.recipes.RecipeField
import com.patrickzedler.grocy.core.model.recipes.RecipeFulfillment
import com.patrickzedler.grocy.core.model.recipes.RecipeGrouping
import com.patrickzedler.grocy.core.model.recipes.RecipeStatus
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.text.FuzzySearch

/** A row of Grocy's recipes table, a card of its gallery. */
internal data class RecipeListItem(
    val id: Int,
    val name: String,
    val desiredServings: Double,
    /** Null until the server computed it. */
    val dueScore: Int?,
    /** Null until the server computed it. */
    val status: RecipeStatus?,
    val missingProductsCount: Int,
    val pictureFileName: String?,
    /** The userfields Grocy shows as table columns, those with a value. */
    val userfields: List<UserfieldCell>,
) {
    /** Something is missing, so Grocy's "Put missing products on shopping list" can run. */
    val missesProducts: Boolean
        get() = status != null && status != RecipeStatus.ENOUGH_IN_STOCK
}

/** What a group of the list is titled by, the value of the column it is grouped by. */
internal sealed interface RecipeGroupTitle {
    data class Servings(val servings: Double) : RecipeGroupTitle

    data class DueScore(val score: Int) : RecipeGroupTitle

    data class Status(val status: RecipeStatus) : RecipeGroupTitle

    /** The text of a userfield column. */
    data class Text(val text: String) : RecipeGroupTitle

    /** Rows without a value, last like Grocy's empty group. */
    data object None : RecipeGroupTitle
}

/** The recipes of one group; [title] is null while the list is not grouped. */
internal data class RecipeGroup(val title: RecipeGroupTitle?, val items: List<RecipeListItem>)

internal data class RecipeSort(val column: TableColumn<RecipeField>, val ascending: Boolean) {
    constructor(field: RecipeField, ascending: Boolean) : this(TableColumn.Own(field), ascending)
}

/** Grocy's status filter of the recipes; null shows all. */
internal data class RecipesFilter(val status: RecipeStatus? = null) {
    val isActive: Boolean
        get() = status != null
}

/** The list as built for the screen. */
internal data class RecipeListResult(
    val groups: List<RecipeGroup>,
    /** Recipes per status before the status filter, for its menu. */
    val statusCounts: Map<RecipeStatus, Int>,
)

/**
 * The fields besides the name the server's features and its userfields ([hasUserfieldColumns])
 * offer; Grocy's status needs the stock.
 */
internal fun availableFields(
    config: ServerConfig,
    hasUserfieldColumns: Boolean,
): List<RecipeField> = listOfNotNull(
    RecipeField.DESIRED_SERVINGS,
    RecipeField.DUE_SCORE,
    RecipeField.REQUIREMENTS_FULFILLED.takeIf { config.stock },
    RecipeField.USERFIELDS.takeIf { hasUserfieldColumns },
    RecipeField.PICTURE,
)

/**
 * What the list can be sorted by: the name and the shown fields, but not the picture, each of
 * the [userfieldColumns] for itself.
 */
internal fun sortColumns(
    shown: List<RecipeField>,
    userfieldColumns: List<Userfield>,
): List<TableColumn<RecipeField>> {
    val own = listOf(RecipeField.NAME) +
        shown.filter { it != RecipeField.PICTURE && it != RecipeField.USERFIELDS }
    val userfields = userfieldColumns.takeIf { RecipeField.USERFIELDS in shown }.orEmpty()
    return own.map { TableColumn.Own(it) } + userfields.map { TableColumn.OfUserfield(it.name) }
}

/** Grocy's groupable columns the server's features offer, "None" first, [userfieldColumns] last. */
internal fun availableGroupings(
    config: ServerConfig,
    userfieldColumns: List<Userfield>,
): List<TableColumn<RecipeGrouping>> = listOfNotNull(
    RecipeGrouping.NONE,
    RecipeGrouping.DESIRED_SERVINGS,
    RecipeGrouping.DUE_SCORE,
    RecipeGrouping.REQUIREMENTS_FULFILLED.takeIf { config.stock },
).map { TableColumn.Own(it) } + userfieldColumns.map { TableColumn.OfUserfield(it.name) }

/** Grocy's default order, by name. */
internal val DefaultSort = RecipeSort(RecipeField.NAME, ascending = true)

/** The [chosen] order while its column is shown, otherwise Grocy's default. */
internal fun effectiveSort(
    chosen: RecipeSort,
    shown: List<RecipeField>,
    userfieldColumns: List<Userfield>,
): RecipeSort = if (chosen.column in sortColumns(shown, userfieldColumns)) chosen else DefaultSort

/**
 * Grocy's recipes page: [recipes] joined with what the server computed for them, filtered by
 * status and [query] (fuzzy, the name, an ingredient's product or a userfield of the
 * [userfieldColumns] like Grocy's search), sorted like a click on a column header (ties by name)
 * and grouped by a column.
 */
internal fun buildRecipeList(
    recipes: List<Recipe>,
    fulfillment: List<RecipeFulfillment>,
    filter: RecipesFilter,
    sort: RecipeSort,
    grouping: TableColumn<RecipeGrouping>,
    query: String,
    userfieldColumns: List<Userfield>,
): RecipeListResult {
    val byRecipe = fulfillment.associateBy { it.recipeId }
    val items = recipes.map { recipe ->
        val computed = byRecipe[recipe.id]
        RecipeListItem(
            id = recipe.id,
            name = recipe.name,
            desiredServings = recipe.desiredServings,
            dueScore = computed?.dueScore,
            status = computed?.status,
            missingProductsCount = computed?.missingProductsCount ?: 0,
            pictureFileName = recipe.pictureFileName,
            userfields = userfieldCells(userfieldColumns, recipe.userfields),
        )
    }.filter { item ->
        query.isBlank() || searchTexts(item, byRecipe[item.id]).any {
            FuzzySearch.score(query, it) != null
        }
    }
    val statusCounts = items.mapNotNull { it.status }.groupingBy { it }.eachCount()
    val filtered = items.filter { filter.status == null || it.status == filter.status }
    val sorted = filtered.sortedWith(comparatorOf(sort, userfieldColumns))
    val groups = if (grouping == TableColumn.Own(RecipeGrouping.NONE)) {
        listOf(RecipeGroup(title = null, items = sorted)).filter { it.items.isNotEmpty() }
    } else {
        sorted.groupBy { groupTitleOf(it, grouping) }
            .map { (title, items) -> RecipeGroup(title, items) }
            .sortedWith(groupOrder(grouping, userfieldColumns))
    }
    return RecipeListResult(groups, statusCounts)
}

/** What the search finds a recipe by: its name, its ingredients' products and its userfields. */
private fun searchTexts(item: RecipeListItem, fulfillment: RecipeFulfillment?): List<String> =
    listOf(item.name) + fulfillment?.productNames?.split(',').orEmpty() +
        item.userfields.map { it.text }

/** How the userfield column [name] orders its texts. */
private fun textOrder(name: String, userfieldColumns: List<Userfield>): Comparator<String> =
    userfieldTextOrder(userfieldColumns.firstOrNull { it.name == name })

private fun comparatorOf(
    sort: RecipeSort,
    userfieldColumns: List<Userfield>,
): Comparator<RecipeListItem> {
    val byName = compareBy<RecipeListItem> { it.name.lowercase() }
    val field = when (val column = sort.column) {
        is TableColumn.Own -> column.column
        is TableColumn.OfUserfield -> {
            fun value(item: RecipeListItem) = item.userfields.textOf(column.name)
            val byText = compareBy<RecipeListItem, String>(
                textOrder(column.name, userfieldColumns),
            ) { value(it).orEmpty() }
            // Recipes without a value last either way
            return compareBy<RecipeListItem> { value(it) == null }
                .then(if (sort.ascending) byText else byText.reversed())
                .then(byName)
        }
    }
    val byField: Comparator<RecipeListItem> = when (field) {
        // Not sortable, see sortColumns
        RecipeField.NAME, RecipeField.PICTURE, RecipeField.USERFIELDS -> byName
        RecipeField.DESIRED_SERVINGS -> compareBy { it.desiredServings }
        // Not computed yet sorts last either way
        RecipeField.DUE_SCORE -> compareBy(nullsLast()) { it.dueScore }
        // Grocy sorts the column by the missing ingredients
        RecipeField.REQUIREMENTS_FULFILLED ->
            compareBy<RecipeListItem, Int?>(nullsLast()) { it.status?.ordinal }
                .thenBy { it.missingProductsCount }
    }
    val ordered = if (sort.ascending) byField else byField.reversed()
    return ordered.then(byName)
}

private fun groupTitleOf(
    item: RecipeListItem,
    grouping: TableColumn<RecipeGrouping>,
): RecipeGroupTitle {
    val title = when (grouping) {
        is TableColumn.OfUserfield ->
            item.userfields.textOf(grouping.name)?.let { RecipeGroupTitle.Text(it) }
        is TableColumn.Own -> when (grouping.column) {
            RecipeGrouping.NONE -> null
            RecipeGrouping.DESIRED_SERVINGS -> RecipeGroupTitle.Servings(item.desiredServings)
            RecipeGrouping.DUE_SCORE -> item.dueScore?.let { RecipeGroupTitle.DueScore(it) }
            RecipeGrouping.REQUIREMENTS_FULFILLED ->
                item.status?.let { RecipeGroupTitle.Status(it) }
        }
    }
    return title ?: RecipeGroupTitle.None
}

/** Groups in the order of their column's values, "None" last. */
private fun groupOrder(
    grouping: TableColumn<RecipeGrouping>,
    userfieldColumns: List<Userfield>,
): Comparator<RecipeGroup> = when (grouping) {
    is TableColumn.Own -> compareBy(nullsLast()) { it.title?.let(::groupNumber) }
    is TableColumn.OfUserfield ->
        compareBy(nullsLast(textOrder(grouping.name, userfieldColumns))) {
            (it.title as? RecipeGroupTitle.Text)?.text
        }
}

/** The number a group is ordered by, null for texts and "None". */
private fun groupNumber(title: RecipeGroupTitle): Double? = when (title) {
    is RecipeGroupTitle.Servings -> title.servings
    is RecipeGroupTitle.DueScore -> title.score.toDouble()
    is RecipeGroupTitle.Status -> title.status.ordinal.toDouble()
    is RecipeGroupTitle.Text, RecipeGroupTitle.None -> null
}

package com.patrickzedler.grocy.core.model.recipes

import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import kotlinx.serialization.Serializable

/**
 * The columns of Grocy's recipes table, in its order, then the picture of its gallery, which
 * the list shows at an item's end too.
 */
enum class RecipeField {
    NAME,
    DESIRED_SERVINGS,
    DUE_SCORE,
    REQUIREMENTS_FULFILLED,

    /** The recipes' userfields Grocy shows as table columns. */
    USERFIELDS,
    PICTURE,
}

/** The columns Grocy's "Table options" can group the recipes by. */
enum class RecipeGrouping {
    NONE,
    DESIRED_SERVINGS,
    DUE_SCORE,
    REQUIREMENTS_FULFILLED,
}

/** Grocy's tabs of its recipes page. */
enum class RecipesView { LIST, GALLERY }

/**
 * How the user set up the recipes, kept across app starts like Grocy keeps its table options
 * and its last tab: the shown fields besides the name, grouping, sort and list or gallery. The
 * defaults are Grocy's: due score, requirements fulfilled and userfields shown, sorted by name;
 * the picture is shown too, like Grocy's gallery does.
 */
@Serializable
data class RecipesOptions(
    val fields: Set<RecipeField> = DEFAULT_FIELDS,
    val grouping: RecipeGrouping = RecipeGrouping.NONE,
    val sortField: RecipeField = RecipeField.NAME,
    val ascending: Boolean = true,
    val view: RecipesView = RecipesView.LIST,
    /** The userfield column it is sorted by instead of [sortField]. */
    val sortUserfield: String? = null,
    /** The userfield column it is grouped by instead of [grouping]. */
    val groupingUserfield: String? = null,
) {
    val sortColumn: TableColumn<RecipeField>
        get() = sortUserfield?.let { TableColumn.OfUserfield(it) }
            ?: TableColumn.Own(sortField)

    val groupingColumn: TableColumn<RecipeGrouping>
        get() = groupingUserfield?.let { TableColumn.OfUserfield(it) }
            ?: TableColumn.Own(grouping)

    fun withSort(
        column: TableColumn<RecipeField>,
        ascending: Boolean,
    ): RecipesOptions =
        when (column) {
            is TableColumn.Own ->
                copy(sortField = column.column, sortUserfield = null, ascending = ascending)
            is TableColumn.OfUserfield -> copy(sortUserfield = column.name, ascending = ascending)
        }

    fun withGrouping(column: TableColumn<RecipeGrouping>): RecipesOptions =
        when (column) {
            is TableColumn.Own -> copy(grouping = column.column, groupingUserfield = null)
            is TableColumn.OfUserfield -> copy(groupingUserfield = column.name)
        }

    companion object {
        val DEFAULT_FIELDS = setOf(
            RecipeField.DUE_SCORE,
            RecipeField.REQUIREMENTS_FULFILLED,
            RecipeField.USERFIELDS,
            RecipeField.PICTURE,
        )

        /** Options from their stored parts; missing or unknown values fall back to defaults. */
        fun of(
            fields: String?,
            grouping: String?,
            sortField: String?,
            ascending: String?,
            view: String?,
            sortUserfield: String? = null,
            groupingUserfield: String? = null,
        ): RecipesOptions {
            val default = RecipesOptions()
            return RecipesOptions(
                fields = fields?.let { stored ->
                    stored.split(SEPARATOR).mapNotNull { name ->
                        RecipeField.entries.firstOrNull { it.name == name }
                    }.toSet()
                } ?: default.fields,
                grouping = RecipeGrouping.entries.firstOrNull { it.name == grouping }
                    ?: default.grouping,
                sortField = RecipeField.entries.firstOrNull { it.name == sortField }
                    ?: default.sortField,
                ascending = ascending?.toBooleanStrictOrNull() ?: default.ascending,
                view = RecipesView.entries.firstOrNull { it.name == view } ?: default.view,
                sortUserfield = sortUserfield?.ifEmpty { null },
                groupingUserfield = groupingUserfield?.ifEmpty { null },
            )
        }

        /** [RecipesOptions.fields] as stored, read back by [of]. */
        fun storedFields(fields: Set<RecipeField>): String =
            fields.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name }

        private const val SEPARATOR = ","
    }
}

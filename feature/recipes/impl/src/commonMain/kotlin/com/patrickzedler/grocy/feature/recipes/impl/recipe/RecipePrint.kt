package com.patrickzedler.grocy.feature.recipes.impl.recipe

import com.patrickzedler.grocy.core.model.text.htmlToPlainText
import com.patrickzedler.grocy.core.ui.escapeHtml

/** An ingredient as Grocy prints it: its line, note and, at the end, energy and costs. */
internal data class PrintedIngredient(
    val text: String,
    val note: String?,
    val isVariableAmount: Boolean,
    val isDisabled: Boolean,
    val energy: String?,
    val costs: String?,
)

internal data class PrintedGroup(val title: String?, val ingredients: List<PrintedIngredient>)

/** A recipe of the card as printed: [facts] are the energy and costs below its name. */
internal data class PrintedRecipe(
    val name: String,
    val facts: List<String>,
    val groups: List<PrintedGroup>,
    /** Grocy's preparation as HTML. */
    val description: String?,
)

/** The headlines and marks of the printout in the app's language. */
internal data class RecipePrintTexts(
    val ingredients: String,
    val preparation: String,
    val variableAmount: String,
    val disabled: String,
)

/**
 * Grocy's printout of the recipe card (`.recipe-print`): per recipe of the card its name, energy
 * and costs, "Ingredients" by group and "Preparation"; the picture, the stock and the buttons stay
 * on the screen like in Grocy. The preparation is printed as text, no markup of the server runs.
 */
internal fun recipePrintBody(recipes: List<PrintedRecipe>, texts: RecipePrintTexts): String =
    buildString {
        recipes.forEachIndexed { index, recipe ->
            val headline = if (index == 0) "h1" else "h2"
            append("<$headline>${recipe.name.escapeHtml()}</$headline>\n")
            if (recipe.facts.isNotEmpty()) {
                append("<p class=\"facts\">")
                recipe.facts.forEach { append("<span>${it.escapeHtml()}</span>") }
                append("</p>\n")
            }
            if (recipe.groups.any { it.ingredients.isNotEmpty() }) {
                append("<h3>${texts.ingredients.escapeHtml()}</h3>\n")
                recipe.groups.forEach { appendGroup(it, texts) }
            }
            val preparation = recipe.description?.let(::htmlToPlainText)?.trim()
            if (!preparation.isNullOrEmpty()) {
                append("<h3>${texts.preparation.escapeHtml()}</h3>\n")
                append("<div class=\"text\">${preparation.escapeHtml()}</div>\n")
            }
        }
    }

private fun StringBuilder.appendGroup(group: PrintedGroup, texts: RecipePrintTexts) {
    if (group.ingredients.isEmpty()) return
    group.title?.let { append("<h4>${it.escapeHtml()}</h4>\n") }
    append("<ul>\n")
    group.ingredients.forEach { ingredient ->
        append("<li>")
        if (ingredient.isDisabled) {
            append("<div class=\"small muted\">${texts.disabled.escapeHtml()}</div>")
        }
        // Grocy floats costs and energy to the end of the line
        ingredient.costs?.let { append("<span class=\"end\">${it.escapeHtml()}</span>") }
        ingredient.energy?.let { append("<span class=\"end\">${it.escapeHtml()}</span>") }
        append(ingredient.text.escapeHtml())
        if (ingredient.isVariableAmount) {
            append("<div class=\"small muted\">${texts.variableAmount.escapeHtml()}</div>")
        }
        ingredient.note?.takeIf { it.isNotBlank() }?.let {
            append("<div class=\"muted text\">${it.escapeHtml()}</div>")
        }
        append("</li>\n")
    }
    append("</ul>\n")
}

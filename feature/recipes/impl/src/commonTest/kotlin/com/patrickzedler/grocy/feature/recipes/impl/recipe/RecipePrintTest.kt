package com.patrickzedler.grocy.feature.recipes.impl.recipe

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecipePrintTest {

    private val texts = RecipePrintTexts(
        ingredients = "Ingredients",
        preparation = "Preparation",
        variableAmount = "Variable amount",
        disabled = "Disabled",
    )

    private fun ingredient(text: String, note: String? = null) = PrintedIngredient(
        text = text,
        note = note,
        isVariableAmount = false,
        isDisabled = false,
        energy = null,
        costs = null,
    )

    private val soup = PrintedRecipe(
        name = "Tomato soup",
        facts = listOf("120 kcal per serving", "Costs: 2.50 €"),
        groups = listOf(
            PrintedGroup(null, listOf(ingredient("2 Pieces Tomato"))),
            PrintedGroup("Topping", listOf(ingredient("1 Piece Basil", note = "fresh"))),
        ),
        description = "<p>Cook the tomatoes.</p>",
    )

    @Test
    fun theCardIsPrintedInGrocysOrder() {
        val body = recipePrintBody(listOf(soup), texts)

        val order = listOf(
            "Tomato soup", "120 kcal", "Costs", "Ingredients", "2 Pieces Tomato", "Topping",
            "1 Piece Basil", "fresh", "Preparation", "Cook the tomatoes.",
        ).map(body::indexOf)

        assertEquals(order.sorted(), order)
        assertFalse(-1 in order)
    }

    @Test
    fun thePreparationIsPrintedAsTextWithoutTheServersMarkup() {
        val recipe = soup.copy(description = """<p onclick="x()">Stir</p><script>evil()</script>""")

        val body = recipePrintBody(listOf(recipe), texts)

        assertFalse("<script" in body)
        assertFalse("onclick" in body)
        assertTrue("Stir" in body)
    }

    @Test
    fun namesAndNotesAreEscaped() {
        val recipe = soup.copy(
            name = "<img src=x>",
            groups = listOf(PrintedGroup(null, listOf(ingredient("A & B", note = "\"hot\"")))),
        )

        val body = recipePrintBody(listOf(recipe), texts)

        assertTrue("&lt;img src=x&gt;" in body)
        assertTrue("A &amp; B" in body)
        assertTrue("&quot;hot&quot;" in body)
    }

    @Test
    fun aRecipeWithoutIngredientsOrPreparationPrintsOnlyItsName() {
        val body = recipePrintBody(
            listOf(PrintedRecipe("Water", emptyList(), emptyList(), null)),
            texts,
        )

        assertFalse("Ingredients" in body)
        assertFalse("Preparation" in body)
    }

    @Test
    fun anIncludedRecipeFollowsUnderItsOwnName() {
        val body = recipePrintBody(listOf(soup, soup.copy(name = "Bread")), texts)

        assertTrue("<h1>Tomato soup</h1>" in body)
        assertTrue("<h2>Bread</h2>" in body)
    }
}

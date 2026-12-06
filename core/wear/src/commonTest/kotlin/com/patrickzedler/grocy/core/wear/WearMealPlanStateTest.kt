package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntryType
import com.patrickzedler.grocy.core.model.recipes.MealPlanRecipe
import com.patrickzedler.grocy.core.model.recipes.MealPlanRecipeType
import com.patrickzedler.grocy.core.model.recipes.MealPlanSection
import com.patrickzedler.grocy.core.model.recipes.Recipe
import com.patrickzedler.grocy.core.model.recipes.RecipeFulfillment
import com.patrickzedler.grocy.core.model.recipes.RecipeStatus
import com.patrickzedler.grocy.core.model.recipes.ResolvedRecipeIngredient
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.epochDayOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WearMealPlanStateTest {

    private val today = epochDayOf("2026-11-02")!!
    private val format = WearMealFormat("en", '.')
    private val data = WearMealData(
        entries = listOf(
            MealPlanEntry(
                id = 1,
                day = "2026-11-02",
                type = MealPlanEntryType.NOTE,
                note = "Lunch out",
                sectionId = 2,
            ),
            MealPlanEntry(
                id = 2,
                day = "2026-11-02",
                type = MealPlanEntryType.RECIPE,
                recipeId = 1,
                recipeServings = 4.0,
                sectionId = 3,
            ),
            MealPlanEntry(
                id = 3,
                day = "2026-11-02",
                type = MealPlanEntryType.PRODUCT,
                productId = 1,
                productAmount = 2.0,
                done = true,
            ),
            MealPlanEntry(4, "2026-11-03", MealPlanEntryType.RECIPE, recipeId = 99),
            MealPlanEntry(5, "2026-11-03", MealPlanEntryType.NOTE, note = "Leftovers"),
            MealPlanEntry(6, "2026-11-04", MealPlanEntryType.NOTE, note = "Too late"),
        ),
        sections = listOf(
            MealPlanSection(MealPlanSection.DEFAULT_ID, "", sortNumber = null),
            MealPlanSection(3, "Breakfast", sortNumber = 1, timeInfo = "08:00"),
            MealPlanSection(2, "Lunch", sortNumber = 2),
        ),
        syncStates = mapOf(3 to SyncState.FAILED),
        recipes = listOf(
            Recipe(
                id = 1,
                name = "Pancakes",
                description = "<ol><li>Mix</li><li>Fry</li></ol>",
                desiredServings = 2.0,
            ),
        ),
        mealPlanRecipes = listOf(
            MealPlanRecipe(
                id = 10,
                type = MealPlanRecipeType.SHADOW,
                name = "2026-11-02#2",
                fulfillment = fulfillment(needFulfilled = false),
            ),
        ),
        resolved = listOf(
            ingredient(1, productId = 1, amount = 1.0, stock = 3.0, quId = 2),
            ingredient(2, productId = 2, amount = 100.0, stock = 50.0, quId = 1),
            ingredient(3, productId = 2, amount = 1.0, stock = 1.0, quId = 1, variable = "A pinch"),
        ),
        products = listOf(
            Product(id = 1, name = "Milk", quIdStock = 1),
            Product(id = 2, name = "Flour", quIdStock = 1),
        ),
        units = listOf(
            QuantityUnit(id = 1, name = "Piece", namePlural = "Pieces"),
            QuantityUnit(id = 2, name = "Pack", namePlural = "Packs"),
        ),
        conversions = listOf(
            ResolvedQuantityUnitConversion(productId = 1, fromQuId = 1, toQuId = 2, factor = 0.5),
        ),
        config = ServerConfig(),
    )

    private fun fulfillment(needFulfilled: Boolean) = RecipeFulfillment(
        recipeId = 10,
        needFulfilled = needFulfilled,
        needFulfilledWithShoppingList = false,
        missingProductsCount = 1,
        costs = 0.0,
        costsPerServing = 0.0,
        calories = 0.0,
        dueScore = 0,
        productNames = "",
        pricesIncomplete = false,
    )

    private fun ingredient(
        id: Int,
        productId: Int,
        amount: Double,
        stock: Double,
        quId: Int,
        variable: String? = null,
    ) = ResolvedRecipeIngredient(
        recipeId = 1,
        ingredientId = id,
        productId = productId,
        recipeAmount = amount,
        stockAmount = stock,
        needFulfilled = stock >= amount,
        missingAmount = 0.0,
        amountOnShoppingList = 0.0,
        needFulfilledWithShoppingList = false,
        quId = quId,
        costs = 0.0,
        isNested = false,
        ingredientGroup = null,
        productGroup = null,
        childRecipeId = 1,
        note = null,
        variableAmount = variable,
        onlyCheckSingleUnitInStock = false,
        calories = 0.0,
        productActive = true,
        dueScore = 0,
        productIdEffective = productId,
    )

    @Test
    fun todayAndTomorrowShowTheirEntriesInTheOrderOfTheirSections() {
        val days = wearMealPlanDays(data, today, format)

        assertEquals(listOf(WearMealDay.TODAY, WearMealDay.TOMORROW), days.map { it.day })
        assertEquals(
            listOf(
                null to listOf("Milk"),
                "Breakfast" to listOf("Pancakes"),
                "Lunch" to listOf("Lunch out"),
            ),
            days[0].sections.map { section -> section.name to section.entries.map { it.title } },
        )
        assertEquals("08:00", days[0].sections[1].time)
    }

    @Test
    fun entriesOfDeletedRecipesAreLeftOutLikeGrocyDoes() {
        val tomorrow = wearMealPlanDays(data, today, format)[1]
        val titles = tomorrow.sections.flatMap { it.entries }.map { it.title }

        assertEquals(listOf("Leftovers"), titles)
    }

    @Test
    fun eachKindOfEntryShowsWhatItPlans() {
        val entries = wearMealPlanDays(data, today, format)[0].sections.flatMap { it.entries }
            .associateBy { it.id }

        val recipe = entries.getValue(2)
        assertEquals(WearMealKind.RECIPE, recipe.kind)
        assertEquals("4", recipe.servings)
        assertEquals(RecipeStatus.NOT_ENOUGH_IN_STOCK, recipe.status)
        val product = entries.getValue(3)
        assertEquals("2 Pieces", product.amount)
        assertTrue(product.done)
        assertEquals(SyncState.FAILED, product.sync)
        assertEquals(WearMealKind.NOTE, entries.getValue(1).kind)
    }

    @Test
    fun withoutTheStockFeatureNoStatusIsShown() {
        val noStock = data.copy(config = ServerConfig(stock = false))

        val recipe = wearMealPlanDays(noStock, today, format)[0].sections[1].entries.single()

        assertNull(recipe.status)
        assertFalse(wearMealEntryDetail(noStock, 2, format)!!.canConsume)
    }

    @Test
    fun theIngredientsAreScaledToThePlannedServingsInTheirUnit() {
        val detail = wearMealEntryDetail(data, 2, format)!!

        assertEquals(
            listOf("1 Pack Milk", "200 Pieces Flour", "A pinch Flour"),
            detail.ingredients.map { it.text },
        )
        // 2 of 3 milk needed for 4 servings, 200 of 50 flour
        assertEquals(listOf(false, true, true), detail.ingredients.map { it.missing })
        assertEquals(listOf("Mix", "Fry"), detail.steps)
        assertTrue(detail.canConsume)
    }

    @Test
    fun entriesWithoutRecipeHaveNothingToCook() {
        val detail = wearMealEntryDetail(data, 1, format)!!

        assertEquals(emptyList(), detail.ingredients)
        assertEquals(emptyList(), detail.steps)
        assertFalse(detail.canConsume)
    }

    @Test
    fun listItemsAreStepsAndSoAreParagraphs() {
        val steps = cookingSteps(
            "<p>Preheat the oven.</p><ol><li>Mix <b>flour</b> and milk</li>" +
                "<li>Bake<br>for 20 minutes</li></ol><p>Enjoy &amp; share</p>",
        )

        assertEquals(
            listOf(
                "Preheat the oven.",
                "Mix flour and milk",
                "Bake\nfor 20 minutes",
                "Enjoy & share",
            ),
            steps,
        )
    }

    @Test
    fun nestedListsGiveEveryItemItsOwnStep() {
        val steps = cookingSteps("<ul><li>Dough<ul><li>Mix</li><li>Rest</li></ul></li></ul>")

        assertEquals(listOf("Dough", "Mix", "Rest"), steps)
    }

    @Test
    fun plainTextIsSplitAtBlankLines() {
        assertEquals(listOf("Mix", "Bake\nslowly"), cookingSteps("Mix\n\nBake\nslowly\n"))
    }

    @Test
    fun withoutPreparationThereAreNoSteps() {
        assertEquals(emptyList(), cookingSteps(null))
        assertEquals(emptyList(), cookingSteps("<p> </p><p>&nbsp;</p>"))
    }
}

package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Forms whose picker moves on to the next field do so only for a choice, not for a typed name
 * that matches an option on the way to a longer one, "Cucumber" before "Cucumber Lidl"
 * (issue #37): the choice comes through the picker's `onChosen`, never from its selection.
 */
class PickerChoiceTest {

    // Gradle runs host tests in the module directory
    private fun source(path: String) = File("../../feature/$path").readText()

    private val base = "src/commonMain/kotlin/com/patrickzedler/grocy/feature"

    private val forms = mapOf(
        "stock/impl/$base/stock/impl/booking/BookingScreen.kt" to "scanner::onChosen",
        "shoppinglist/impl/$base/shoppinglist/impl/ShoppingListItemScreen.kt" to
            "form.scanner::onChosen",
        "recipes/impl/$base/recipes/impl/form/RecipeFormDialogs.kt" to "scanner::onChosen",
        "recipes/impl/$base/recipes/impl/mealplan/MealPlanDialogs.kt" to "scanner::onChosen",
        "chores/impl/$base/chores/impl/ChoreTrackingScreen.kt" to "viewModel.scanner::onChosen",
        "batteries/impl/$base/batteries/impl/BatteryTrackingScreen.kt" to
            "viewModel.scanner::onChosen",
    )

    @Test
    fun everyPickerThatMovesOnDoesSoForAChoiceOnly() {
        forms.forEach { (path, chosen) ->
            assertTrue("onChosen = $chosen," in source(path), path)
        }
    }

    @Test
    fun selectingAloneNeverMovesOn() {
        val models = listOf(
            "stock/impl/$base/stock/impl/booking/BookingViewModel.kt",
            "shoppinglist/impl/$base/shoppinglist/impl/ShoppingListItemViewModel.kt",
            "recipes/impl/$base/recipes/impl/form/RecipeFormViewModel.kt",
            "recipes/impl/$base/recipes/impl/mealplan/MealPlanDialogState.kt",
            "chores/impl/$base/chores/impl/ChoreTrackingViewModel.kt",
            "batteries/impl/$base/batteries/impl/BatteryTrackingViewModel.kt",
        )
        models.forEach { path ->
            assertFalse("scanner.onChosen(" in source(path), path)
        }
    }
}

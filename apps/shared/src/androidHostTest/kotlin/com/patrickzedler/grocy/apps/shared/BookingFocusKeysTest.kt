package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A scan moves the focus and the keyboard to the amount, and only then the product's stock
 * arrives and its chips appear above it. An item of a group without a key is kept by its
 * place, so the amount would be composed anew and lose both (issue #36): every item of the
 * stock pages' product group has a key of its own.
 */
class BookingFocusKeysTest {

    // Gradle runs host tests in the module directory
    private val screen by lazy {
        File(
            "../../feature/stock/impl/src/commonMain/kotlin/com/patrickzedler/grocy/feature/" +
                "stock/impl/booking/BookingScreen.kt",
        ).readText()
    }

    private fun function(name: String) =
        screen.substringAfter("private fun $name(").substringBefore("\n}\n")

    @Test
    fun everyItemOfTheProductGroupKeepsItsStateWhenTheChipsAppear() {
        val group = function("LazyListScope.bookingForm")
            .substringAfter("segmentedGroup(key = \"product\")")
            .substringBefore("segmentedGroup(")
        val items = Regex("""(\w+Item)\(viewModel""").findAll(group).map { it.groupValues[1] }
            .toList()

        assertTrue(
            items.containsAll(listOf("productItem", "stockItem", "amountItem", "unitItem")),
            "$items",
        )
        items.forEach { name ->
            val body = function(name)
            assertTrue(
                Regex("""(fieldItem|rowItem)\(key = "[\w-]+"\)""") in body,
                "$name has no key",
            )
        }
    }

    @Test
    fun theAmountTakesTheFocusAfterAScan() {
        val amount = function("amountItem")

        assertTrue("FormFocusTarget.NEXT_FIELD && form.product != null" in amount)
    }
}

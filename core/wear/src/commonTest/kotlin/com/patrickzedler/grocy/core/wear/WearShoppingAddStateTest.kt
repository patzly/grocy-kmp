package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WearShoppingAddStateTest {

    private val products = listOf(
        Product(id = 1, name = "Milk", quIdStock = 1, quIdPurchase = 2),
        Product(id = 2, name = "Oat milk", quIdStock = 1),
        Product(id = 3, name = "Buttermilk", quIdStock = 1),
        Product(id = 4, name = "Crème fraîche", quIdStock = 1),
        Product(id = 5, name = "Milk powder", quIdStock = 1),
        Product(id = 6, name = "Old milk", quIdStock = 1, active = false),
    )
    private val catalog = WearAddCatalog(
        products = products,
        units = listOf(
            QuantityUnit(id = 1, name = "Piece", namePlural = "Pieces"),
            QuantityUnit(id = 2, name = "Pack", namePlural = "Packs"),
        ),
        stock = listOf(StockAmount(productId = 1, amount = 3.0, amountAggregated = 3.0)),
    )

    private fun state(text: String, chosen: WearAddChoice? = null) = wearAddState(
        input = WearAddInput(text, parseSpokenItem(text).amount, chosen),
        catalog = catalog,
        language = "en",
        decimalSeparator = '.',
    )

    @Test
    fun aLeadingNumberIsTheAmount() {
        assertEquals(WearSpokenItem(2, "milk"), parseSpokenItem(" 2 milk "))
        assertEquals(WearSpokenItem(3, "eggs"), parseSpokenItem("3x eggs"))
        assertEquals(WearSpokenItem(1, "milk"), parseSpokenItem("milk"))
    }

    @Test
    fun aNumberThatIsPartOfTheNameStaysInIt() {
        assertEquals(WearSpokenItem(1, "7up"), parseSpokenItem("7up"))
        assertEquals(WearSpokenItem(1, "0 milk"), parseSpokenItem("0 milk"))
        assertEquals(WearSpokenItem(1, "1,5 flour"), parseSpokenItem("1,5 flour"))
    }

    @Test
    fun exactMatchesComeFirstThenWordStartsThenContainedNames() {
        val names = matchProducts(products, "milk").map { it.product.name }

        assertEquals(listOf("Milk", "Milk powder", "Oat milk", "Buttermilk"), names)
    }

    @Test
    fun aNameSaidWithinTheTextIsFoundLast() {
        val names = matchProducts(products, "fresh milk please").map { it.product.name }

        assertEquals(listOf("Milk"), names)
    }

    @Test
    fun caseAndAccentsAreIgnored() {
        val names = matchProducts(products, "CREME FRAICHE").map { it.product.name }

        assertEquals(listOf("Crème fraîche"), names)
    }

    @Test
    fun atMostFiveProductsAreSuggested() {
        val many = (1..8).map { Product(id = it, name = "Tea $it") }

        assertEquals(5, matchProducts(many, "tea").size)
    }

    @Test
    fun theOneExactMatchIsChosenWithItsPurchaseUnitAndStock() {
        val state = state("2 Milk")

        assertEquals(WearAddChoice.Product(1), state.choice)
        assertEquals(2, state.amount)
        assertEquals("Packs", state.unit)
        assertEquals("3 Pieces", state.suggestions.first().stock)
        assertNull(state.suggestions[1].stock)
    }

    @Test
    fun withoutExactMatchNothingIsChosen() {
        val state = state("mil")

        assertNull(state.choice)
        assertNull(state.unit)
        assertEquals(4, state.suggestions.size)
    }

    @Test
    fun withoutAnyMatchOnlyTheNoteIsLeftAndChosen() {
        val state = state("2 batteries")

        assertEquals(emptyList(), state.suggestions)
        assertEquals(WearAddChoice.Note, state.choice)
        assertEquals("2 batteries", state.text)
    }

    @Test
    fun theUsersChoiceWins() {
        assertEquals(WearAddChoice.Note, state("milk", WearAddChoice.Note).choice)
        assertEquals(WearAddChoice.Product(2), state("milk", WearAddChoice.Product(2)).choice)
    }
}

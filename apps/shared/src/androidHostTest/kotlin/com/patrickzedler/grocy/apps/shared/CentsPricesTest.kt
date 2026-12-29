package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The behaviour setting "Prices without decimal separator" (issue #35) reaches every price field
 * the user types into, with Grocy's decimal places of price inputs.
 */
class CentsPricesTest {

    // Gradle runs host tests in the module directory
    private fun source(path: String) = File("../../$path").readText()

    @Test
    fun theAppProvidesTheSetting() {
        val app = source(
            "apps/shared/src/commonMain/kotlin/com/patrickzedler/grocy/apps/shared/GrocyApp.kt",
        )

        assertTrue("LocalCentsPrices provides (behavior?.centsPrices == true)" in app)
    }

    @Test
    fun everyPriceFieldIsOne() {
        val stock = "feature/stock/impl/src/commonMain/kotlin/com/patrickzedler/grocy/feature/" +
            "stock/impl"
        val booking = source("$stock/booking/BookingScreen.kt")
            .substringAfter("private fun priceItem(").substringBefore("\n}\n")
        val entry = source("$stock/stock/StockEntryDialog.kt")
            .substringAfter("state = state.price,").substringBefore("\n                    }")

        assertTrue("val decimals = options.settings.stockDecimalPlacesPricesInput" in booking)
        assertTrue("priceDecimals = decimals," in booking)
        assertTrue("priceDecimals = state.priceDecimals," in entry)
    }

    @Test
    fun thePriceFieldUsesTheSettingOnlyWithDecimalPlaces() {
        val field = source(
            "core/forms/src/commonMain/kotlin/com/patrickzedler/grocy/core/forms/" +
                "ProductFormFields.kt",
        )

        assertTrue("priceDecimals?.takeIf { LocalCentsPrices.current && it > 0 }" in field)
        assertTrue("inputTransformation = transformation," in field)
        assertTrue("CentsPriceEffect(state, centsDecimals, separator)" in field)
    }
}

package com.patrickzedler.grocy.feature.stock.api

import com.patrickzedler.grocy.core.model.stock.BookingKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.serialization.json.Json

class StockRoutesTest {

    @Test
    fun theScanMenuOffersEveryBookingInGrocysOrder() {
        val kinds = scanBookingKinds(stockLocationTracking = true)

        assertEquals(BookingKind.entries, kinds)
    }

    @Test
    fun theScanMenuHasNoTransferWithoutLocations() {
        val kinds = scanBookingKinds(stockLocationTracking = false)

        assertEquals(
            listOf(BookingKind.PURCHASE, BookingKind.CONSUME, BookingKind.INVENTORY),
            kinds,
        )
    }

    @Test
    fun aBookingRouteOfEveryKindCarriesTheScannedCode() {
        val routes = BookingKind.entries.map { bookingRoute(it, barcode = "4006381333931") }

        assertEquals(List(routes.size) { "4006381333931" }, routes.map { it.barcode })
    }

    @Test
    fun theScannedCodeIsNeitherSavedNorRestored() {
        val route = PurchaseRoute(barcode = "4006381333931")

        val saved = Json.encodeToString(PurchaseRoute.serializer(), route)
        val restored = Json.decodeFromString(PurchaseRoute.serializer(), saved)

        assertFalse("4006381333931" in saved, saved)
        assertNull(restored.barcode)
    }
}

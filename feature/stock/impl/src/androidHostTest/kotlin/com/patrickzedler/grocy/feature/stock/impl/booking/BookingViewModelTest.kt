package com.patrickzedler.grocy.feature.stock.impl.booking

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.forms.ExternalLookupResult
import com.patrickzedler.grocy.core.forms.FormFocusTarget
import com.patrickzedler.grocy.core.forms.ScannerFieldState
import com.patrickzedler.grocy.core.model.masterdata.ProductBarcode
import com.patrickzedler.grocy.core.model.stock.BookingKind
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.testing.MasterDataJson
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class BookingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val removedItems = mutableListOf<Int>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        server.respond(
            "/api/objects/product_barcodes",
            body = """{"created_object_id":77}""",
            method = HttpMethod.Post,
        )
        server.respond(
            "/api/objects/product_barcodes/77",
            body = """{"id":77,"product_id":1,"barcode":"123456"}""",
        )
        val booked = """[{"id":9,"product_id":1,"transaction_id":"tx1","stock_id":"s1"}]"""
        for (action in listOf("add", "consume", "open", "transfer", "inventory")) {
            server.respond("/api/stock/products/1/$action", body = booked, method = HttpMethod.Post)
        }
        server.respond(
            "/api/stock/products/1/locations",
            body = """[{"location_id":1,"location_name":"Fridge","amount":"3"},""" +
                """{"location_id":2,"location_name":"Pantry","amount":"0"}]""",
        )
        server.respond(
            "/api/stock/products/1/entries",
            body = """[{"id":1,"product_id":1,"amount":"1","stock_id":"a","location_id":1,""" +
                """"open":1},{"id":2,"product_id":1,"amount":"2","stock_id":"b",""" +
                """"location_id":1,"open":0}]""",
        )
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private suspend fun TestScope.viewModel(
        kind: BookingKind,
        preset: BookingPreset = BookingPreset(),
        scanner: ScannerFieldState = ScannerFieldState(hasValue = preset.productId != null),
    ): BookingViewModel {
        environment.repository.refresh()
        return BookingViewModel(
            kind = kind,
            masterData = environment.repository,
            stock = environment.stockRepository,
            preset = preset,
            removeShoppingListItem = { removedItems += it },
            today = { epochDayOf("2026-10-30")!! },
            decimalSeparator = '.',
            scanner = scanner,
        ).also { advanceUntilIdle() }
    }

    private fun body(action: String) = server
        .requestsTo("/api/stock/products/1/$action", HttpMethod.Post)
        .map { Json.parseToJsonElement((it.body as TextContent).text).jsonObject }

    @Test
    fun purchasePrefillsThePurchaseUnitAndItsLastPrice() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)

        viewModel.selectProduct(1)
        advanceUntilIdle()

        val form = viewModel.form
        // Milk is purchased in packs of 6, its last price was 1 per piece
        assertEquals(2, form.quId)
        assertEquals("6", form.price.text.toString())
        assertIs<ProductContext.Ready>(form.context)
    }

    @Test
    fun anAmountTypedAsCalculationIsBookedAsItsResult() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("1+1")
        viewModel.form.dueDate.setTextAndPlaceCursorAtEnd("2026-11-30")

        assertTrue(viewModel.book())
        advanceUntilIdle()

        // 2 packs of 6
        assertEquals(12.0, body("add").single()["amount"]!!.jsonPrimitive.double, 1e-6)
    }

    @Test
    fun purchaseBooksTheAmountAndPriceInTheStockUnit() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("2")
        viewModel.form.dueDate.setTextAndPlaceCursorAtEnd("2026-11-30")

        viewModel.events.test {
            assertTrue(viewModel.book())
            advanceUntilIdle()

            val event = awaitItem()
            assertIs<BookingEvent.Booked>(event)
            assertEquals("tx1", event.transactionId)
            assertEquals(12.0, event.amount, 1e-6)
            cancelAndIgnoreRemainingEvents()
        }
        val body = body("add").single()
        assertEquals(12.0, body["amount"]!!.jsonPrimitive.double, 1e-6)
        assertEquals(1.0, body["price"]!!.jsonPrimitive.double, 1e-6)
        assertEquals("2026-11-30", body["best_before_date"]!!.jsonPrimitive.content)
        // The form is ready for the next product
        assertNull(viewModel.form.product)
    }

    @Test
    fun theMessageTellsTheStockAmountTheServerHasAfterTheBooking() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("2")
        viewModel.form.dueDate.setTextAndPlaceCursorAtEnd("2026-11-30")
        // Someone else purchased too: the 3 pieces before plus 12 would be 15
        server.respond(
            "/api/stock/products/1",
            body = MasterDataJson.MILK_DETAILS
                .replace(""""stock_amount":"3"""", """"stock_amount":"20""""),
        )

        viewModel.events.test {
            viewModel.book()
            advanceUntilIdle()

            val event = awaitItem()
            assertIs<BookingEvent.Booked>(event)
            assertEquals(20.0, event.stockAmount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun aStockAmountTheServerDoesNotTellLeavesTheMessageWithoutIt() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("1")
        server.respond("/api/stock/products/1", status = HttpStatusCode.InternalServerError)

        viewModel.events.test {
            viewModel.book()
            advanceUntilIdle()

            val event = awaitItem()
            assertIs<BookingEvent.Booked>(event)
            assertNull(event.stockAmount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun purchaseWithoutAmountIsNotSent() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.selectProduct(1)
        advanceUntilIdle()

        assertFalse(viewModel.book())

        assertIs<BookingError.InvalidAmount>(viewModel.form.errors[BookingField.AMOUNT])
        assertTrue(body("add").isEmpty())
    }

    @Test
    fun consumePrefillsTheLocationWithStock() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)

        viewModel.selectProduct(1)
        advanceUntilIdle()

        assertEquals(1, viewModel.form.locationId)
        assertEquals("1", viewModel.form.amount.text.toString())
    }

    @Test
    fun consumeBooksAtTheLocationAndRefusesMoreThanItHas() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("4")

        assertFalse(viewModel.book())
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("2")
        assertTrue(viewModel.book())
        advanceUntilIdle()

        val body = body("consume").single()
        assertEquals(2.0, body["amount"]!!.jsonPrimitive.double)
        assertEquals(1, body["location_id"]!!.jsonPrimitive.int)
    }

    @Test
    fun aStockEntrysGrocycodeChoosesTheWholeEntry() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)

        viewModel.onCode("grcy:p:1:b", scanMode = false)
        advanceUntilIdle()

        assertTrue(viewModel.form.useSpecificEntry)
        assertEquals("b", viewModel.form.stockId)
        assertEquals("2", viewModel.form.amount.text.toString())
    }

    @Test
    fun emptyPageStartsInTheProductField() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)

        assertEquals(FormFocusTarget.CODE_FIELD, viewModel.scanner.focusTarget)
        assertFalse(viewModel.scanner.isOpen)
    }

    @Test
    fun pageOfAScannerUserStartsWithTheScanner() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.CONSUME,
            scanner = ScannerFieldState(rememberedOpen = true),
        )

        assertTrue(viewModel.scanner.isOpen)
        assertNull(viewModel.scanner.focusTarget)
    }

    @Test
    fun presetProductGoesOnWithTheAmountWithoutScanner() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.CONSUME,
            BookingPreset(productId = 1),
            ScannerFieldState(rememberedOpen = true, hasValue = true),
        )

        assertFalse(viewModel.scanner.isOpen)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun scanGoesOnWithTheAmountAndTheNextBookingScansAgain() = runTest(dispatcher) {
        val remembered = mutableListOf<Boolean>()
        val viewModel = viewModel(
            BookingKind.CONSUME,
            scanner = ScannerFieldState(true, { remembered += it }),
        )

        viewModel.onScanned("grcy:p:1")
        advanceUntilIdle()
        assertFalse(viewModel.scanner.isOpen)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.scanner.focusTarget)
        viewModel.scanner.onFocusHandled()

        viewModel.book()
        advanceUntilIdle()

        assertTrue(viewModel.scanner.isOpen)
        assertNull(viewModel.scanner.focusTarget)
        assertTrue(remembered.isEmpty())
    }

    @Test
    fun openedToScanAKeyboardUserScansEveryBookingWithoutItBeingRemembered() =
        runTest(dispatcher) {
            val remembered = mutableListOf<Boolean>()
            val viewModel = viewModel(
                BookingKind.CONSUME,
                scanner = ScannerFieldState(false, { remembered += it }, opensScanner = true),
            )
            assertTrue(viewModel.scanner.isOpen)

            viewModel.onScanned("grcy:p:1")
            advanceUntilIdle()
            viewModel.scanner.onFocusHandled()
            viewModel.book()
            advanceUntilIdle()

            assertTrue(viewModel.scanner.isOpen)
            assertTrue(remembered.isEmpty())
        }

    @Test
    fun keyboardUserGoesBackToTheProductFieldAfterBooking() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        viewModel.scanner.onFocusHandled()
        viewModel.selectProduct(1)
        advanceUntilIdle()

        viewModel.book()
        advanceUntilIdle()

        assertFalse(viewModel.scanner.isOpen)
        assertEquals(FormFocusTarget.CODE_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun productChosenFromTheFocusedFieldGoesOnWithTheAmount() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        viewModel.scanner.onFocusHandled()
        viewModel.scanner.onFieldFocusChange(true)

        viewModel.selectProduct(1)
        viewModel.scanner.onChosen(1)

        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun productOnlyTypedStaysInTheFieldForLongerNames() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        viewModel.scanner.onFocusHandled()
        viewModel.scanner.onFieldFocusChange(true)

        // Issue #37: typing "Cucumber" on the way to "Cucumber Lidl" chooses it for the moment
        viewModel.selectProduct(1)

        assertEquals(1, viewModel.form.product?.id)
        assertNull(viewModel.scanner.focusTarget)
    }

    @Test
    fun keyboardActionWithoutProductStaysInTheField() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        viewModel.scanner.onFocusHandled()

        viewModel.goToAmount()

        assertNull(viewModel.scanner.focusTarget)
    }

    @Test
    fun aScannedCodeThisPageDoesNotOfferKeepsScanning() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.CONSUME,
            scanner = ScannerFieldState(rememberedOpen = true),
        )

        viewModel.onScanned("Old cheese")
        advanceUntilIdle()

        assertTrue(viewModel.scanner.isOpen)
    }

    @Test
    fun aGrocycodeThisPageDoesNotOfferSaysSoAndScansOn() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.CONSUME,
            scanner = ScannerFieldState(rememberedOpen = true),
        )

        viewModel.onScanned("grcy:p:3")
        advanceUntilIdle()

        assertTrue(viewModel.unknownProduct.isNotOffered)
        assertNull(viewModel.unknownProduct.input)
        assertTrue(viewModel.scanner.isOpen)
    }

    @Test
    fun turningOnScanModeOpensTheScannerAndRemembersIt() = runTest(dispatcher) {
        var remembered: Boolean? = null
        val viewModel = viewModel(
            BookingKind.CONSUME,
            scanner = ScannerFieldState(onRememberedChange = { remembered = it }),
        )

        viewModel.setScanMode(true)

        assertTrue(viewModel.scanner.isOpen)
        assertEquals(true, remembered)

        viewModel.setScanMode(false)

        assertTrue(viewModel.scanner.isOpen)
    }

    @Test
    fun aCodeScannedBeforeThePageOpenedChoosesItsProduct() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME, BookingPreset(barcode = "grcy:p:1"))

        assertEquals(1, viewModel.form.product?.id)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun anUnknownCodeScannedBeforeThePageOpenedAsksWhatItIs() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE, BookingPreset(barcode = "123456"))

        assertNull(viewModel.form.product)
        assertEquals("123456", viewModel.unknownProduct.input)
    }

    @Test
    fun anUnknownScanClosesTheScannerForTheQuestion() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.PURCHASE,
            scanner = ScannerFieldState(rememberedOpen = true),
        )

        viewModel.onScanned("123456")
        assertFalse(viewModel.scanner.isOpen)

        viewModel.dismissUnknownProduct()
        assertTrue(viewModel.scanner.isOpen)
    }

    @Test
    fun aBarcodeReaderTypesTheCodeIntoTheProductField() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)

        assertTrue(viewModel.onTextSubmitted("grcy:p:1", hasSuggestion = false))
        advanceUntilIdle()

        assertEquals(1, viewModel.form.product?.id)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun textWithASuggestionIsLeftToTheSuggestion() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)

        assertFalse(viewModel.onTextSubmitted("Mil", hasSuggestion = true))

        assertNull(viewModel.unknownProduct.input)
    }

    @Test
    fun textThatFindsNothingAsksGrocysQuestion() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)

        assertTrue(viewModel.onTextSubmitted("123456", hasSuggestion = false))

        assertEquals("123456", viewModel.unknownProduct.input)
    }

    @Test
    fun aPrefilledAmountIsSelectedSoTypingReplacesIt() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)

        viewModel.selectProduct(1)
        advanceUntilIdle()

        val amount = viewModel.form.amount
        assertEquals(TextRange(0, amount.text.length), amount.selection)
    }

    @Test
    fun onlyUnopenedStockCanBeOpened() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        val options = viewModel.options.value!!

        viewModel.form.amount.setTextAndPlaceCursorAtEnd("2")
        assertTrue(viewModel.canOpen(options))
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("3")
        assertFalse(viewModel.canOpen(options))
    }

    @Test
    fun transferNeedsBothLocations() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.TRANSFER)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("1")

        assertFalse(viewModel.book())
        assertEquals(BookingError.Required, viewModel.form.errors[BookingField.TO_LOCATION])
        viewModel.form.toLocationId = 2
        assertTrue(viewModel.book())
        advanceUntilIdle()

        val body = body("transfer").single()
        assertEquals(1, body["location_id_from"]!!.jsonPrimitive.int)
        assertEquals(2, body["location_id_to"]!!.jsonPrimitive.int)
    }

    @Test
    fun inventoryStartsWithTheStockAndNeedsAChange() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.INVENTORY)
        viewModel.selectProduct(1)
        advanceUntilIdle()

        assertEquals("3", viewModel.form.amount.text.toString())
        assertFalse(viewModel.book())
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("1")
        assertEquals(InventoryChange.Removed(2.0), viewModel.inventoryChange())
        assertTrue(viewModel.book())
        advanceUntilIdle()

        assertEquals(1.0, body("inventory").single()["new_amount"]!!.jsonPrimitive.double)
    }

    @Test
    fun aPurchaseFromTheShoppingListKnowsItsPlaceInTheWorkflow() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.PURCHASE,
            BookingPreset(
                productId = 1,
                shoppingListItemId = 5,
                shoppingListPosition = 2,
                shoppingListCount = 4,
            ),
        )

        assertEquals(ShoppingListItemPurchase(position = 2, count = 4), viewModel.shoppingListItem)
    }

    @Test
    fun otherBookingsHaveNoShoppingListHint() = runTest(dispatcher) {
        assertNull(viewModel(BookingKind.PURCHASE, BookingPreset(productId = 1)).shoppingListItem)
        assertNull(viewModel(BookingKind.CONSUME).shoppingListItem)
    }

    @Test
    fun aWarningOfGrocyIsPartOfTheBookingsOneMessage() = runTest(dispatcher) {
        server.respond(
            "/api/stock/products/1",
            body = MasterDataJson.MILK_DETAILS.trimEnd().removeSuffix("}") +
                ""","next_due_date":"2026-12-01"}""",
        )
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("2")
        viewModel.form.dueDate.setTextAndPlaceCursorAtEnd("2026-11-30")

        viewModel.events.test {
            viewModel.book()
            advanceUntilIdle()

            val event = awaitItem()
            assertIs<BookingEvent.Booked>(event)
            assertEquals(BookingNote.DueEarlier, event.note)
            expectNoEvents()
        }
    }

    @Test
    fun aShoppingListItemIsRemovedOnceItIsInStock() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.PURCHASE,
            BookingPreset(productId = 1, amount = 12.0, quId = 2, shoppingListItemId = 5),
        )
        // The item's 12 pieces as its 2 packs
        assertEquals("2", viewModel.form.amount.text.toString())
        viewModel.form.dueDate.setTextAndPlaceCursorAtEnd("2026-11-30")

        viewModel.events.test {
            viewModel.book()
            advanceUntilIdle()

            assertIs<BookingEvent.Booked>(awaitItem())
            assertEquals(BookingEvent.Done, awaitItem())
        }
        assertEquals(listOf(5), removedItems)
    }

    @Test
    fun aShoppingListPurchaseCanBeUndoneAfterItsPageClosed() = runTest(dispatcher) {
        server.respond(
            "/api/stock/transactions/t1/undo",
            HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        val viewModel = viewModel(BookingKind.PURCHASE)
        val undo = viewModel.undoLater("t1")
        viewModel.viewModelScope.cancel()

        assertNull(undo())
        val undos =
            environment.server.requestsTo("/api/stock/transactions/t1/undo", HttpMethod.Post)
        assertEquals(1, undos.size)
    }

    @Test
    fun theShoppingListItemsAmountStaysForASubProductChosenInstead() = runTest(dispatcher) {
        val viewModel = viewModel(
            BookingKind.PURCHASE,
            BookingPreset(productId = 4, amount = 12.0, quId = 2, shoppingListItemId = 5),
        )

        viewModel.selectProduct(1)
        advanceUntilIdle()

        // Like Grocy's flow, the item's 12 pieces as 2 packs of the chosen product
        assertEquals(1, viewModel.form.product?.id)
        assertEquals("2", viewModel.form.amount.text.toString())
    }

    @Test
    fun unknownBarcodesAreAddedToTheChosenProductWithTheBooking() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)

        viewModel.onCode("123456", scanMode = false)
        assertEquals("123456", viewModel.unknownProduct.input)
        viewModel.unknownProduct.addAsBarcode()
        viewModel.onBarcodeAssigned()
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("1")
        viewModel.form.dueDate.setTextAndPlaceCursorAtEnd("2026-11-30")
        viewModel.book()
        advanceUntilIdle()

        val barcode = server.requestsTo("/api/objects/product_barcodes", HttpMethod.Post)
            .single()
            .let { Json.parseToJsonElement((it.body as TextContent).text).jsonObject }
        assertEquals("123456", barcode["barcode"]!!.jsonPrimitive.content)
        assertEquals(1, barcode["product_id"]!!.jsonPrimitive.int)
        assertNull(viewModel.unknownProduct.pendingBarcode)
    }

    @Test
    fun aProductThePageDoesNotOfferShowsGrocysErrorUnderTheField() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        val key = viewModel.unknownProduct.fieldResetKey

        assertTrue(viewModel.onTextSubmitted("Old cheese", hasSuggestion = false))

        assertTrue(viewModel.unknownProduct.isNotOffered)
        assertNull(viewModel.unknownProduct.input)
        assertTrue(viewModel.unknownProduct.fieldResetKey != key)
        assertEquals(FormFocusTarget.CODE_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun choosingAProductEndsGrocysError() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.onTextSubmitted("Old cheese", hasSuggestion = false)

        viewModel.selectProduct(1)
        advanceUntilIdle()

        assertFalse(viewModel.unknownProduct.isNotOffered)
    }

    @Test
    fun aScannedProductThePageDoesNotOfferKeepsScanningWithGrocysError() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        if (!viewModel.scanner.isOpen) viewModel.scanner.toggle()

        viewModel.onScanned("Old cheese")

        assertTrue(viewModel.unknownProduct.isNotOffered)
        assertTrue(viewModel.scanner.isOpen)
    }

    @Test
    fun aProductCreatedForATypedNameIsChosenWhenItArrives() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        val products = viewModel.options.value!!.products
        assertTrue(viewModel.onTextSubmitted("Brand new", hasSuggestion = false))
        assertEquals("Brand new", viewModel.unknownProduct.input)

        val request = viewModel.unknownProduct.newProductWithName(products)
        assertEquals("Brand new", request.name)
        assertNull(viewModel.unknownProduct.pendingBarcode)
        val created = environment.repository.saveProduct(
            products.first().copy(id = MasterDataRepository.NEW_OBJECT_ID, name = "Brand new"),
        )
        advanceUntilIdle()

        assertEquals(created, viewModel.form.product?.id)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun choosingAnotherProductStopsWaitingForTheCreatedOne() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        val products = viewModel.options.value!!.products
        viewModel.onCode("Brand new", scanMode = false)
        viewModel.unknownProduct.newProductWithName(products)

        viewModel.selectProduct(1)
        advanceUntilIdle()
        environment.repository.saveProduct(
            products.first().copy(id = MasterDataRepository.NEW_OBJECT_ID, name = "Brand new"),
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.form.product?.id)
    }

    @Test
    fun consumeOnlyOffersToAssignLikeGrocy() = runTest(dispatcher) {
        assertFalse(viewModel(BookingKind.CONSUME).unknownProduct.canCreate)
        assertTrue(viewModel(BookingKind.INVENTORY).unknownProduct.canCreate)
    }

    @Test
    fun textLeftBehindForTheScannerAsksNothing() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.scanner.toggle()
        if (!viewModel.scanner.isOpen) viewModel.scanner.toggle()

        assertFalse(viewModel.onTextSubmitted("Unfinis", hasSuggestion = false))

        assertNull(viewModel.unknownProduct.input)
    }

    @Test
    fun aFoundExternalLookupOpensTheProductAndChoosesItsBarcode() = runTest(dispatcher) {
        server.respond(
            "/api/stock/barcodes/external-lookup/123456",
            HttpStatusCode.OK,
            """{"id":"1","name":"Found"}""",
        )
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.onCode("123456", scanMode = false)

        viewModel.events.test {
            viewModel.lookUpExternally()
            advanceUntilIdle()

            assertEquals(
                BookingEvent.ExternalLookup(ExternalLookupResult.Found(1)),
                awaitItem(),
            )
        }
        assertNull(viewModel.unknownProduct.input)
    }

    @Test
    fun aBarcodeOfAPurchaseKeepsItsAmountByDefault() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)

        val barcode = bookWithNewBarcode(viewModel)

        assertEquals(3.0, barcode["amount"]!!.jsonPrimitive.double)
    }

    @Test
    fun theSettingLeavesTheAmountOutOfTheBarcode() = runTest(dispatcher) {
        environment.repository.refresh()
        val viewModel = BookingViewModel(
            kind = BookingKind.PURCHASE,
            masterData = environment.repository,
            stock = environment.stockRepository,
            today = { epochDayOf("2026-05-01")!! },
            decimalSeparator = '.',
            barcodeUsesAmount = { false },
        )
        advanceUntilIdle()

        val barcode = bookWithNewBarcode(viewModel)

        assertNull(barcode["amount"]?.jsonPrimitive?.contentOrNull)
        assertNull(barcode["qu_id"]?.jsonPrimitive?.contentOrNull)
    }

    private suspend fun TestScope.bookWithNewBarcode(viewModel: BookingViewModel): JsonObject {
        viewModel.onCode("123456", scanMode = false)
        viewModel.unknownProduct.addAsBarcode()
        viewModel.onBarcodeAssigned()
        viewModel.selectProduct(1)
        advanceUntilIdle()
        viewModel.form.amount.setTextAndPlaceCursorAtEnd("3")
        viewModel.form.dueDate.setTextAndPlaceCursorAtEnd("2026-11-30")
        viewModel.book()
        advanceUntilIdle()
        return server.requestsTo("/api/objects/product_barcodes", HttpMethod.Post)
            .single()
            .let { Json.parseToJsonElement((it.body as TextContent).text).jsonObject }
    }

    @Test
    fun aProductCreatedForAnUnknownCodeIsChosenWhenItsBarcodeArrives() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)
        viewModel.onCode("123456", scanMode = false)
        viewModel.unknownProduct.newProductWithBarcode()
        advanceUntilIdle()
        assertNull(viewModel.form.product)

        environment.repository.saveProductBarcode(
            ProductBarcode(id = 0, productId = 1, barcode = "123456"),
            emptyMap(),
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.form.product?.id)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.scanner.focusTarget)
    }

    @Test
    fun anotherProductsNewBarcodeChoosesNothing() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.PURCHASE)

        environment.repository.saveProductBarcode(
            ProductBarcode(id = 0, productId = 1, barcode = "123456"),
            emptyMap(),
        )
        advanceUntilIdle()

        assertNull(viewModel.form.product)
    }

    @Test
    fun offlineProductsCannotBeBooked() = runTest(dispatcher) {
        val viewModel = viewModel(BookingKind.CONSUME)
        server.unreachable = true

        viewModel.selectProduct(1)
        advanceUntilIdle()

        assertIs<ProductContext.Failed>(viewModel.form.context)
        assertFalse(viewModel.book())
    }
}

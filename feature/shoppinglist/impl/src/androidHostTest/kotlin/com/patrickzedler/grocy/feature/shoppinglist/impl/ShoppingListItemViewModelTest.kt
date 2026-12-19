package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import app.cash.turbine.test
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.forms.FormFocusTarget
import com.patrickzedler.grocy.core.forms.ObjectField
import com.patrickzedler.grocy.core.forms.ObjectFormEvent
import com.patrickzedler.grocy.core.forms.ObjectFormLoad
import com.patrickzedler.grocy.core.testing.MasterDataJson
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ShoppingListItemViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private suspend fun TestScope.viewModel(
        id: Int? = null,
        listId: Int? = null,
        productId: Int? = null,
        unknownProductAsNote: Boolean = false,
    ): ShoppingListItemViewModel {
        environment.repository.refresh()
        environment.shoppingListRepository.refresh()
        return ShoppingListItemViewModel(
            id = id,
            presetListId = listId,
            presetProductId = productId,
            masterData = environment.repository,
            shoppingLists = environment.shoppingListRepository,
            decimalSeparator = '.',
            unknownProductAsNote = { unknownProductAsNote },
        ).also { advanceUntilIdle() }
    }

    private val ShoppingListItemViewModel.form
        get() = assertIs<ObjectFormLoad.Ready<ShoppingListItemFormState>>(load).form

    private fun createdBody() = environment.server
        .requestsTo("/api/objects/shopping_list", HttpMethod.Post).single()
        .let { Json.parseToJsonElement((it.body as TextContent).text).jsonObject }

    @Test
    fun editedItemShowsItsAmountInItsUnit() = runTest(dispatcher) {
        val viewModel = viewModel(id = 5)

        val form = viewModel.form
        assertEquals(1, form.productId)
        assertEquals(2, form.inputs.quId)
        // 6 pieces are one pack
        assertEquals("1", form.inputs.amount.text.toString())
        assertEquals("Low fat", form.inputs.note.text.toString())
        assertFalse(viewModel.hasUnsavedChanges)
    }

    @Test
    fun newItemStartsOnTheNamedListWithOne() = runTest(dispatcher) {
        val viewModel = viewModel(listId = 2)

        val form = viewModel.form
        assertEquals(2, form.inputs.listId)
        assertEquals("1", form.inputs.amount.text.toString())
        assertNull(form.productId)
        assertTrue(form.inputs.units.isEmpty())
    }

    @Test
    fun newItemFocusesTheProductOnce() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertEquals(FormFocusTarget.CODE_FIELD, viewModel.form.scanner.focusTarget)
        viewModel.form.scanner.onFocusHandled()

        assertNull(viewModel.form.scanner.focusTarget)
    }

    @Test
    fun newItemWithPresetProductGoesOnWithTheAmount() = runTest(dispatcher) {
        val viewModel = viewModel(productId = 1)

        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.form.scanner.focusTarget)
    }

    @Test
    fun editedItemGoesOnWithTheAmount() = runTest(dispatcher) {
        val viewModel = viewModel(id = 5)

        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.form.scanner.focusTarget)
    }

    @Test
    fun scanChoosesTheProductAndGoesOnWithTheAmount() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.form.scanner.toggle()

        viewModel.form.onScanned("grcy:p:1")

        assertEquals(1, viewModel.form.productId)
        assertFalse(viewModel.form.scanner.isOpen)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.form.scanner.focusTarget)
    }

    @Test
    fun anUnknownScanClosesTheScannerForGrocysQuestion() = runTest(dispatcher) {
        val viewModel = viewModel()
        if (!viewModel.form.scanner.isOpen) viewModel.form.scanner.toggle()

        viewModel.form.onScanned("unknown")

        assertEquals("unknown", viewModel.form.unknownProduct.input)
        assertFalse(viewModel.form.scanner.isOpen)
    }

    @Test
    fun anInactiveProductsNameShowsGrocysErrorInsteadOfTheQuestion() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertTrue(viewModel.form.onTextSubmitted("Old cheese", hasSuggestion = false))

        assertTrue(viewModel.form.unknownProduct.isNotOffered)
        assertNull(viewModel.form.unknownProduct.input)
        assertNull(viewModel.form.productId)
        assertEquals(FormFocusTarget.CODE_FIELD, viewModel.form.scanner.focusTarget)
    }

    @Test
    fun choosingAProductAfterwardsEndsGrocysError() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.form.onTextSubmitted("Old cheese", hasSuggestion = false)

        viewModel.form.selectProduct(1)

        assertFalse(viewModel.form.unknownProduct.isNotOffered)
    }

    @Test
    fun aTypedNameWithoutSuggestionAsksGrocysQuestion() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertTrue(viewModel.form.onTextSubmitted("Brand new", hasSuggestion = false))

        assertEquals("Brand new", viewModel.form.unknownProduct.input)
    }

    @Test
    fun aProductCreatedForTheNameIsChosenWithItsUnits() = runTest(dispatcher) {
        val viewModel = viewModel()
        val form = viewModel.form
        val template = form.products.first()
        form.onTextSubmitted("Brand new", hasSuggestion = false)
        assertEquals("Brand new", form.unknownProduct.newProductWithName(form.products).name)

        val created = environment.repository.saveProduct(
            template.copy(id = MasterDataRepository.NEW_OBJECT_ID, name = "Brand new"),
        )
        advanceUntilIdle()

        assertEquals(created, form.productId)
        assertTrue(form.products.any { it.id == created })
        assertEquals(FormFocusTarget.NEXT_FIELD, form.scanner.focusTarget)
    }

    @Test
    fun aBarcodeAddedByTheQuestionIsSavedWithTheItem() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/product_barcodes",
            body = """{"created_object_id":77}""",
            method = HttpMethod.Post,
        )
        environment.server.respond(
            "/api/objects/product_barcodes/77",
            body = """{"id":77,"product_id":1,"barcode":"123456"}""",
        )
        val viewModel = viewModel()
        val form = viewModel.form
        form.onTextSubmitted("123456", hasSuggestion = false)
        form.unknownProduct.addAsBarcode()
        form.onBarcodeAssigned()
        form.selectProduct(1)

        viewModel.save()
        advanceUntilIdle()

        val body = environment.server
            .requestsTo("/api/objects/product_barcodes", HttpMethod.Post)
            .single().let { (it.body as TextContent).text }
        assertTrue("\"barcode\":\"123456\"" in body, body)
        assertNull(form.unknownProduct.pendingBarcode)
    }

    @Test
    fun aBarcodeReaderTypesTheCodeIntoTheProductField() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertTrue(viewModel.form.onTextSubmitted("grcy:p:1", hasSuggestion = false))

        assertEquals(1, viewModel.form.productId)
        assertEquals(FormFocusTarget.NEXT_FIELD, viewModel.form.scanner.focusTarget)
    }

    @Test
    fun textThatIsNoCodeIsLeftToTheSuggestions() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertFalse(viewModel.form.onTextSubmitted("Mil", hasSuggestion = true))
    }

    @Test
    fun choosingAProductStartsWithItsPurchaseUnit() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.form.selectProduct(1)

        assertEquals(2, viewModel.form.inputs.quId)
        assertEquals("Piece", viewModel.form.inputs.stockUnit?.name)
    }

    @Test
    fun productOrNoteIsRequired() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertFalse(viewModel.save())

        assertTrue(ObjectField.PRODUCT in viewModel.errors)
        assertTrue(ObjectField.NOTE in viewModel.errors)
    }

    @Test
    fun createdItemIsSentInTheStockUnitAndClosesTheForm() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/shopping_list/${MasterDataJson.CREATED_ID}",
            body = """{"id":${MasterDataJson.CREATED_ID},"product_id":1,"amount":12,"qu_id":2}""",
        )
        val viewModel = viewModel(productId = 1)

        viewModel.events.test {
            viewModel.form.inputs.amount.setTextAndPlaceCursorAtEnd("2")
            assertTrue(viewModel.save())
            advanceUntilIdle()

            // Like Grocy's dialog a created item closes the form too
            assertEquals(ObjectFormEvent.Saved, awaitItem())
        }
        val body = createdBody()
        assertEquals(12.0, body.getValue("amount").jsonPrimitive.double, 1e-6)
        assertEquals(2, body.getValue("qu_id").jsonPrimitive.int)
        // Grocy's first list by name
        assertEquals(2, body.getValue("shopping_list_id").jsonPrimitive.int)
    }

    private fun addProductRequests() = environment.server
        .requestsTo("/api/stock/shoppinglist/add-product", HttpMethod.Post)

    private fun createRequests() = environment.server
        .requestsTo("/api/objects/shopping_list", HttpMethod.Post)

    @Test
    fun aProductOpenOnTheListAsksBeforeAnythingIsSent() = runTest(dispatcher) {
        val viewModel = viewModel(listId = 1, productId = 1)

        assertTrue(viewModel.save())
        advanceUntilIdle()

        val duplicate = viewModel.duplicate
        assertEquals("Milk", duplicate?.productName)
        // 6 pieces are one pack
        assertEquals("1", duplicate?.amount)
        assertEquals(2, duplicate?.unit?.unit?.id)
        assertFalse(viewModel.isSaving)
        assertTrue(createRequests().isEmpty() && addProductRequests().isEmpty())
    }

    @Test
    fun addingTheAmountPutsItOntoTheItemAndClosesTheForm() = runTest(dispatcher) {
        val viewModel = viewModel(listId = 1, productId = 1)

        viewModel.events.test {
            viewModel.save()
            advanceUntilIdle()
            viewModel.answerDuplicate(adds = true)
            advanceUntilIdle()

            assertEquals(ObjectFormEvent.Saved, awaitItem())
        }
        assertNull(viewModel.duplicate)
        assertEquals(1, addProductRequests().size)
        assertTrue(createRequests().isEmpty())
    }

    @Test
    fun addingSeparatelyCreatesAnItemOfItsOwn() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/shopping_list/${MasterDataJson.CREATED_ID}",
            body = """{"id":${MasterDataJson.CREATED_ID},"product_id":1,"amount":6,"qu_id":2}""",
        )
        val viewModel = viewModel(listId = 1, productId = 1)
        viewModel.save()
        advanceUntilIdle()

        viewModel.answerDuplicate(adds = false)
        advanceUntilIdle()

        assertEquals(1, createRequests().size)
        assertTrue(addProductRequests().isEmpty())
    }

    @Test
    fun dismissingTheQuestionGoesBackToTheForm() = runTest(dispatcher) {
        val viewModel = viewModel(listId = 1, productId = 1)
        viewModel.save()
        advanceUntilIdle()

        viewModel.dismissDuplicate()
        viewModel.save()
        advanceUntilIdle()

        // Nothing was answered, so it asks again
        assertEquals("Milk", viewModel.duplicate?.productName)
        assertTrue(createRequests().isEmpty() && addProductRequests().isEmpty())
    }

    @Test
    fun aDoneItemAsksNothing() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/shopping_list",
            body = """[{"id":5,"product_id":1,"shopping_list_id":1,"amount":6,"done":1}]""",
        )
        environment.server.respond(
            "/api/objects/shopping_list",
            body = """{"created_object_id":${MasterDataJson.CREATED_ID}}""",
            method = HttpMethod.Post,
        )
        val viewModel = viewModel(listId = 1, productId = 1)

        viewModel.save()
        advanceUntilIdle()

        assertNull(viewModel.duplicate)
        assertEquals(1, createRequests().size)
    }

    @Test
    fun anEditedItemIsNoDuplicateOfItself() = runTest(dispatcher) {
        val viewModel = viewModel(id = 5)

        viewModel.events.test {
            viewModel.save()
            advanceUntilIdle()

            assertEquals(ObjectFormEvent.Saved, awaitItem())
        }
        assertNull(viewModel.duplicate)
    }

    @Test
    fun noteOnlyItemHasNoUnit() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/shopping_list/${MasterDataJson.CREATED_ID}",
            body = """{"id":${MasterDataJson.CREATED_ID},"note":"Nails","amount":3}""",
        )
        val viewModel = viewModel()

        viewModel.form.inputs.note.setTextAndPlaceCursorAtEnd("Nails")
        viewModel.form.inputs.amount.setTextAndPlaceCursorAtEnd("3")
        viewModel.save()
        advanceUntilIdle()

        val body = createdBody()
        assertEquals(JsonNull, body.getValue("product_id"))
        assertEquals(JsonNull, body.getValue("qu_id"))
        assertEquals(3.0, body.getValue("amount").jsonPrimitive.double)
    }

    @Test
    fun savingOfflineReportsIt() = runTest(dispatcher) {
        val viewModel = viewModel(id = 5)
        environment.server.unreachable = true

        viewModel.events.test {
            viewModel.form.inputs.note.setTextAndPlaceCursorAtEnd("Skimmed")
            viewModel.save()
            advanceUntilIdle()

            assertEquals(ObjectFormEvent.Offline, awaitItem())
        }
    }

    private fun ShoppingListItemFormState.typeUnknownProduct(text: String) {
        isProductUnmatched = true
        unmatchedProductText = text
    }

    @Test
    fun anUnknownProductIsRefusedWithoutTheSetting() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.form.typeUnknownProduct("Zucchini")

        assertFalse(viewModel.save())
    }

    @Test
    fun anUnknownProductIsSavedAsTheNoteWithTheSetting() = runTest(dispatcher) {
        val viewModel = viewModel(unknownProductAsNote = true)
        viewModel.form.typeUnknownProduct("Zucchini")

        assertTrue(viewModel.save())
        advanceUntilIdle()

        val body = createdBody()
        assertEquals("Zucchini", body.getValue("note").jsonPrimitive.content)
        assertEquals(JsonNull, body.getValue("product_id"))
    }

    @Test
    fun aKnownProductStaysTheProductWithTheSetting() = runTest(dispatcher) {
        val viewModel = viewModel(unknownProductAsNote = true)
        viewModel.form.selectProduct(1)

        assertTrue(viewModel.save())
        advanceUntilIdle()

        assertEquals(1, createdBody().getValue("product_id").jsonPrimitive.int)
    }

    @Test
    fun theSettingAsksNothingAboutTypedText() = runTest(dispatcher) {
        val viewModel = viewModel(unknownProductAsNote = true)

        assertTrue(viewModel.form.onTextSubmitted("Zucchini", hasSuggestion = false))

        assertNull(viewModel.form.unknownProduct.input)
    }

    @Test
    fun theSettingOnlyAppliesToNewItems() = runTest(dispatcher) {
        val viewModel = viewModel(id = 5, unknownProductAsNote = true)
        viewModel.form.typeUnknownProduct("Zucchini")

        assertFalse(viewModel.save())
    }

    @Test
    fun theUnknownProductComesAboveATypedNote() {
        assertEquals("Zucchini\nOrganic", noteWithUnknownProduct("Organic", "Zucchini"))
        assertEquals("Organic", noteWithUnknownProduct("Organic", ""))
    }
}

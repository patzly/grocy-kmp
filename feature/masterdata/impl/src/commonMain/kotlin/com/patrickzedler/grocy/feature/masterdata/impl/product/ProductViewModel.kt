package com.patrickzedler.grocy.feature.masterdata.impl.product

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.masterdata.PictureChange
import com.patrickzedler.grocy.core.data.productfacts.ProductFactsRepository
import com.patrickzedler.grocy.core.data.productfacts.ProductFactsResult
import com.patrickzedler.grocy.core.data.productfacts.isLookupBarcode
import com.patrickzedler.grocy.core.forms.FieldError
import com.patrickzedler.grocy.core.forms.UserfieldError
import com.patrickzedler.grocy.core.forms.UserfieldFileTypes
import com.patrickzedler.grocy.core.forms.UserfieldInput
import com.patrickzedler.grocy.core.forms.defaultUserfieldValue
import com.patrickzedler.grocy.core.forms.ignoringServerErrors
import com.patrickzedler.grocy.core.forms.savingFiles
import com.patrickzedler.grocy.core.forms.validateUserfield
import com.patrickzedler.grocy.core.model.masterdata.Location
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.ProductBarcode
import com.patrickzedler.grocy.core.model.masterdata.ProductGroup
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.Store
import com.patrickzedler.grocy.core.model.productfacts.ProductFacts
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Choices of the form's pickers, from the database. */
internal data class ProductOptions(
    val products: List<Product>,
    val productGroups: List<ProductGroup>,
    val locations: List<Location>,
    val quantityUnits: List<QuantityUnit>,
    val stores: List<Store>,
    val barcodes: List<ProductBarcode>,
    val config: ServerConfig,
)

internal sealed interface ProductLoadState {
    data object Loading : ProductLoadState

    /** The product does not exist (anymore), e.g. deleted on the server. */
    data object NotFound : ProductLoadState

    data class Ready(
        val form: ProductFormState,
        val userfields: List<UserfieldInput>,
        val features: ProductFormFeatures,
        val decimals: Int,
        val energyUnit: String,
    ) : ProductLoadState
}

internal sealed interface ProductEvent {
    /** An existing product was saved, the screen closes like Grocy's "Save & return". */
    data object Saved : ProductEvent

    /** A new product was created; the form now edits it, so barcodes can follow. */
    data object Created : ProductEvent

    data object Offline : ProductEvent

    data class Failed(val serverMessage: String?) : ProductEvent

    /** None of the enabled databases knows the [barcode]. */
    data class FactsNotFound(val barcode: String) : ProductEvent

    /** The databases could not be asked, the form stays as it is. */
    data object FactsFailed : ProductEvent
}

/** The lookup of a new product's barcode in the open product databases. */
internal sealed interface ProductFactsState {
    data class Loading(val barcode: String) : ProductFactsState

    /** The form was filled in from [source]. */
    data class Filled(val source: String) : ProductFactsState
}

/**
 * Grocy's product form: edits the product with [productId] or creates one. Reads the
 * database, saving is online only and stores what the server saved.
 */
internal class ProductViewModel(
    productId: Int?,
    private val repository: MasterDataRepository,
    private val decimalSeparator: Char = platformDecimalSeparator(),
    /** The code a new product is created for, Grocy's "Add as new product and prefill barcode". */
    barcode: String? = null,
    /** The text a new product is named after, Grocy's "Add as new product". */
    private val presetName: String? = null,
    /**
     * A product the new one starts with, Grocy's copy without the server: unsaved until saved,
     * without its name, barcodes, picture and files.
     */
    private val copyOf: Int? = null,
    /** The server's barcode lookup just created the product, the user's presets go over it. */
    private val appliesPresets: Boolean = false,
    /** Goes back once the product is created, like Grocy's `returnto`. */
    val returnsWhenSaved: Boolean = false,
    private val productFacts: ProductFactsRepository? = null,
    private val language: String = "en",
    private val factsTexts: ProductFactsTexts = ProductFactsTexts(),
) : ViewModel() {

    /** The code that is added as barcode of the new product once it is created. */
    var pendingBarcode by mutableStateOf(barcode)
        private set

    var factsState by mutableStateOf<ProductFactsState?>(null)
        private set

    /** Whether a new product can be filled in from the databases the user turned on. */
    val canLookUpFacts: Boolean
        get() = isNew && productFacts?.isEnabled == true

    private var factsJob: Job? = null

    /** The edited product's id, [MasterDataRepository.NEW_PRODUCT_ID] until it is created. */
    var productId by mutableStateOf(productId ?: MasterDataRepository.NEW_PRODUCT_ID)
        private set

    var loadState by mutableStateOf<ProductLoadState>(ProductLoadState.Loading)
        private set

    var errors by mutableStateOf<Map<ProductField, FieldError>>(emptyMap())
        private set

    var userfieldErrors by mutableStateOf<Map<String, UserfieldError>>(emptyMap())
        private set

    var isSaving by mutableStateOf(false)
        private set

    var pictureChange by mutableStateOf<PictureChange>(PictureChange.Keep)

    private var original: Product? = null

    // The copied product: what the form does not show (and its description's HTML) comes from it
    private var template: Product? = null
    private var originalDescriptionText = ""

    // What the form showed when it was loaded or last saved, to tell unsaved changes
    private var savedValues by mutableStateOf<ProductFormValues?>(null)
    private var savedUserfields by mutableStateOf<Map<String, String?>>(emptyMap())

    private val eventChannel = Channel<ProductEvent>(Channel.BUFFERED)
    val events: Flow<ProductEvent> = eventChannel.receiveAsFlow()

    val options: StateFlow<ProductOptions?> = combine(
        repository.products,
        repository.productGroups,
        repository.locations,
        repository.quantityUnits,
        repository.stores,
        repository.productBarcodes,
        repository.serverConfig,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ProductOptions(
            products = values[0] as List<Product>,
            productGroups = values[1] as List<ProductGroup>,
            locations = values[2] as List<Location>,
            quantityUnits = values[3] as List<QuantityUnit>,
            stores = values[4] as List<Store>,
            barcodes = values[5] as List<ProductBarcode>,
            config = values[6] as ServerConfig,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isNew: Boolean
        get() = productId == MasterDataRepository.NEW_PRODUCT_ID

    /** True when the form differs from the saved product (or the presets of a new one). */
    val hasUnsavedChanges: Boolean
        get() {
            val state = loadState as? ProductLoadState.Ready ?: return false
            return state.form.values() != savedValues ||
                state.form.unmatchedChoices.isNotEmpty() ||
                state.userfields.any {
                    it.isUnmatched || savedUserfields[it.userfield.name] != it.value
                } ||
                pictureChange != PictureChange.Keep
        }

    /** The saved picture, null without one or until it is saved. */
    val pictureFileName: String?
        get() = original?.pictureFileName

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        var product = if (isNew) null else repository.product(productId).first()
        if (!isNew && product == null) {
            // Opened from a link before the products were downloaded
            try {
                repository.refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException) {
                // Not found either way
            }
            product = repository.product(productId).first()
        }
        if (!isNew && product == null) {
            loadState = ProductLoadState.NotFound
            return
        }
        val config = repository.serverConfig.first()
        val settings = repository.userSettings.first()
        val features = ProductFormFeatures.of(config)
        val decimals = settings.stockDecimalPlacesAmounts
        val stored = product?.toFormValues(decimals, decimalSeparator)
        val copied = copyOf.takeIf { isNew }
            ?.let { repository.product(it).first() }
            ?.copy(id = productId, name = "", pictureFileName = null)
        val new = newProductValues(settings.productPresets, features)
        val values = stored
            ?: (copied?.toFormValues(decimals, decimalSeparator) ?: new)
                .let { values -> presetName?.let { values.copy(name = it) } ?: values }
        original = product
        template = copied
        originalDescriptionText = values.description
        val userfields = repository.userfields(MasterDataRepository.PRODUCTS).first().map { field ->
            val default = defaultUserfieldValue(field)
            val value = when {
                product != null -> product.userfields[field.name]
                // A copy gets no files: they belong to the copied product on the server
                copied != null && field.type !in UserfieldFileTypes -> copied.userfields[field.name]
                else -> default
            }
            // The server has none of a copy's values yet, so they are sent like typed ones
            UserfieldInput(
                userfield = field,
                initial = value,
                filesEditable = true,
                stored = if (copied != null) default else value,
            )
        }
        // A copy is unsaved, like a new product typed in
        savedValues = if (copied != null) new else values
        savedUserfields = userfields.associate {
            val value = if (copied != null) defaultUserfieldValue(it.userfield) else it.value
            it.userfield.name to value
        }
        loadState = ProductLoadState.Ready(
            // Not saved yet, so they count as changes
            form = ProductFormState(
                if (appliesPresets && stored != null) {
                    stored.withPresets(settings.productPresets, features)
                } else {
                    values
                },
            ),
            userfields = userfields,
            features = features,
            decimals = decimals,
            energyUnit = config.energyUnit,
        )
        pendingBarcode?.takeIf { canLookUpFacts && isLookupBarcode(it) }?.let(::lookUpFacts)
    }

    /** Fills what is empty in the new product's form from what the databases know of [code]. */
    fun lookUpFacts(code: String) {
        val facts = productFacts ?: return
        val state = loadState as? ProductLoadState.Ready ?: return
        pendingBarcode = code
        factsState = ProductFactsState.Loading(code)
        factsJob?.cancel()
        factsJob = viewModelScope.launch {
            when (val result = facts.lookUp(code, language)) {
                is ProductFactsResult.Found -> fill(state, result.facts)
                ProductFactsResult.NotFound -> {
                    factsState = null
                    eventChannel.send(ProductEvent.FactsNotFound(code))
                }
                ProductFactsResult.Failed -> {
                    factsState = null
                    eventChannel.send(ProductEvent.FactsFailed)
                }
            }
        }
    }

    private suspend fun fill(state: ProductLoadState.Ready, found: ProductFacts) {
        val options = options.filterNotNull().first()
        var filledEnergy = found.fillInto(
            form = state.form,
            options = options,
            texts = factsTexts,
            decimals = state.decimals,
            decimalSeparator = decimalSeparator,
        )
        if (pictureChange == PictureChange.Keep && pictureFileName == null) {
            productFacts?.picture(found)?.let { bytes ->
                pictureChange = PictureChange.Replace(bytes, "${found.barcode}.jpg")
            }
        }
        factsState = ProductFactsState.Filled(found.source.title)
        // Energy is per stock unit: it follows the unit until the user types their own
        snapshotFlow { state.form.quIdStock }.collect { quId ->
            if (state.form.calories.text.toString() != filledEnergy) return@collect
            val energy = found.energyText(
                options.quantityUnits,
                quId,
                state.decimals,
                decimalSeparator,
            ) ?: return@collect
            state.form.calories.setTextAndPlaceCursorAtEnd(energy)
            filledEnergy = energy
        }
    }

    /** Products that can be the parent: active ones without a parent, not this one. */
    fun parentCandidates(options: ProductOptions): List<Product> = options.products.filter {
        it.active && it.parentProductId == null && it.id != productId
    }

    /** True when other products use this one as parent; then it cannot get a parent itself. */
    fun hasSubProducts(options: ProductOptions): Boolean =
        !isNew && options.products.any { it.parentProductId == productId }

    /** The min. stock amount belongs to the parent when it accumulates its sub products. */
    fun isMinStockEditable(options: ProductOptions, parentId: Int?): Boolean =
        options.products.firstOrNull { it.id == parentId }
            ?.cumulateMinStockAmountOfSubProducts != true

    /**
     * The product a scanned [code] stands for: a grocycode ("grcy:p:12") or a barcode of a
     * product; null if none is known.
     */
    fun productForCode(options: ProductOptions, code: String): Product? {
        val id = GROCYCODE.matchEntire(code.trim())?.groupValues?.get(1)?.toIntOrNull()
            ?: options.barcodes.firstOrNull { it.barcode == code.trim() }?.productId
        return options.products.firstOrNull { it.id == id }
    }

    /** Saves the form; false when nothing is sent because the input is invalid. */
    fun save(): Boolean {
        val state = loadState as? ProductLoadState.Ready ?: return false
        val options = options.value ?: return false
        if (isSaving) return true
        val values = state.form.values()
        errors = values.validate(
            features = state.features,
            decimals = state.decimals,
            minStockEditable = isMinStockEditable(options, values.parentProductId),
        )
        userfieldErrors = state.userfields.mapNotNull { input ->
            validateUserfield(input.userfield, input.value)?.let { input.userfield.name to it }
        }.toMap()
        // Pickers with text that names no option show their own error
        val hasUnmatchedChoices = state.form.unmatchedChoices.isNotEmpty() ||
            state.userfields.any { it.isUnmatched }
        if (errors.isNotEmpty() || userfieldErrors.isNotEmpty() || hasUnmatchedChoices) {
            return false
        }

        val product = values.toProduct(
            id = productId,
            original = original ?: template,
            originalDescriptionText = originalDescriptionText,
            features = state.features,
        )
        val changedUserfields = state.userfields.filter { it.isChanged }
            .associate { it.userfield.name to it.value }
        isSaving = true
        viewModelScope.launch {
            val event = try {
                val wasNew = isNew
                val id = state.userfields.savingFiles(repository) {
                    repository.saveProduct(product, changedUserfields, pictureChange)
                }
                val saved = repository.product(id).first()
                if (wasNew && saved != null) {
                    productId = id
                    original = saved
                    template = null
                    originalDescriptionText = values.description
                    pictureChange = PictureChange.Keep
                    savedValues = values
                    savedUserfields = state.userfields.associate { it.userfield.name to it.value }
                    factsJob?.cancel()
                    savePendingBarcode(id) ?: ProductEvent.Created
                } else {
                    ProductEvent.Saved
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException.Unreachable) {
                ProductEvent.Offline
            } catch (e: GrocyApiException.HttpError) {
                ProductEvent.Failed(e.serverMessage)
            } catch (_: GrocyApiException) {
                ProductEvent.Failed(null)
            }
            isSaving = false
            eventChannel.send(event)
        }
        return true
    }

    /** The code the product was created for; the event of a failure, which keeps the product. */
    private suspend fun savePendingBarcode(id: Int): ProductEvent? {
        val code = pendingBarcode ?: return null
        pendingBarcode = null
        return try {
            repository.saveProductBarcode(ProductBarcode(0, id, code), emptyMap())
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: GrocyApiException.Unreachable) {
            ProductEvent.Offline
        } catch (e: GrocyApiException.HttpError) {
            ProductEvent.Failed(e.serverMessage)
        } catch (_: GrocyApiException) {
            ProductEvent.Failed(null)
        }
    }

    /** The saved picture as image bytes, scaled by the server; null without one. */
    suspend fun loadPicture(maxWidth: Int): ByteArray? {
        val fileName = pictureFileName ?: return null
        return repository.productPicture(fileName, maxWidth)
    }

    /**
     * The saved picture as the product list shows it, stored for offline use; null without one
     * or when it is neither stored nor downloadable.
     */
    suspend fun thumbnail(): ByteArray? {
        val fileName = pictureFileName ?: return null
        return ignoringServerErrors { repository.productThumbnail(fileName) }
    }

    private companion object {
        val GROCYCODE = Regex("""grcy:p:(\d+)(:.*)?""")
    }
}

package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.model.masterdata.UserfieldType
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Inputs of the master data forms that can be invalid. */
enum class ObjectField {
    NAME,
    CAPTION,
    ENTITY,
    TYPE,
    CHARGE_INTERVAL,
    SORT_NUMBER,
    PERIOD_DAYS,
    PERIOD_INTERVAL,
    START_DATE,
    DUE_DATE,
    ASSIGNED_USERS,
    PRODUCT_AMOUNT,
    SHOPPING_LIST,
    PRODUCT,
    AMOUNT,
    NOTE,
    USERNAME,
    PASSWORD,
    PASSWORD_CONFIRM,
}

/** The editable state of a form, which turns into its typed [values]. */
interface ObjectFormState<V> {
    fun values(): V

    /** True while a picker's text names none of its options; the form is not saved then. */
    val hasUnmatchedChoices: Boolean
        get() = false
}

/** The loading state of an [ObjectFormViewModel]'s object. */
sealed interface ObjectFormLoad<out F> {
    data object Loading : ObjectFormLoad<Nothing>

    /** The object does not exist (anymore), e.g. deleted on the server. */
    data object NotFound : ObjectFormLoad<Nothing>

    class Ready<F>(val form: F, val userfields: List<UserfieldInput>) : ObjectFormLoad<F>
}

/** The outcome of saving an [ObjectFormViewModel], shown or acted on once. */
sealed interface ObjectFormEvent {
    /** An existing object was saved, the form closes like Grocy's "Save & return". */
    data object Saved : ObjectFormEvent

    /** A new object was created; the form now edits it. */
    data object Created : ObjectFormEvent

    data object Offline : ObjectFormEvent

    data class Failed(val serverMessage: String?) : ObjectFormEvent
}

/**
 * Grocy's form of one master data object: edits the object with [id] or creates one, filled in
 * from the object [copyOf] if given (without its files). Reads the database, saving is online
 * only and stores what the server saved. Subclasses call [start] at the end of their
 * initialization.
 */
abstract class ObjectFormViewModel<V : Any, F : ObjectFormState<V>>(
    id: Int?,
    protected val repository: MasterDataRepository,
    copyOf: Int? = null,
) : ViewModel() {

    // The object a new one starts as a copy of, only until the form starts over
    private var copyOf: Int? = copyOf.takeIf { id == null }

    /** The edited object's id, [MasterDataRepository.NEW_OBJECT_ID] until it is created. */
    var objectId by mutableStateOf(id ?: MasterDataRepository.NEW_OBJECT_ID)
        private set

    var load by mutableStateOf<ObjectFormLoad<F>>(ObjectFormLoad.Loading)
        private set

    var errors by mutableStateOf<Map<ObjectField, FieldError>>(emptyMap())
        private set

    var userfieldErrors by mutableStateOf<Map<String, UserfieldError>>(emptyMap())
        private set

    var isSaving by mutableStateOf(false)
        private set

    // What the form showed when it was loaded or last saved, to tell unsaved changes
    private var savedValues by mutableStateOf<V?>(null)
    private var savedUserfields by mutableStateOf<Map<String, String?>>(emptyMap())

    private val eventChannel = Channel<ObjectFormEvent>(Channel.BUFFERED)
    val events: Flow<ObjectFormEvent> = eventChannel.receiveAsFlow()

    val isNew: Boolean
        get() = objectId == MasterDataRepository.NEW_OBJECT_ID

    /** Userfields follow the form's own fields, so its last own field is not the last one. */
    val hasUserfields: Boolean
        get() = (load as? ObjectFormLoad.Ready)?.userfields?.isNotEmpty() == true

    /** True when the form differs from the saved object (or the defaults of a new one). */
    val hasUnsavedChanges: Boolean
        get() {
            val ready = load as? ObjectFormLoad.Ready ?: return false
            return ready.form.values() != savedValues ||
                ready.form.hasUnmatchedChoices ||
                ready.userfields.any {
                    it.isUnmatched || savedUserfields[it.userfield.name] != it.value
                }
        }

    /**
     * The form of the object [id], or of a new object without one; null if it is unknown. A copy
     * gets the form of the copied object.
     */
    protected abstract suspend fun createForm(id: Int?): F?

    /** Userfield values of the object [id] by name, also of a copy's original. */
    protected open suspend fun userfieldValues(id: Int): Map<String, String?> = emptyMap()

    /** Grocy's entity of the object's userfields, null for objects without. */
    protected open val userfieldEntity: String? = null

    /** A created object closes the form like a saved one, instead of becoming its edit form. */
    protected open val closesWhenCreated: Boolean = false

    /** A new object was created and the form stays open, before [ObjectFormEvent.Created]. */
    protected open fun onCreated() {}

    /** Downloads the objects once more, when the form opened for an object not stored. */
    protected open suspend fun refreshForUnknownObject() {
        repository.refresh()
    }

    /**
     * Whether the valid [form] has a question for the user first: it is not saved then, the
     * answer calls [save] again.
     */
    protected open suspend fun asksBeforeSaving(form: F): Boolean = false

    protected abstract fun validate(form: F): Map<ObjectField, FieldError>

    /**
     * Saves [form] as object [id] (new for [MasterDataRepository.NEW_OBJECT_ID]) with the
     * changed [userfields]; returns its id.
     *
     * @throws GrocyApiException when the server cannot be reached or rejects it.
     */
    protected abstract suspend fun save(id: Int, form: F, userfields: Map<String, String?>): Int

    protected fun start() {
        viewModelScope.launch { load() }
    }

    /** Starts over with the form of a new object, e.g. after Grocy's "Save & add another". */
    protected fun startNew() {
        objectId = MasterDataRepository.NEW_OBJECT_ID
        copyOf = null
        errors = emptyMap()
        userfieldErrors = emptyMap()
        load = ObjectFormLoad.Loading
        start()
    }

    private suspend fun load() {
        val copied = copyOf.takeIf { isNew }
        val id = objectId.takeUnless { isNew }
        val source = id ?: copied
        var form = createForm(source)
        if (source != null && form == null) {
            // Opened from a link before the objects were downloaded
            try {
                refreshForUnknownObject()
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException) {
                // Not found either way
            }
            form = createForm(source)
        }
        if (form == null) {
            load = ObjectFormLoad.NotFound
            return
        }
        val values = source?.let { userfieldValues(it) }
        val fields = userfieldEntity?.let { repository.userfields(it).first() }.orEmpty()
        val userfields = fields.map { field ->
            val default = defaultUserfieldValue(field)
            val initial = when {
                values == null -> default
                // A copy gets no files: they belong to the copied object on the server
                copied != null && field.type in UserfieldFileTypes -> default
                else -> values[field.name]
            }
            UserfieldInput(
                userfield = field,
                initial = initial,
                filesEditable = true,
                // The server has none of a copy's values yet, so they are sent like typed ones
                stored = if (copied != null) default else initial,
            )
        }
        if (copied != null) {
            // A copy is unsaved and sends every copied value, like a new object typed in
            savedValues = createForm(null)?.values()
            savedUserfields = fields.associate { it.name to defaultUserfieldValue(it) }
        } else {
            savedValues = form.values()
            savedUserfields = userfields.associate { it.userfield.name to it.value }
        }
        load = ObjectFormLoad.Ready(form, userfields)
    }

    /** Saves the form; false when nothing is sent because the input is invalid. */
    fun save(): Boolean {
        val ready = load as? ObjectFormLoad.Ready ?: return false
        if (isSaving) return true
        errors = validate(ready.form)
        userfieldErrors = ready.userfields.mapNotNull { input ->
            validateUserfield(input.userfield, input.value)?.let { input.userfield.name to it }
        }.toMap()
        // Pickers with text that names no option show their own error
        val hasUnmatchedChoices = ready.form.hasUnmatchedChoices ||
            ready.userfields.any { it.isUnmatched }
        if (errors.isNotEmpty() || userfieldErrors.isNotEmpty() || hasUnmatchedChoices) {
            return false
        }

        val changedUserfields = ready.userfields.filter { it.isChanged }
            .associate { it.userfield.name to it.value }
        isSaving = true
        viewModelScope.launch {
            if (asksBeforeSaving(ready.form)) {
                isSaving = false
                return@launch
            }
            val event = try {
                val wasNew = isNew
                val id = ready.userfields.savingFiles(repository) {
                    save(objectId, ready.form, changedUserfields)
                }
                objectId = id
                savedValues = ready.form.values()
                savedUserfields = ready.userfields.associate { it.userfield.name to it.value }
                if (wasNew && !closesWhenCreated) {
                    onCreated()
                    ObjectFormEvent.Created
                } else {
                    ObjectFormEvent.Saved
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException.Unreachable) {
                ObjectFormEvent.Offline
            } catch (e: GrocyApiException.HttpError) {
                ObjectFormEvent.Failed(e.serverMessage)
            } catch (_: GrocyApiException) {
                ObjectFormEvent.Failed(null)
            }
            isSaving = false
            eventChannel.send(event)
        }
        return true
    }
}

/** Userfields whose files a copy does not take: they belong to the copied object. */
val UserfieldFileTypes = setOf(UserfieldType.FILE, UserfieldType.IMAGE)

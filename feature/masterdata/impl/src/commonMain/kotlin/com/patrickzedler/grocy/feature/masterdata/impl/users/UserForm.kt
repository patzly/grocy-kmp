package com.patrickzedler.grocy.feature.masterdata.impl.users

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.masterdata.PictureChange
import com.patrickzedler.grocy.core.forms.FieldError
import com.patrickzedler.grocy.core.forms.ObjectField
import com.patrickzedler.grocy.core.forms.ObjectFormState
import com.patrickzedler.grocy.core.forms.ObjectFormViewModel
import com.patrickzedler.grocy.core.model.User
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

/** The user form's inputs as typed; the password stays out of [toString] and so out of logs. */
internal data class UserValues(
    val username: String = "",
    val firstName: String = "",
    val lastName: String = "",
    /** Grocy's "Change password"; a new user always gets one. */
    val changePassword: Boolean = false,
    val password: String = "",
    val passwordConfirm: String = "",
    val picture: PictureChange = PictureChange.Keep,
) {
    override fun toString(): String =
        "UserValues(username=$username, changePassword=$changePassword, picture=$picture)"
}

/**
 * Checks the values like Grocy's user form: a username, and a password typed twice the same for
 * a new user or with "Change password".
 */
internal fun UserValues.validate(isNew: Boolean): Map<ObjectField, FieldError> = buildMap {
    if (username.isBlank()) put(ObjectField.USERNAME, FieldError.Required)
    if (isNew || changePassword) {
        if (password.isEmpty()) {
            put(ObjectField.PASSWORD, FieldError.Required)
        } else if (password != passwordConfirm) {
            // Shown as Grocy's "Passwords do not match"
            put(ObjectField.PASSWORD_CONFIRM, FieldError.Required)
        }
    }
}

/** The password to send: null keeps the saved one. */
internal fun UserValues.passwordToSave(isNew: Boolean): String? =
    password.takeIf { isNew || changePassword }

internal fun User.toValues(changePassword: Boolean) = UserValues(
    username = username,
    firstName = firstName.orEmpty(),
    lastName = lastName.orEmpty(),
    changePassword = changePassword,
)

@Stable
internal class UserFormState(initial: UserValues) : ObjectFormState<UserValues> {
    val username = TextFieldState(initial.username)
    val firstName = TextFieldState(initial.firstName)
    val lastName = TextFieldState(initial.lastName)
    var changePassword by mutableStateOf(initial.changePassword)
    val password = TextFieldState(initial.password)
    val passwordConfirm = TextFieldState(initial.passwordConfirm)
    var picture by mutableStateOf(initial.picture)

    override fun values() = UserValues(
        username = username.text.toString(),
        firstName = firstName.text.toString(),
        lastName = lastName.text.toString(),
        changePassword = changePassword,
        password = password.text.toString(),
        passwordConfirm = passwordConfirm.text.toString(),
        picture = picture,
    )
}

/**
 * Grocy's user form: edits user [id] or creates one. [changePassword] opens it with "Change
 * password" on and the password focused, like Grocy's `changepw` of the user menu. A user who
 * may not read the other users still edits their own account.
 */
internal class UserViewModel(
    id: Int?,
    private val changePassword: Boolean,
    repository: MasterDataRepository,
) : ObjectFormViewModel<UserValues, UserFormState>(id, repository) {

    /** The saved user, null for a new one. */
    var original by mutableStateOf<User?>(null)
        private set

    /** The logged in user's own account, which Grocy does not let delete. */
    var isOwnAccount by mutableStateOf(false)
        private set

    /** True while the password should take the focus, after "Change password" turned it on. */
    var focusPassword by mutableStateOf(false)
        private set

    // The logged in user, asked for when the users cannot be read
    private var ownUser: User? = null

    override val userfieldEntity: String = MasterDataRepository.USERS

    // Like Grocy, which returns to the users after saving
    override val closesWhenCreated: Boolean = true

    init {
        start()
    }

    override suspend fun createForm(id: Int?): UserFormState? {
        if (id == null) return UserFormState(UserValues(changePassword = true))
        val user = repository.users.first().find { it.id == id }
            ?: ownUser?.takeIf { it.id == id }
            ?: return null
        original = user
        isOwnAccount = repository.currentUserId.first() == id
        focusPassword = changePassword
        return UserFormState(user.toValues(changePassword))
    }

    override suspend fun refreshForUnknownObject() {
        try {
            repository.refreshUsers()
        } catch (e: GrocyApiException.HttpError) {
            if (e.statusCode != HTTP_FORBIDDEN) throw e
            ownUser = repository.currentUser()
        }
    }

    override suspend fun userfieldValues(id: Int): Map<String, String?> =
        original?.userfields.orEmpty()

    /** Grocy's "Change password", which turns the password fields on or off. */
    fun setChangePassword(form: UserFormState, on: Boolean) {
        form.changePassword = on
        focusPassword = on
        if (!on) {
            form.password.clearText()
            form.passwordConfirm.clearText()
        }
    }

    fun onPasswordFocused() {
        focusPassword = false
    }

    override fun validate(form: UserFormState) = form.values().validate(isNew)

    override suspend fun save(id: Int, form: UserFormState, userfields: Map<String, String?>): Int {
        val values = form.values()
        val user = (original ?: User(id, values.username, values.username)).copy(
            id = id,
            username = values.username,
            firstName = values.firstName,
            lastName = values.lastName,
        )
        return repository.saveUser(
            user = user,
            password = values.passwordToSave(isNew),
            userfields = userfields,
            picture = values.picture,
        )
    }

    /** The saved picture as Grocy scales it for [maxWidth] pixels. */
    suspend fun loadPicture(maxWidth: Int): ByteArray? =
        original?.pictureFileName?.let { repository.userPicture(it, maxWidth) }

    /** The saved picture as the form's item shows it, null when it cannot be downloaded. */
    suspend fun thumbnail(): ByteArray? {
        val fileName = original?.pictureFileName ?: return null
        return try {
            repository.userPicture(fileName, MasterDataRepository.THUMBNAIL_WIDTH)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GrocyApiException) {
            null
        }
    }

    private companion object {
        const val HTTP_FORBIDDEN = 403
    }
}

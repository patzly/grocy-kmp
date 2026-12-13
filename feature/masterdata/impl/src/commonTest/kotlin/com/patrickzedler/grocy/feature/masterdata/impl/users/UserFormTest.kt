package com.patrickzedler.grocy.feature.masterdata.impl.users

import com.patrickzedler.grocy.core.forms.FieldError
import com.patrickzedler.grocy.core.forms.ObjectField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class UserFormTest {

    @Test
    fun usernameIsRequired() {
        val values = UserValues(username = " ")

        val errors = values.validate(isNew = false)

        assertEquals(mapOf(ObjectField.USERNAME to FieldError.Required), errors)
    }

    @Test
    fun newUserNeedsAPassword() {
        val values = UserValues(username = "carol")

        val errors = values.validate(isNew = true)

        assertEquals(setOf(ObjectField.PASSWORD), errors.keys)
    }

    @Test
    fun savedUserNeedsNoPasswordWithoutChangePassword() {
        val values = UserValues(username = "bob", password = "typed")

        val errors = values.validate(isNew = false)

        assertEquals(emptyMap(), errors)
        assertNull(values.passwordToSave(isNew = false))
    }

    @Test
    fun differentConfirmationIsRefused() {
        val values = UserValues(
            username = "bob",
            changePassword = true,
            password = "a",
            passwordConfirm = "b",
        )

        val errors = values.validate(isNew = false)

        assertEquals(setOf(ObjectField.PASSWORD_CONFIRM), errors.keys)
    }

    @Test
    fun passwordStaysOutOfTheText() {
        val values = UserValues(username = "bob", password = "s3cret", passwordConfirm = "s3cret")

        assertFalse("s3cret" in values.toString())
    }
}

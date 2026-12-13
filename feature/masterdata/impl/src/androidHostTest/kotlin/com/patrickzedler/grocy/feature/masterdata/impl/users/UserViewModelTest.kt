package com.patrickzedler.grocy.feature.masterdata.impl.users

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import app.cash.turbine.test
import com.patrickzedler.grocy.core.forms.ObjectField
import com.patrickzedler.grocy.core.forms.ObjectFormEvent
import com.patrickzedler.grocy.core.forms.ObjectFormLoad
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
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class UserViewModelTest {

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
        id: Int?,
        changePassword: Boolean = false,
        refreshFirst: Boolean = true,
    ): UserViewModel {
        if (refreshFirst) environment.repository.refreshUsers()
        return UserViewModel(id, changePassword, environment.repository).also {
            advanceUntilIdle()
        }
    }

    private val UserViewModel.form: UserFormState
        get() = assertIs<ObjectFormLoad.Ready<UserFormState>>(load).form

    private fun putBody(id: Int): String =
        (environment.server.requestsTo("/api/users/$id", HttpMethod.Put).single().body
            as TextContent).text

    @Test
    fun newUserNeedsThePasswordTypedTwiceTheSame() = runTest(dispatcher) {
        val viewModel = viewModel(id = null)
        viewModel.form.username.setTextAndPlaceCursorAtEnd("carol")
        viewModel.form.password.setTextAndPlaceCursorAtEnd("s3cret")
        viewModel.form.passwordConfirm.setTextAndPlaceCursorAtEnd("s3cert")

        val sent = viewModel.save()

        assertFalse(sent)
        assertEquals(setOf(ObjectField.PASSWORD_CONFIRM), viewModel.errors.keys)
    }

    @Test
    fun newUserIsCreatedWithItsPasswordAndTheFormCloses() = runTest(dispatcher) {
        val viewModel = viewModel(id = null)
        environment.server.respond("/api/users", HttpStatusCode.NoContent, method = HttpMethod.Post)
        environment.server.respond(
            "/api/users",
            body = MasterDataJson.USERS.dropLast(1) +
                """,{"id":5,"username":"carol","display_name":"carol"}]""",
            method = HttpMethod.Get,
        )
        viewModel.form.username.setTextAndPlaceCursorAtEnd("carol")
        viewModel.form.password.setTextAndPlaceCursorAtEnd("s3cret")
        viewModel.form.passwordConfirm.setTextAndPlaceCursorAtEnd("s3cret")

        viewModel.events.test {
            viewModel.save()
            advanceUntilIdle()

            assertEquals(ObjectFormEvent.Saved, awaitItem())
        }
        val post = environment.server.requestsTo("/api/users", HttpMethod.Post).single()
        assertTrue("\"password\":\"s3cret\"" in (post.body as TextContent).text)
    }

    @Test
    fun editKeepsThePasswordWithoutChangePassword() = runTest(dispatcher) {
        val viewModel = viewModel(id = 2)
        viewModel.form.lastName.setTextAndPlaceCursorAtEnd("Builder")

        viewModel.save()
        advanceUntilIdle()

        assertTrue("\"password\":null" in putBody(2))
        assertTrue("\"last_name\":\"Builder\"" in putBody(2))
    }

    @Test
    fun changePasswordFromTheSettingsOpensWithThePasswordFocused() = runTest(dispatcher) {
        val viewModel = viewModel(id = 1, changePassword = true)

        assertTrue(viewModel.form.changePassword)
        assertTrue(viewModel.focusPassword)
        assertTrue(viewModel.isOwnAccount)
        assertFalse(viewModel.hasUnsavedChanges)
    }

    @Test
    fun changedPasswordIsSent() = runTest(dispatcher) {
        val viewModel = viewModel(id = 2)
        viewModel.setChangePassword(viewModel.form, true)
        viewModel.form.password.setTextAndPlaceCursorAtEnd("n3w")
        viewModel.form.passwordConfirm.setTextAndPlaceCursorAtEnd("n3w")

        viewModel.save()
        advanceUntilIdle()

        assertTrue("\"password\":\"n3w\"" in putBody(2))
    }

    @Test
    fun turningChangePasswordOffForgetsThePasswords() = runTest(dispatcher) {
        val viewModel = viewModel(id = 2)
        viewModel.setChangePassword(viewModel.form, true)
        viewModel.form.password.setTextAndPlaceCursorAtEnd("n3w")

        viewModel.setChangePassword(viewModel.form, false)

        assertEquals("", viewModel.form.password.text.toString())
        assertFalse(viewModel.focusPassword)
        assertFalse(viewModel.hasUnsavedChanges)
    }

    @Test
    fun ownAccountOpensWithoutThePermissionToReadUsers() = runTest(dispatcher) {
        val server = environment.server
        server.respond("/api/users", HttpStatusCode.Forbidden, """{"error_message":"No"}""")
        server.respond("/api/userfields/users/1", body = "[]")

        val viewModel = viewModel(id = 1, changePassword = true, refreshFirst = false)

        assertEquals("admin", viewModel.form.username.text.toString())
        assertEquals("Demo", viewModel.form.firstName.text.toString())
    }

    @Test
    fun otherUserIsNoOwnAccount() = runTest(dispatcher) {
        val viewModel = viewModel(id = 2)

        assertFalse(viewModel.isOwnAccount)
    }
}

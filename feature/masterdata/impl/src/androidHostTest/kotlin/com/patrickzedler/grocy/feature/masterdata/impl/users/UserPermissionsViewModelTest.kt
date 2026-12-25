package com.patrickzedler.grocy.feature.masterdata.impl.users

import app.cash.turbine.test
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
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

class UserPermissionsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        environment.server.respond(
            "/api/objects/permission_hierarchy",
            body = """[{"id":1,"name":"ADMIN","parent":null},""" +
                """{"id":2,"name":"STOCK","parent":1},""" +
                """{"id":3,"name":"STOCK_PURCHASE","parent":2}]""",
        )
        environment.server.respond("/api/users/1/permissions", body = """[{"permission_id":1}]""")
        environment.server.respond("/api/users/2/permissions", body = """[{"permission_id":3}]""")
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private suspend fun TestScope.viewModel(userId: Int): UserPermissionsViewModel {
        environment.repository.refreshUsers()
        return UserPermissionsViewModel(userId, environment.repository).also { advanceUntilIdle() }
    }

    private fun UserPermissionsViewModel.row(name: String) =
        groups.flatten().first { it.name == name }

    @Test
    fun pageShowsTheUsersPermissionsAndName() = runTest(dispatcher) {
        val viewModel = viewModel(2)

        assertIs<PermissionsLoad.Ready>(viewModel.load)
        assertEquals("Bob", viewModel.userName)
        assertTrue(viewModel.row("STOCK_PURCHASE").checked)
        assertFalse(viewModel.row("STOCK").checked)
    }

    @Test
    fun saveSendsTheGrantedPermissions() = runTest(dispatcher) {
        val viewModel = viewModel(2)
        viewModel.setGranted(viewModel.row("STOCK"), true)

        viewModel.events.test {
            viewModel.save()
            advanceUntilIdle()

            assertEquals(PermissionsEvent.Saved, awaitItem())
        }
        val put = environment.server.requestsTo("/api/users/2/permissions", HttpMethod.Put).single()
        // The purchase is part of the stock now, like Grocy's disabled box
        assertEquals("""{"permissions":[2]}""", (put.body as TextContent).text)
    }

    @Test
    fun givingUpTheOwnAllPermissionsAsksFirst() = runTest(dispatcher) {
        val viewModel = viewModel(1)

        viewModel.setGranted(viewModel.row("ADMIN"), false)

        assertTrue(viewModel.confirmsOwnAdminRemoval)
        assertTrue(viewModel.row("ADMIN").checked)
    }

    @Test
    fun confirmedOwnRemovalTakesAllPermissions() = runTest(dispatcher) {
        val viewModel = viewModel(1)
        viewModel.setGranted(viewModel.row("ADMIN"), false)

        viewModel.confirmOwnAdminRemoval()

        assertFalse(viewModel.confirmsOwnAdminRemoval)
        assertFalse(viewModel.row("ADMIN").checked)
    }

    @Test
    fun othersAllPermissionsGoWithoutQuestion() = runTest(dispatcher) {
        environment.server.respond("/api/users/2/permissions", body = """[{"permission_id":1}]""")
        val viewModel = viewModel(2)

        viewModel.setGranted(viewModel.row("ADMIN"), false)

        assertFalse(viewModel.confirmsOwnAdminRemoval)
        assertFalse(viewModel.row("ADMIN").checked)
    }

    @Test
    fun includedPermissionCannotBeChanged() = runTest(dispatcher) {
        environment.server.respond("/api/users/2/permissions", body = """[{"permission_id":2}]""")
        val viewModel = viewModel(2)

        viewModel.setGranted(viewModel.row("STOCK_PURCHASE"), false)

        assertTrue(viewModel.row("STOCK_PURCHASE").checked)
    }
}

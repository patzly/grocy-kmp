package com.patrickzedler.grocy.core.data.masterdata

import com.patrickzedler.grocy.core.database.createInMemoryGrocyDatabase
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.User
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.core.testing.MasterDataJson
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** Grocy's users page: its users with their userfields, form, deletion and permissions. */
class MasterDataUsersRepositoryTest {

    private val server = FakeGrocyServer()
    private val database = createInMemoryGrocyDatabase()
    private val repository = MasterDataRepository(
        api = server.api,
        database = database,
        connection = { ServerConnection.ApiKey("https://grocy.test", "k") },
    )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private fun withUserfieldOfUsers() {
        server.respond(
            "/api/objects/userfields",
            body = """[{"id":3,"entity":"users","name":"phone","caption":"Phone",""" +
                """"type":"text-single-line","show_as_column_in_tables":1}]""",
        )
        server.respond("/api/userfields/users/1", body = """{"phone":"123"}""")
        server.respond("/api/userfields/users/2", body = "[]")
    }

    @Test
    fun usersComeWithTheirUserfieldsWhereGrocysUsersHaveFields() = runTest {
        withUserfieldOfUsers()

        repository.refreshUsers()

        val users = repository.users.first()
        assertEquals(mapOf("phone" to "123"), users.first { it.id == 1 }.userfields)
        assertEquals(emptyMap(), users.first { it.id == 2 }.userfields)
    }

    @Test
    fun withoutFieldsOfUsersNoValuesAreAskedFor() = runTest {
        repository.refresh()

        assertTrue(server.requestsTo("/api/userfields/users/1", HttpMethod.Get).isEmpty())
        assertEquals(2, repository.users.first().size)
    }

    @Test
    fun usersPageKnowsTheLoggedInUser() = runTest {
        repository.refreshUsers()

        assertEquals(1, repository.currentUserId.first())
    }

    @Test
    fun ownAccountComesWithItsUserfieldsWithoutReadingTheUsers() = runTest {
        withUserfieldOfUsers()
        server.respond("/api/users", HttpStatusCode.Forbidden, """{"error_message":"No"}""")

        val me = repository.currentUser()

        assertEquals("admin", me.username)
        assertEquals(mapOf("phone" to "123"), me.userfields)
    }

    @Test
    fun usersPageWithoutThePermissionFails() = runTest {
        server.respond("/api/users", HttpStatusCode.Forbidden, """{"error_message":"No"}""")

        assertFailsWith<GrocyApiException.HttpError> { repository.refreshUsers() }
    }

    @Test
    fun newUserGetsItsUserfieldsUnderTheIdGrocyGaveIt() = runTest {
        repository.refresh()
        server.respond("/api/users", HttpStatusCode.NoContent, method = HttpMethod.Post)
        server.respond(
            "/api/users",
            body = MasterDataJson.USERS.dropLast(1) +
                """,{"id":5,"username":"carol","display_name":"Carol"}]""",
            method = HttpMethod.Get,
        )
        val carol = User(MasterDataRepository.NEW_OBJECT_ID, "carol", "", firstName = "Carol")

        val id = repository.saveUser(carol, "s3cret", userfields = mapOf("phone" to "9"))

        assertEquals(5, id)
        assertEquals(1, server.requestsTo("/api/userfields/users/5", HttpMethod.Put).size)
        assertEquals("Carol", repository.users.first().first { it.id == 5 }.displayName)
    }

    @Test
    fun anEditWithoutNewPasswordKeepsIt() = runTest {
        repository.refresh()
        val bob = repository.users.first().first { it.id == 2 }

        repository.saveUser(bob.copy(lastName = "Builder"), password = null)

        val body = (server.requestsTo("/api/users/2", HttpMethod.Put).single().body as TextContent)
        assertTrue("\"password\":null" in body.text)
        assertTrue("Builder" in body.text)
    }

    @Test
    fun deletedUserLeavesTheStoredOnesToo() = runTest {
        repository.refresh()

        repository.deleteObject(MasterDataRepository.USERS, 2)

        assertEquals(listOf(1), repository.users.first().map { it.id })
        assertEquals(1, server.requestsTo("/api/users/2", HttpMethod.Delete).size)
    }

    @Test
    fun permissionsAreReadAndReplaced() = runTest {
        server.respond(
            "/api/objects/permission_hierarchy",
            body = """[{"id":1,"name":"ADMIN","parent":null},{"id":2,"name":"USERS","parent":1}]""",
        )
        server.respond("/api/users/2/permissions", body = """[{"permission_id":2}]""")

        val tree = repository.permissions()
        val granted = repository.userPermissions(2)
        repository.setUserPermissions(2, listOf(1))

        assertEquals(listOf("ADMIN", "USERS"), tree.map { it.name })
        assertEquals(setOf(2), granted)
        assertEquals(1, server.requestsTo("/api/users/2/permissions", HttpMethod.Put).size)
    }
}

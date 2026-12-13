package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.GrocyPermission
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.User
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Grocy's users page: its users, their form and their permissions. */
class GrocyApiUsersTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun api(handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        GrocyApi(
            httpClient = createGrocyHttpClient(
                MockEngine { request ->
                    requests += request
                    handler(request)
                },
            ),
            ingressSessionSource = { error("No ingress in these tests") },
            apiKeyAsQueryParameter = false,
        )

    private fun MockRequestHandleScope.json(body: String) =
        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun MockRequestHandleScope.noContent() =
        respond("", HttpStatusCode.NoContent, headersOf())

    private val HttpRequestData.json
        get() = Json.parseToJsonElement((body as TextContent).text).jsonObject

    @Test
    fun usersComeWithTheirNamesAndPicture() = runTest {
        val api = api {
            json(
                """[{"id":"1","username":"admin","first_name":"Ada","last_name":"Lovelace",""" +
                    """"display_name":"Ada Lovelace","picture_file_name":"x_ada.jpg"},""" +
                    """{"id":2,"username":"bob","first_name":null,"last_name":"",""" +
                    """"display_name":"bob","picture_file_name":null}]""",
            )
        }

        val users = api.users(CONNECTION)

        assertEquals(
            listOf(
                User(1, "admin", "Ada Lovelace", "Ada", "Lovelace", "x_ada.jpg"),
                User(2, "bob", "bob"),
            ),
            users,
        )
    }

    @Test
    fun aNewUserIsFoundByItsUsernameAfterGrocysEmptyAnswer() = runTest {
        val api = api { request ->
            if (request.method == HttpMethod.Post) {
                noContent()
            } else {
                json(
                    """[{"id":1,"username":"admin","display_name":"admin"},""" +
                        """{"id":7,"username":"carol","display_name":"carol"}]""",
                )
            }
        }

        val carol = User(GrocyApi.NEW_OBJECT_ID, "carol", "carol", firstName = "Carol")

        val id = api.saveUser(CONNECTION, carol, "s3cret")

        assertEquals(7, id)
        val post = requests.first()
        assertEquals("/api/users", post.url.encodedPath)
        assertEquals("carol", post.json["username"]?.jsonPrimitive?.content)
        assertEquals("Carol", post.json["first_name"]?.jsonPrimitive?.content)
        assertEquals("", post.json["last_name"]?.jsonPrimitive?.content)
        assertEquals("s3cret", post.json["password"]?.jsonPrimitive?.content)
        assertEquals(JsonNull, post.json["picture_file_name"])
    }

    @Test
    fun anEditWithoutPasswordKeepsIt() = runTest {
        val api = api { noContent() }

        val id = api.saveUser(CONNECTION, User(3, "dave", "dave"), password = null)

        assertEquals(3, id)
        val put = requests.single()
        assertEquals(HttpMethod.Put, put.method)
        assertEquals("/api/users/3", put.url.encodedPath)
        // Grocy reads the key always, null keeps the password
        assertEquals(JsonNull, put.json["password"])
    }

    @Test
    fun deletingAUserUsesItsOwnPath() = runTest {
        val api = api { noContent() }

        api.deleteUser(CONNECTION, 3)

        assertEquals(HttpMethod.Delete, requests.single().method)
        assertEquals("/api/users/3", requests.single().url.encodedPath)
    }

    @Test
    fun permissionsAreGrocysTreeAndTheGrantedIds() = runTest {
        val api = api { request ->
            if (request.url.encodedPath.endsWith("permission_hierarchy")) {
                json(
                    """[{"id":"1","name":"ADMIN","parent":null},""" +
                        """{"id":2,"name":"USERS","parent":"1"}]""",
                )
            } else {
                json("""[{"id":4,"user_id":3,"permission_id":"2"}]""")
            }
        }

        val tree = api.permissions(CONNECTION)
        val granted = api.userPermissions(CONNECTION, 3)

        assertEquals(
            listOf(GrocyPermission(1, "ADMIN", null), GrocyPermission(2, "USERS", 1)),
            tree,
        )
        assertEquals(setOf(2), granted)
        assertEquals("/api/users/3/permissions", requests.last().url.encodedPath)
    }

    @Test
    fun savedPermissionsReplaceTheGrantedOnes() = runTest {
        val api = api { noContent() }

        api.setUserPermissions(CONNECTION, 3, setOf(5, 2))

        val put = requests.single()
        assertEquals(HttpMethod.Put, put.method)
        assertEquals("/api/users/3/permissions", put.url.encodedPath)
        assertEquals(
            listOf(2, 5),
            put.json["permissions"]?.jsonArray?.map { it.jsonPrimitive.int },
        )
    }

    private companion object {
        val CONNECTION = ServerConnection.ApiKey("https://grocy.example", "key")
    }
}

package com.patrickzedler.grocy.core.testing

import com.patrickzedler.grocy.core.data.server.GROCY_GITHUB_REPOSITORY
import com.patrickzedler.grocy.core.network.GitHubReleases
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.network.IngressSession
import com.patrickzedler.grocy.core.network.createGrocyHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.io.IOException

/**
 * A Grocy server simulated with Ktor's MockEngine, so tests run the real [GrocyApi] code.
 *
 * Answers like a healthy Grocy instance until a test changes a response with [respond] or makes
 * it [unreachable].
 *
 * Pass the test dispatcher as [requestDispatcher] when requests run inside code under test
 * (e.g. a ViewModel), so they finish within virtual time instead of on a real thread.
 *
 * Home Assistant connections get an ingress session from the fake as well; their requests reach
 * the same responses, below [INGRESS_PATH].
 *
 * [grocyReleases] reads Grocy's GitHub releases from the same fake, whose newest one is the
 * server's version until a test answers [GROCY_RELEASE_PATH] differently.
 */
class FakeGrocyServer(
    requestDispatcher: CoroutineDispatcher? = null,
) {

    // By "METHOD path" for method specific answers, by path for all methods
    private val responses = mutableMapOf<String, Pair<HttpStatusCode, String>>()

    /** Every request the server received, in order. */
    val requests = mutableListOf<HttpRequestData>()

    /** Called before a request is answered, e.g. to change what the server has afterwards. */
    var onRequest: (HttpRequestData) -> Unit = {}

    /** Requested paths in order without ingress prefix, e.g. "/api/system/info". */
    val requestedPaths: List<String>
        get() = requests.map { it.url.encodedPath.removePrefix(INGRESS_PATH) }

    /** When true, every request fails like a server that cannot be reached. */
    var unreachable = false

    /** Requests with these URL schemes fail like an unreachable server, e.g. "https". */
    val unreachableSchemes = mutableSetOf<String>()

    /** Thrown when a Home Assistant ingress session is created, e.g. a rejected token. */
    var ingressFailure: GrocyApiException? = null

    private val engineConfig = MockEngineConfig().apply {
        requestDispatcher?.let { dispatcher = it }
        addHandler { request ->
            requests += request
            if (unreachable || request.url.protocol.name in unreachableSchemes) {
                throw IOException("Simulated network failure")
            }
            onRequest(request)
            val path = request.url.encodedPath.removePrefix(INGRESS_PATH)
            val (status, body) = responses["${request.method.value} $path"]
                ?: responses[path]
                // Like Grocy, writes without a configured answer succeed without content
                ?: (HttpStatusCode.NoContent to "").takeIf {
                    request.method == HttpMethod.Put || request.method == HttpMethod.Delete
                }
                ?: (HttpStatusCode.NotFound to """{"error_message":"Not found"}""")
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        // One handler answers every request
        reuseHandlers = true
    }

    private val httpClient = createGrocyHttpClient(MockEngine(engineConfig))

    val api = GrocyApi(
        httpClient = httpClient,
        ingressSessionSource = {
            ingressFailure?.let { throw it }
            IngressSession(ingressPath = INGRESS_PATH, sessionId = "ingress-session")
        },
        // The header is the default on Android and easier to assert
        apiKeyAsQueryParameter = false,
    )

    val grocyReleases = GitHubReleases(httpClient, GROCY_GITHUB_REPOSITORY)

    init {
        respond(SYSTEM_INFO_PATH, body = SYSTEM_INFO_JSON)
        respond(DB_CHANGED_TIME_PATH, body = dbChangedTimeJson("2026-11-04 10:00:00"))
        respond(GROCY_RELEASE_PATH, body = grocyReleaseJson("4.7.1"))
        respond(USER_PATH, body = USER_JSON)
        MasterDataJson.defaults.forEach { (path, body) -> respond(path, body = body) }
        respond(
            path = PRODUCTS_PATH,
            body = """{"created_object_id":${MasterDataJson.CREATED_ID}}""",
            method = HttpMethod.Post,
        )
        // Saving a chore lets Grocy assign its next execution, which answers without content
        respond(
            path = "/api/chores/executions/calculate-next-assignments",
            status = HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        // Tracking chores and undoing what was tracked
        listOf(1, 3).forEach { chore ->
            respond(
                path = "/api/chores/$chore/execute",
                body = MasterDataJson.TRACKED_CHORE,
                method = HttpMethod.Post,
            )
        }
        respond(
            path = "/api/chores/executions/13/undo",
            status = HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        // Tracking charge cycles, undoing them and new equipment; POST has no default answer
        respond(
            path = "/api/batteries/1/charge",
            body = MasterDataJson.TRACKED_CHARGE_CYCLE,
            method = HttpMethod.Post,
        )
        respond(
            path = "/api/batteries/charge-cycles/22/undo",
            status = HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        respond(
            path = "/api/batteries/charge-cycles/23/undo",
            status = HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        respond(
            path = "/api/objects/equipment",
            body = """{"created_object_id":${MasterDataJson.CREATED_ID}}""",
            method = HttpMethod.Post,
        )
        // New tasks, completing them and undoing that; POST has no default answer
        respond(
            path = "/api/objects/tasks",
            body = """{"created_object_id":${MasterDataJson.CREATED_ID}}""",
            method = HttpMethod.Post,
        )
        listOf(1, 3).flatMap { task ->
            listOf("/api/tasks/$task/complete", "/api/tasks/$task/undo")
        }.forEach { path ->
            respond(path = path, status = HttpStatusCode.NoContent, method = HttpMethod.Post)
        }
        respond(
            path = "$PRODUCTS_PATH/${MasterDataJson.CREATED_ID}",
            body = MasterDataJson.CREATED_PRODUCT,
        )
        // Bookings on Milk's stock entries, undoing them and its shopping list item
        listOf("consume", "open").forEach { action ->
            respond(
                path = "/api/stock/products/1/$action",
                body = MasterDataJson.BOOKING,
                method = HttpMethod.Post,
            )
        }
        respond("/api/stock/entry/1", body = MasterDataJson.BOOKING, method = HttpMethod.Put)
        respond(
            path = "/api/stock/bookings/10/undo",
            status = HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        respond(
            path = "/api/stock/transactions/${MasterDataJson.TRANSACTION_ID}/undo",
            status = HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        // The shopping list's actions, new items and lists
        listOf(
            "add-product",
            "clear",
            "add-missing-products",
            "add-overdue-products",
            "add-expired-products",
        ).forEach { action ->
            respond(
                path = "/api/stock/shoppinglist/$action",
                status = HttpStatusCode.NoContent,
                method = HttpMethod.Post,
            )
        }
        listOf("/api/objects/shopping_list", "/api/objects/shopping_lists").forEach { path ->
            respond(
                path = path,
                body = """{"created_object_id":${MasterDataJson.CREATED_ID}}""",
                method = HttpMethod.Post,
            )
        }
        respond("/api/print/shoppinglist/thermal", body = """{"result":"OK"}""")
        // New recipes, ingredients and inclusions, copies, and the recipe page's actions
        listOf(
            "/api/objects/recipes",
            "/api/objects/recipes_pos",
            "/api/objects/recipes_nestings",
            "/api/recipes/1/copy",
            "/api/objects/meal_plan",
            "/api/objects/meal_plan_sections",
        ).forEach { path ->
            respond(
                path = path,
                body = """{"created_object_id":${MasterDataJson.CREATED_ID}}""",
                method = HttpMethod.Post,
            )
        }
        // The recipes Grocy keeps for its meal plan run the same actions: the Pancakes entry
        // (-3) and the week (-1)
        listOf(1, -1, -3).flatMap { id ->
            listOf(
                "/api/recipes/$id/consume",
                "/api/recipes/$id/add-not-fulfilled-products-to-shoppinglist",
            )
        }.forEach { path ->
            respond(path = path, status = HttpStatusCode.NoContent, method = HttpMethod.Post)
        }
        respond("/api/recipes/1/printlabel", status = HttpStatusCode.NoContent)
    }

    /** Answers requests to [path], only those with [method] if given. */
    fun respond(
        path: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = "",
        method: HttpMethod? = null,
    ) {
        responses[if (method == null) path else "${method.value} $path"] = status to body
    }

    /** Requests with [method] to [path], e.g. the PUTs of a saved product. */
    fun requestsTo(path: String, method: HttpMethod): List<HttpRequestData> = requests.filter {
        it.method == method && it.url.encodedPath.removePrefix(INGRESS_PATH) == path
    }

    companion object {
        const val SYSTEM_INFO_PATH = "/api/system/info"
        const val DB_CHANGED_TIME_PATH = "/api/system/db-changed-time"
        const val USER_PATH = "/api/user"
        const val PRODUCTS_PATH = "/api/objects/products"
        const val INGRESS_PATH = "/api/hassio_ingress/fake-token"
        const val GROCY_RELEASE_PATH = "/repos/$GROCY_GITHUB_REPOSITORY/releases/latest"

        /** Grocy's answer when its database last changed at [time]. */
        fun dbChangedTimeJson(time: String): String = """{"changed_time":"$time"}"""

        /** Grocy's newest release on GitHub as the REST API describes it. */
        fun grocyReleaseJson(version: String): String =
            """{"tag_name":"v$version","target_commitish":"master",""" +
                """"html_url":"https://github.com/$GROCY_GITHUB_REPOSITORY/releases/""" +
                """tag/v$version"}"""

        const val SYSTEM_INFO_JSON =
            """{"grocy_version":{"Version":"4.7.1","ReleaseDate":"2026-09-04"},""" +
                """"php_version":"8.3.12","sqlite_version":"3.46.1"}"""

        const val USER_JSON =
            """[{"id":1,"username":"admin","first_name":"Demo","last_name":"User",""" +
                """"display_name":"Demo User","picture_file_name":null}]"""
    }
}

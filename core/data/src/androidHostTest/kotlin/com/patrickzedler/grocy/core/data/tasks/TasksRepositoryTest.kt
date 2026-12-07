package com.patrickzedler.grocy.core.data.tasks

import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.database.createInMemoryGrocyDatabase
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.core.testing.MasterDataJson
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class TasksRepositoryTest {

    // Unconfined everywhere, so what is sent in the background is done right away
    private val dispatcher = UnconfinedTestDispatcher()
    private val server = FakeGrocyServer(requestDispatcher = dispatcher)
    private val database = createInMemoryGrocyDatabase(queryContext = dispatcher)
    private val repository = TasksRepository(
        api = server.api,
        database = database,
        scope = CoroutineScope(dispatcher),
        connection = { ServerConnection.ApiKey("https://grocy.test", "k") },
        firstRetryDelay = null,
    )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private fun bodyOf(path: String, method: HttpMethod = HttpMethod.Post) =
        server.requestsTo(path, method).map {
            Json.parseToJsonElement((it.body as TextContent).text).jsonObject
        }

    @Test
    fun refreshStoresTasksWithTheDoneOnesCategoriesAndTheUser() = runTest(dispatcher) {
        repository.refresh()

        val tasks = repository.tasks.first()
        assertEquals(listOf("Buy seeds", "Mow the lawn", "Old task"), tasks.map { it.name })
        val mow = tasks[1]
        assertEquals("2026-11-01", mow.dueDate)
        assertEquals(1, mow.categoryId)
        assertEquals(1, mow.assignedToUserId)
        assertEquals("Mind the roses", mow.description)
        assertEquals(mapOf("area" to "Back"), mow.userfields)
        assertFalse(mow.done)
        assertNull(tasks[0].dueDate)
        assertNull(tasks[0].categoryId)
        assertTrue(tasks[2].done)
        assertEquals("2026-10-01 10:00:00", tasks[2].doneTimestamp)
        assertEquals(1, repository.currentUserId.first())
        assertEquals(1, database.masterDataDao().observeTaskCategories().first().size)
    }

    @Test
    fun refreshReplacesTasksDeletedOnTheServer() = runTest(dispatcher) {
        repository.refresh()
        server.respond("/api/objects/tasks", body = "[]")

        repository.refresh()

        assertTrue(repository.tasks.first().isEmpty())
    }

    @Test
    fun aNewTaskIsPostedAndStoredAsTheServerAnswers() = runTest(dispatcher) {
        val task = Task(
            id = MasterDataRepository.NEW_OBJECT_ID,
            name = "Plant",
            dueDate = "2026-11-05",
            categoryId = 1,
            assignedToUserId = 2,
        )

        val id = repository.save(task)

        assertEquals(MasterDataJson.CREATED_ID, id)
        val body = bodyOf("/api/objects/tasks").single()
        assertEquals("Plant", body.getValue("name").jsonPrimitive.content)
        assertEquals("2026-11-05", body.getValue("due_date").jsonPrimitive.content)
        assertEquals(1, body.getValue("category_id").jsonPrimitive.int)
        assertEquals(2, body.getValue("assigned_to_user_id").jsonPrimitive.int)
        assertEquals("Created task", repository.tasks.first().single().name)
    }

    @Test
    fun savingNeverSendsWhetherTheTaskIsDone() = runTest(dispatcher) {
        repository.save(Task(id = 1, name = "Mow the lawn", done = true))

        val body = bodyOf("/api/objects/tasks/1", HttpMethod.Put).single()
        assertFalse("done" in body)
        assertEquals(JsonNull, body.getValue("due_date"))
        assertEquals(JsonNull, body.getValue("category_id"))
    }

    @Test
    fun changedUserfieldsAreSent() = runTest(dispatcher) {
        repository.save(Task(id = 1, name = "Mow the lawn"), mapOf("area" to "Front"))

        val body = bodyOf("/api/userfields/tasks/1", HttpMethod.Put).single()
        assertEquals("Front", body.getValue("area").jsonPrimitive.content)
    }

    @Test
    fun completingSendsTheTimeAndStoresWhatTheServerAnswers() = runTest(dispatcher) {
        repository.refresh()
        server.respond("/api/objects/tasks", body = "[${MasterDataJson.COMPLETED_TASK}]")

        repository.complete(1, "2026-11-02 12:00:00")

        val body = bodyOf("/api/tasks/1/complete").single()
        assertEquals("2026-11-02 12:00:00", body.getValue("done_time").jsonPrimitive.content)
        assertTrue(repository.tasks.first().single().done)
        assertEquals(emptyMap(), repository.syncStates.first())
    }

    @Test
    fun undoingSendsItAndStoresWhatTheServerAnswers() = runTest(dispatcher) {
        repository.refresh()
        server.respond("/api/objects/tasks", body = "[${MasterDataJson.UNDONE_TASK}]")

        repository.undo(3)

        assertEquals(1, server.requestsTo("/api/tasks/3/undo", HttpMethod.Post).size)
        assertFalse(repository.tasks.first().single().done)
    }

    @Test
    fun completingOfflineShowsTheTaskDoneAndQueuesIt() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true

        repository.complete(1, "2026-11-02 12:00:00")

        val task = repository.tasks.first().first { it.id == 1 }
        assertTrue(task.done)
        assertEquals("2026-11-02 12:00:00", task.doneTimestamp)
        assertEquals(mapOf(1 to SyncState.FAILED), repository.syncStates.first())
    }

    @Test
    fun aQueuedCompletionIsSentWithItsTimeOnceTheServerCanBeReached() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.complete(1, "2026-11-02 12:00:00")
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        val body = bodyOf("/api/tasks/1/complete").single()
        assertEquals("2026-11-02 12:00:00", body.getValue("done_time").jsonPrimitive.content)
        assertEquals(emptyMap(), repository.syncStates.first())
    }

    @Test
    fun completingAndUndoingOfflineSendsOnlyTheLastChoice() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.complete(1, "2026-11-02 12:00:00")
        repository.undo(1)
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        // The server's task is still to do, so nothing needs to be sent
        assertTrue(server.requestsTo("/api/tasks/1/complete", HttpMethod.Post).isEmpty())
        assertTrue(server.requestsTo("/api/tasks/1/undo", HttpMethod.Post).isEmpty())
        assertFalse(repository.tasks.first().first { it.id == 1 }.done)
    }

    @Test
    fun aTaskSomeoneElseCompletedMeanwhileKeepsTheirTime() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.complete(1, "2026-11-02 18:00:00")
        server.respond("/api/objects/tasks/1", body = MasterDataJson.COMPLETED_TASK)
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertTrue(server.requestsTo("/api/tasks/1/complete", HttpMethod.Post).isEmpty())
        assertEquals(emptyMap(), repository.syncStates.first())
    }

    @Test
    fun aServerErrorKeepsTheCompletionQueued() = runTest(dispatcher) {
        repository.refresh()
        server.respond(
            "/api/tasks/1/complete",
            status = HttpStatusCode.InternalServerError,
            method = HttpMethod.Post,
        )

        repository.complete(1, "2026-11-02 12:00:00")

        assertTrue(repository.tasks.first().first { it.id == 1 }.done)
        assertEquals(mapOf(1 to SyncState.FAILED), repository.syncStates.first())
    }

    @Test
    fun aRedirectingServerKeepsTheCompletionQueuedForTheNewAddress() = runTest(dispatcher) {
        repository.refresh()
        server.respond(
            "/api/tasks/1/complete",
            status = HttpStatusCode.TemporaryRedirect,
            method = HttpMethod.Post,
        )

        repository.complete(1, "2026-11-02 12:00:00")

        assertTrue(repository.tasks.first().first { it.id == 1 }.done)
        assertEquals(mapOf(1 to SyncState.FAILED), repository.syncStates.first())
    }

    @Test
    fun aRejectedCompletionIsDroppedAndTheServersTaskShows() = runTest(dispatcher) {
        repository.refresh()
        server.respond(
            "/api/tasks/1/complete",
            status = HttpStatusCode.BadRequest,
            body = """{"error_message":"Task does not exist"}""",
            method = HttpMethod.Post,
        )

        repository.complete(1, "2026-11-02 12:00:00")

        assertEquals(emptyMap(), repository.syncStates.first())
        assertFalse(repository.tasks.first().first { it.id == 1 }.done)
    }

    @Test
    fun deletingGoesThroughTheMasterDataRepository() = runTest(dispatcher) {
        val masterData = MasterDataRepository(
            server.api,
            database,
            { ServerConnection.ApiKey("https://grocy.test", "k") },
        )
        repository.refresh()

        assertEquals("Mow the lawn", masterData.taskName(1))
        masterData.deleteObject(MasterDataRepository.TASKS, 1)

        assertEquals(1, server.requestsTo("/api/objects/tasks/1", HttpMethod.Delete).size)
        assertTrue(repository.tasks.first().none { it.id == 1 })
    }

    @Test
    fun discardingAQueuedCompletionBringsBackTheTask() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.complete(1, "2026-11-02 12:00:00")
        repository.undo(1)
        repository.complete(1, "2026-11-02 13:00:00")

        repository.discardPending(1)

        val task = repository.tasks.first().first { it.id == 1 }
        assertFalse(task.done)
        assertEquals(null, task.doneTimestamp)
        assertEquals(emptyMap(), repository.syncStates.first())
    }
}

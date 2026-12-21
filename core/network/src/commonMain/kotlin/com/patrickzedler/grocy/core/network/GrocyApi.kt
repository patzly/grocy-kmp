package com.patrickzedler.grocy.core.network

import com.patrickzedler.grocy.core.model.GrocyPermission
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.SystemInfo
import com.patrickzedler.grocy.core.model.User
import com.patrickzedler.grocy.core.model.batteries.BatteryChargeCycle
import com.patrickzedler.grocy.core.model.batteries.BatteryDetails
import com.patrickzedler.grocy.core.model.batteries.CurrentBattery
import com.patrickzedler.grocy.core.model.chores.ChoreDetails
import com.patrickzedler.grocy.core.model.chores.ChoreExecution
import com.patrickzedler.grocy.core.model.chores.CurrentChore
import com.patrickzedler.grocy.core.model.equipment.Equipment
import com.patrickzedler.grocy.core.model.masterdata.Battery
import com.patrickzedler.grocy.core.model.masterdata.Chore
import com.patrickzedler.grocy.core.model.masterdata.Location
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.ProductBarcode
import com.patrickzedler.grocy.core.model.masterdata.ProductGroup
import com.patrickzedler.grocy.core.model.masterdata.ProductOverview
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.masterdata.Store
import com.patrickzedler.grocy.core.model.masterdata.TaskCategory
import com.patrickzedler.grocy.core.model.masterdata.Userentity
import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.model.masterdata.Userobject
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanRecipe
import com.patrickzedler.grocy.core.model.recipes.MealPlanSection
import com.patrickzedler.grocy.core.model.recipes.Recipe
import com.patrickzedler.grocy.core.model.recipes.RecipeFulfillment
import com.patrickzedler.grocy.core.model.recipes.RecipeIngredient
import com.patrickzedler.grocy.core.model.recipes.RecipeNesting
import com.patrickzedler.grocy.core.model.recipes.ResolvedRecipeIngredient
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettingValue
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.stock.BookingResult
import com.patrickzedler.grocy.core.model.stock.ConsumeBooking
import com.patrickzedler.grocy.core.model.stock.InventoryBooking
import com.patrickzedler.grocy.core.model.stock.OpenBooking
import com.patrickzedler.grocy.core.model.stock.PriceLogRow
import com.patrickzedler.grocy.core.model.stock.ProductLocationAmount
import com.patrickzedler.grocy.core.model.stock.ProductPurchase
import com.patrickzedler.grocy.core.model.stock.PurchaseBooking
import com.patrickzedler.grocy.core.model.stock.StockEntry
import com.patrickzedler.grocy.core.model.stock.StockLocationAmount
import com.patrickzedler.grocy.core.model.stock.StockLogEntry
import com.patrickzedler.grocy.core.model.stock.TransferBooking
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.network.dto.AveragePriceDto
import com.patrickzedler.grocy.core.network.dto.BatteryChargeCycleDto
import com.patrickzedler.grocy.core.network.dto.BatteryDetailsDto
import com.patrickzedler.grocy.core.network.dto.BatteryDto
import com.patrickzedler.grocy.core.network.dto.CalendarSharingLinkDto
import com.patrickzedler.grocy.core.network.dto.ChoreDetailsDto
import com.patrickzedler.grocy.core.network.dto.ChoreDto
import com.patrickzedler.grocy.core.network.dto.ChoreLogDto
import com.patrickzedler.grocy.core.network.dto.CreatedObjectDto
import com.patrickzedler.grocy.core.network.dto.CurrentBatteryDto
import com.patrickzedler.grocy.core.network.dto.CurrentChoreDto
import com.patrickzedler.grocy.core.network.dto.DbChangedTimeDto
import com.patrickzedler.grocy.core.network.dto.EquipmentDto
import com.patrickzedler.grocy.core.network.dto.ErrorDto
import com.patrickzedler.grocy.core.network.dto.ExternalBarcodeLookupDto
import com.patrickzedler.grocy.core.network.dto.LastPurchaseDto
import com.patrickzedler.grocy.core.network.dto.LocationDto
import com.patrickzedler.grocy.core.network.dto.MealPlanEntryDto
import com.patrickzedler.grocy.core.network.dto.MealPlanSectionDto
import com.patrickzedler.grocy.core.network.dto.NORMAL_RECIPE_TYPE
import com.patrickzedler.grocy.core.network.dto.PermissionDto
import com.patrickzedler.grocy.core.network.dto.PriceHistoryDto
import com.patrickzedler.grocy.core.network.dto.PriceLogDto
import com.patrickzedler.grocy.core.network.dto.ProductBarcodeDto
import com.patrickzedler.grocy.core.network.dto.ProductDetailsDto
import com.patrickzedler.grocy.core.network.dto.ProductDto
import com.patrickzedler.grocy.core.network.dto.ProductGroupDto
import com.patrickzedler.grocy.core.network.dto.ProductLocationAmountDto
import com.patrickzedler.grocy.core.network.dto.ProductStockDetailsDto
import com.patrickzedler.grocy.core.network.dto.QuantityUnitConversionDto
import com.patrickzedler.grocy.core.network.dto.QuantityUnitDto
import com.patrickzedler.grocy.core.network.dto.RecipeDto
import com.patrickzedler.grocy.core.network.dto.RecipeFulfillmentDto
import com.patrickzedler.grocy.core.network.dto.RecipeIngredientDto
import com.patrickzedler.grocy.core.network.dto.RecipeNestingDto
import com.patrickzedler.grocy.core.network.dto.RecipeObjectDto
import com.patrickzedler.grocy.core.network.dto.ResolvedQuantityUnitConversionDto
import com.patrickzedler.grocy.core.network.dto.ResolvedRecipeIngredientDto
import com.patrickzedler.grocy.core.network.dto.ShoppingListDto
import com.patrickzedler.grocy.core.network.dto.ShoppingListItemDto
import com.patrickzedler.grocy.core.network.dto.StockDto
import com.patrickzedler.grocy.core.network.dto.StockEntryDto
import com.patrickzedler.grocy.core.network.dto.StockLocationDto
import com.patrickzedler.grocy.core.network.dto.StockLogDto
import com.patrickzedler.grocy.core.network.dto.StoreDto
import com.patrickzedler.grocy.core.network.dto.SystemInfoDto
import com.patrickzedler.grocy.core.network.dto.TaskCategoryDto
import com.patrickzedler.grocy.core.network.dto.TaskDto
import com.patrickzedler.grocy.core.network.dto.UserDto
import com.patrickzedler.grocy.core.network.dto.UserPermissionDto
import com.patrickzedler.grocy.core.network.dto.UserentityDto
import com.patrickzedler.grocy.core.network.dto.UserfieldDto
import com.patrickzedler.grocy.core.network.dto.UserobjectDto
import com.patrickzedler.grocy.core.network.dto.VolatileStockDto
import com.patrickzedler.grocy.core.network.dto.flag
import com.patrickzedler.grocy.core.network.dto.toJson
import com.patrickzedler.grocy.core.network.dto.toMealPlanRecipe
import com.patrickzedler.grocy.core.network.dto.toServerConfig
import com.patrickzedler.grocy.core.network.dto.toUserSettings
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.appendPathSegments
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.Base64
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/**
 * The Grocy REST API.
 *
 * [ingressSessionSource] creates Home Assistant ingress sessions, [apiKeyAsQueryParameter]
 * decides where the API key goes; both have platform defaults and are replaced in tests.
 */
class GrocyApi(
    private val httpClient: HttpClient,
    ingressSessionSource: IngressSessionSource = WebSocketIngressSessionSource(httpClient),
    private val apiKeyAsQueryParameter: Boolean = sendApiKeyAsQueryParameter,
    /** Told when the proxy of a browser login asks for a new one, where the app offers it. */
    private val proxyLogins: ProxyLoginRequests? = null,
) {

    private val ingress = HomeAssistantIngress(ingressSessionSource)

    suspend fun systemInfo(connection: ServerConnection): SystemInfo =
        get<SystemInfoDto>(connection, "system", "info").toModel()

    /**
     * When anything in the server's database last changed, Grocy's own check for news; using the
     * API does not change it.
     */
    suspend fun dbChangedTime(connection: ServerConnection): String =
        get<DbChangedTimeDto>(connection, "system", "db-changed-time").changedTime

    /** Grocy returns the current user as a list with exactly one entry. */
    suspend fun currentUser(connection: ServerConnection): User =
        get<List<UserDto>>(connection, "user").singleOrNull()?.toModel()
            ?: throw GrocyApiException.NotGrocyServer()

    /** Feature flags and the energy unit of the server. */
    suspend fun serverConfig(connection: ServerConnection): ServerConfig =
        get<JsonObject>(connection, "system", "config").toServerConfig()

    suspend fun userSettings(connection: ServerConnection): UserSettings =
        get<JsonObject>(connection, "user", "settings").toUserSettings()

    /** All products, disabled ones included, with their userfield values. */
    suspend fun products(connection: ServerConnection): List<Product> =
        get<List<ProductDto>>(connection, "objects", PRODUCTS).map { it.toModel() }

    /** The products showing the picture [fileName]; a copied product keeps its original's. */
    suspend fun productsWithPicture(connection: ServerConnection, fileName: String): List<Product> =
        get<List<ProductDto>>(
            connection,
            "objects",
            PRODUCTS,
            query = listOf("query[]" to "picture_file_name=$fileName"),
        ).map { it.toModel() }

    suspend fun product(connection: ServerConnection, id: Int): Product =
        get<ProductDto>(connection, "objects", PRODUCTS, id.toString()).toModel()

    suspend fun productGroups(connection: ServerConnection): List<ProductGroup> =
        get<List<ProductGroupDto>>(connection, "objects", PRODUCT_GROUPS).map { it.toModel() }

    suspend fun productGroup(connection: ServerConnection, id: Int): ProductGroup =
        get<ProductGroupDto>(connection, "objects", PRODUCT_GROUPS, id.toString()).toModel()

    /** Creates the group without id or updates it; returns its id. */
    suspend fun saveProductGroup(connection: ServerConnection, group: ProductGroup): Int =
        saveObject(connection, PRODUCT_GROUPS, group.id, group.toJson())

    suspend fun locations(connection: ServerConnection): List<Location> =
        get<List<LocationDto>>(connection, "objects", LOCATIONS).map { it.toModel() }

    suspend fun location(connection: ServerConnection, id: Int): Location =
        get<LocationDto>(connection, "objects", LOCATIONS, id.toString()).toModel()

    suspend fun saveLocation(connection: ServerConnection, location: Location): Int =
        saveObject(connection, LOCATIONS, location.id, location.toJson())

    suspend fun quantityUnits(connection: ServerConnection): List<QuantityUnit> =
        get<List<QuantityUnitDto>>(connection, "objects", QUANTITY_UNITS).map { it.toModel() }

    suspend fun quantityUnit(connection: ServerConnection, id: Int): QuantityUnit =
        get<QuantityUnitDto>(connection, "objects", QUANTITY_UNITS, id.toString()).toModel()

    suspend fun saveQuantityUnit(connection: ServerConnection, unit: QuantityUnit): Int =
        saveObject(connection, QUANTITY_UNITS, unit.id, unit.toJson())

    suspend fun stores(connection: ServerConnection): List<Store> =
        get<List<StoreDto>>(connection, "objects", STORES).map { it.toModel() }

    suspend fun store(connection: ServerConnection, id: Int): Store =
        get<StoreDto>(connection, "objects", STORES, id.toString()).toModel()

    suspend fun saveStore(connection: ServerConnection, store: Store): Int =
        saveObject(connection, STORES, store.id, store.toJson())

    suspend fun chores(connection: ServerConnection): List<Chore> =
        get<List<ChoreDto>>(connection, "objects", CHORES).map { it.toModel() }

    suspend fun chore(connection: ServerConnection, id: Int): Chore =
        get<ChoreDto>(connection, "objects", CHORES, id.toString()).toModel()

    /**
     * Saves the chore; its form then lets Grocy assign the next execution again with
     * [calculateNextChoreAssignment].
     */
    suspend fun saveChore(connection: ServerConnection, chore: Chore): Int =
        saveObject(connection, CHORES, chore.id, chore.toJson())

    /** Lets Grocy assign the next execution of chore [id] again, like its chore form does. */
    suspend fun calculateNextChoreAssignment(connection: ServerConnection, id: Int) {
        execute(
            connection,
            HttpMethod.Post,
            listOf("chores", "executions", "calculate-next-assignments"),
            body = jsonBody(buildJsonObject { put("chore_id", id) }),
        )
    }

    /** Grocy's chores overview: the active chores with when they are due. */
    suspend fun currentChores(connection: ServerConnection): List<CurrentChore> =
        get<List<CurrentChoreDto>>(connection, "chores").map { it.toModel() }

    /** What Grocy's "Chore overview" card shows of chore [id]. */
    suspend fun choreDetails(connection: ServerConnection, id: Int): ChoreDetails =
        get<ChoreDetailsDto>(connection, "chores", id.toString()).toModel(id)

    /** The chores journal, newest first: executions since [since] ("YYYY-MM-DD", all without). */
    suspend fun choreExecutions(
        connection: ServerConnection,
        since: String?,
    ): List<ChoreExecution> = get<List<ChoreLogDto>>(
        connection,
        "objects",
        CHORES_LOG,
        query = buildList {
            since?.let { add("query[]" to "tracked_time>=$it") }
            add("order" to "tracked_time:desc")
        },
    ).map { it.toModel() }

    suspend fun choreExecution(connection: ServerConnection, id: Int): ChoreExecution =
        get<ChoreLogDto>(connection, "objects", CHORES_LOG, id.toString()).toModel()

    /**
     * Tracks an execution of chore [id] at [trackedTime] ("YYYY-MM-DD" or with time); without
     * [doneByUserId] by the logged in user. Returns the execution as the server stored it.
     */
    suspend fun trackChore(
        connection: ServerConnection,
        id: Int,
        trackedTime: String,
        doneByUserId: Int?,
        skipped: Boolean,
    ): ChoreExecution = decode<ChoreLogDto>(
        execute(
            connection,
            HttpMethod.Post,
            listOf(CHORES, id.toString(), "execute"),
            body = jsonBody(
                buildJsonObject {
                    put("tracked_time", trackedTime)
                    doneByUserId?.let { put("done_by", it) }
                    put("skipped", skipped)
                },
            ),
        ),
    ).toModel()

    suspend fun undoChoreExecution(connection: ServerConnection, id: Int) {
        execute(
            connection,
            HttpMethod.Post,
            listOf(CHORES, "executions", id.toString(), "undo"),
            body = jsonBody(JsonObject(emptyMap())),
        )
    }

    /**
     * Grocy's "Reschedule next execution" of chore [id]: both null is its "Reset". Grocy assigns
     * the next execution again afterwards.
     */
    suspend fun rescheduleChore(
        connection: ServerConnection,
        id: Int,
        date: String?,
        assignedUserId: Int?,
    ) {
        saveObject(
            connection,
            CHORES,
            id,
            buildJsonObject {
                put("rescheduled_date", date)
                put("rescheduled_next_execution_assigned_to_user_id", assignedUserId)
            },
        )
        execute(
            connection,
            HttpMethod.Post,
            listOf(CHORES, "executions", "calculate-next-assignments"),
            body = jsonBody(buildJsonObject { put("chore_id", id) }),
        )
    }

    /** Prints the chore's grocycode on the label printer, from the server. */
    suspend fun printChoreLabel(connection: ServerConnection, id: Int) {
        execute(connection, HttpMethod.Get, listOf(CHORES, id.toString(), "printlabel"))
    }

    suspend fun batteries(connection: ServerConnection): List<Battery> =
        get<List<BatteryDto>>(connection, "objects", BATTERIES).map { it.toModel() }

    suspend fun battery(connection: ServerConnection, id: Int): Battery =
        get<BatteryDto>(connection, "objects", BATTERIES, id.toString()).toModel()

    suspend fun saveBattery(connection: ServerConnection, battery: Battery): Int =
        saveObject(connection, BATTERIES, battery.id, battery.toJson())

    /** Grocy's batteries overview: the active batteries with when they are due. */
    suspend fun currentBatteries(connection: ServerConnection): List<CurrentBattery> =
        get<List<CurrentBatteryDto>>(connection, BATTERIES).map { it.toModel() }

    /** What Grocy's "Battery overview" card shows of battery [id]. */
    suspend fun batteryDetails(connection: ServerConnection, id: Int): BatteryDetails =
        get<BatteryDetailsDto>(connection, BATTERIES, id.toString()).toModel(id)

    /** The batteries journal: charge cycles since [since] ("YYYY-MM-DD", all without). */
    suspend fun batteryChargeCycles(
        connection: ServerConnection,
        since: String?,
    ): List<BatteryChargeCycle> = get<List<BatteryChargeCycleDto>>(
        connection,
        "objects",
        BATTERY_CHARGE_CYCLES,
        query = buildList {
            since?.let { add("query[]" to "tracked_time>=$it") }
            add("order" to "tracked_time:desc")
        },
    ).map { it.toModel() }

    suspend fun batteryChargeCycle(connection: ServerConnection, id: Int): BatteryChargeCycle =
        get<BatteryChargeCycleDto>(
            connection,
            "objects",
            BATTERY_CHARGE_CYCLES,
            id.toString(),
        ).toModel()

    /**
     * Grocy's "Track charge cycle" of battery [id] at [trackedTime] ("YYYY-MM-DD HH:MM:SS");
     * returns the charge cycle as the server stored it.
     */
    suspend fun trackChargeCycle(
        connection: ServerConnection,
        id: Int,
        trackedTime: String,
    ): BatteryChargeCycle = decode<BatteryChargeCycleDto>(
        execute(
            connection,
            HttpMethod.Post,
            listOf(BATTERIES, id.toString(), "charge"),
            body = jsonBody(buildJsonObject { put("tracked_time", trackedTime) }),
        ),
    ).toModel()

    /** Grocy's "Undo charge cycle". */
    suspend fun undoChargeCycle(connection: ServerConnection, id: Int) {
        execute(
            connection,
            HttpMethod.Post,
            listOf(BATTERIES, "charge-cycles", id.toString(), "undo"),
            body = jsonBody(JsonObject(emptyMap())),
        )
    }

    /** Prints the battery's grocycode on the label printer, from the server. */
    suspend fun printBatteryLabel(connection: ServerConnection, id: Int) {
        execute(connection, HttpMethod.Get, listOf(BATTERIES, id.toString(), "printlabel"))
    }

    suspend fun equipment(connection: ServerConnection): List<Equipment> =
        get<List<EquipmentDto>>(connection, "objects", EQUIPMENT).map { it.toModel() }

    suspend fun equipment(connection: ServerConnection, id: Int): Equipment =
        get<EquipmentDto>(connection, "objects", EQUIPMENT, id.toString()).toModel()

    suspend fun saveEquipment(connection: ServerConnection, equipment: Equipment): Int =
        saveObject(connection, EQUIPMENT, equipment.id, equipment.toJson())

    /** The instruction manual [fileName] as it is stored on the server. */
    suspend fun equipmentManual(connection: ServerConnection, fileName: String): ByteArray =
        execute(
            connection,
            HttpMethod.Get,
            listOf("files", EQUIPMENT_MANUALS, Base64.encode(fileName.encodeToByteArray())),
        ).bodyAsBytes()

    /** Uploads an instruction manual; Grocy never overwrites a file, so [fileName] must be new. */
    suspend fun uploadEquipmentManual(
        connection: ServerConnection,
        fileName: String,
        bytes: ByteArray,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("files", EQUIPMENT_MANUALS, Base64.encode(fileName.encodeToByteArray())),
            body = ByteArrayContent(bytes, ContentType.Application.OctetStream),
        )
    }

    suspend fun deleteEquipmentManual(connection: ServerConnection, fileName: String) {
        execute(
            connection,
            HttpMethod.Delete,
            listOf("files", EQUIPMENT_MANUALS, Base64.encode(fileName.encodeToByteArray())),
        )
    }

    /** The file of a file userfield, [value] being the field's value as the server keeps it. */
    suspend fun userfieldFile(connection: ServerConnection, value: String): ByteArray =
        execute(connection, HttpMethod.Get, listOf("files", USER_FILES, value)).bodyAsBytes()

    suspend fun taskCategories(connection: ServerConnection): List<TaskCategory> =
        get<List<TaskCategoryDto>>(connection, "objects", TASK_CATEGORIES).map { it.toModel() }

    suspend fun taskCategory(connection: ServerConnection, id: Int): TaskCategory =
        get<TaskCategoryDto>(connection, "objects", TASK_CATEGORIES, id.toString()).toModel()

    suspend fun saveTaskCategory(connection: ServerConnection, category: TaskCategory): Int =
        saveObject(connection, TASK_CATEGORIES, category.id, category.toJson())

    /** Grocy's tasks, also the done ones its page shows with "Show done tasks". */
    suspend fun tasks(connection: ServerConnection): List<Task> =
        get<List<TaskDto>>(connection, "objects", TASKS).map { it.toModel() }

    suspend fun task(connection: ServerConnection, id: Int): Task =
        get<TaskDto>(connection, "objects", TASKS, id.toString()).toModel()

    suspend fun saveTask(connection: ServerConnection, task: Task): Int =
        saveObject(connection, TASKS, task.id, task.toJson())

    /** Grocy's "Mark task as completed" of task [id] at [doneTime] ("YYYY-MM-DD HH:MM:SS"). */
    suspend fun completeTask(connection: ServerConnection, id: Int, doneTime: String) {
        execute(
            connection,
            HttpMethod.Post,
            listOf(TASKS, id.toString(), "complete"),
            body = jsonBody(buildJsonObject { put("done_time", doneTime) }),
        )
    }

    /** Grocy's "Undo task" of task [id]: it is to do again. */
    suspend fun undoTask(connection: ServerConnection, id: Int) {
        execute(
            connection,
            HttpMethod.Post,
            listOf(TASKS, id.toString(), "undo"),
            body = jsonBody(JsonObject(emptyMap())),
        )
    }

    /**
     * The objects of the userentity [userentity]. Grocy's list has no field values, they are
     * under the entity's name of the fields, not under "userobjects": [userobjectValues].
     */
    suspend fun userobjects(
        connection: ServerConnection,
        userentity: Userentity,
    ): List<Userobject> =
        get<List<UserobjectDto>>(connection, "objects", USEROBJECTS)
            .filter { it.userentityId == userentity.id }
            .map { Userobject(it.id, userentity.id) }

    /** The field values of object [id] of the entity whose fields are [userfieldEntity]. */
    suspend fun userobjectValues(
        connection: ServerConnection,
        userfieldEntity: String,
        id: Int,
    ): Map<String, String?> {
        val answer = get<JsonElement>(connection, "userfields", userfieldEntity, id.toString())
        // Without any fields PHP's empty array arrives as a JSON list
        return (answer as? JsonObject).orEmpty().mapValues { (_, value) ->
            (value as? JsonPrimitive)?.contentOrNull
        }
    }

    /** Creates an object of the entity [userentityId] or re-saves object [id], returns its id. */
    suspend fun saveUserobject(connection: ServerConnection, id: Int, userentityId: Int): Int =
        saveObject(
            connection,
            USEROBJECTS,
            id,
            buildJsonObject { put("userentity_id", userentityId) },
        )

    suspend fun userentities(connection: ServerConnection): List<Userentity> =
        get<List<UserentityDto>>(connection, "objects", USERENTITIES).map { it.toModel() }

    suspend fun userentity(connection: ServerConnection, id: Int): Userentity =
        get<UserentityDto>(connection, "objects", USERENTITIES, id.toString()).toModel()

    suspend fun saveUserentity(connection: ServerConnection, userentity: Userentity): Int =
        saveObject(connection, USERENTITIES, userentity.id, userentity.toJson())

    /** All users; needs Grocy's permission to read users. */
    suspend fun users(connection: ServerConnection): List<User> =
        get<List<UserDto>>(connection, "users").map { it.toModel() }

    /**
     * Creates [user] (its id is ignored) with [password] or edits it, keeping its password while
     * [password] is null, and returns its id. Grocy answers a new user without its id, so it is
     * looked up by the username, which Grocy keeps unique.
     */
    suspend fun saveUser(connection: ServerConnection, user: User, password: String?): Int {
        val json = buildJsonObject {
            put("username", user.username)
            // Grocy's edit takes no null names
            put("first_name", user.firstName.orEmpty())
            put("last_name", user.lastName.orEmpty())
            // Grocy reads the key always; null keeps the password
            put("password", password)
            put("picture_file_name", user.pictureFileName)
        }
        if (user.id != NEW_OBJECT_ID) {
            execute(
                connection,
                HttpMethod.Put,
                listOf(USERS, user.id.toString()),
                body = jsonBody(json),
            )
            return user.id
        }
        execute(connection, HttpMethod.Post, listOf(USERS), body = jsonBody(json))
        return users(connection).firstOrNull { it.username == user.username }?.id
            ?: throw GrocyApiException.NotGrocyServer()
    }

    suspend fun deleteUser(connection: ServerConnection, id: Int) {
        execute(connection, HttpMethod.Delete, listOf(USERS, id.toString()))
    }

    /** Grocy's permission tree, every permission with its parent. */
    suspend fun permissions(connection: ServerConnection): List<GrocyPermission> =
        get<List<PermissionDto>>(connection, "objects", PERMISSION_HIERARCHY)
            .mapNotNull { it.toModel() }

    /** The ids of the permissions granted to user [userId]; needs Grocy's "ADMIN". */
    suspend fun userPermissions(connection: ServerConnection, userId: Int): Set<Int> =
        get<List<UserPermissionDto>>(connection, USERS, userId.toString(), "permissions")
            .mapNotNull { it.permissionId }
            .toSet()

    /** Grants user [userId] exactly [permissionIds], like Grocy's "Save" of its permissions. */
    suspend fun setUserPermissions(
        connection: ServerConnection,
        userId: Int,
        permissionIds: Collection<Int>,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf(USERS, userId.toString(), "permissions"),
            body = jsonBody(
                buildJsonObject {
                    put("permissions", JsonArray(permissionIds.sorted().map { JsonPrimitive(it) }))
                },
            ),
        )
    }

    /** The user picture [fileName], scaled by Grocy to at most [maxWidth] pixels. */
    suspend fun userPicture(
        connection: ServerConnection,
        fileName: String,
        maxWidth: Int,
    ): ByteArray {
        val response = execute(
            connection,
            HttpMethod.Get,
            listOf("files", USER_PICTURES, Base64.encode(fileName.encodeToByteArray())),
            query = listOf("force_serve_as" to "picture", "best_fit_width" to maxWidth.toString()),
        )
        return response.bodyAsBytes()
    }

    /** Uploads a user picture; Grocy never overwrites a file, so [fileName] must be new. */
    suspend fun uploadUserPicture(
        connection: ServerConnection,
        fileName: String,
        bytes: ByteArray,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("files", USER_PICTURES, Base64.encode(fileName.encodeToByteArray())),
            body = ByteArrayContent(bytes, ContentType.Application.OctetStream),
        )
    }

    suspend fun deleteUserPicture(connection: ServerConnection, fileName: String) {
        execute(
            connection,
            HttpMethod.Delete,
            listOf("files", USER_PICTURES, Base64.encode(fileName.encodeToByteArray())),
        )
    }

    suspend fun productBarcodes(connection: ServerConnection): List<ProductBarcode> =
        get<List<ProductBarcodeDto>>(connection, "objects", PRODUCT_BARCODES)
            .map { it.toModel() }

    suspend fun productBarcode(connection: ServerConnection, id: Int): ProductBarcode =
        get<ProductBarcodeDto>(connection, "objects", PRODUCT_BARCODES, id.toString()).toModel()

    /**
     * Grocy's "External barcode lookup": its plugin looks [barcode] up and the server creates the
     * product it finds, with that barcode. Returns the product's id, null when nothing was found.
     */
    suspend fun externalBarcodeLookup(connection: ServerConnection, barcode: String): Int? {
        val response = execute(
            connection,
            HttpMethod.Get,
            listOf("stock", "barcodes", "external-lookup", barcode),
            listOf("add" to "true"),
        )
        return decode<ExternalBarcodeLookupDto?>(response)?.id
    }

    /** Creates the barcode without id or updates it; returns its id. */
    suspend fun saveProductBarcode(connection: ServerConnection, barcode: ProductBarcode): Int =
        saveObject(connection, PRODUCT_BARCODES, barcode.id, barcode.toJson())

    /** The defined conversions: default ones and the overrides of products. */
    suspend fun quantityUnitConversions(
        connection: ServerConnection,
    ): List<QuantityUnitConversion> =
        get<List<QuantityUnitConversionDto>>(connection, "objects", QU_CONVERSIONS)
            .map { it.toModel() }

    suspend fun quantityUnitConversion(
        connection: ServerConnection,
        id: Int,
    ): QuantityUnitConversion =
        get<QuantityUnitConversionDto>(connection, "objects", QU_CONVERSIONS, id.toString())
            .toModel()

    suspend fun saveQuantityUnitConversion(
        connection: ServerConnection,
        conversion: QuantityUnitConversion,
    ): Int = saveObject(connection, QU_CONVERSIONS, conversion.id, conversion.toJson())

    /** Every conversion Grocy derived, per product and for all products. */
    suspend fun resolvedQuantityUnitConversions(
        connection: ServerConnection,
    ): List<ResolvedQuantityUnitConversion> =
        get<List<ResolvedQuantityUnitConversionDto>>(
            connection,
            "objects",
            "quantity_unit_conversions_resolved",
        ).map { it.toModel() }

    suspend fun shoppingLists(connection: ServerConnection): List<ShoppingList> =
        get<List<ShoppingListDto>>(connection, "objects", "shopping_lists").map { it.toModel() }

    /**
     * Puts [productAmount] (in the stock unit) of the product on shopping list [listId], shown
     * in unit [quId], like Grocy's "Add to shopping list": an item of the product on that list
     * gets the amount added, done or not, and [note] replaces its note, also an empty one.
     * Returns the id of the product's item, null if it is not found or
     * could not be asked for.
     *
     * @throws GrocyApiException only if the product was not added: once Grocy took it, a failed
     *   question for the item must not make a caller add it a second time.
     */
    suspend fun addProductToShoppingList(
        connection: ServerConnection,
        productId: Int,
        listId: Int,
        productAmount: Double,
        quId: Int?,
        note: String?,
    ): Int? {
        execute(
            connection,
            HttpMethod.Post,
            listOf("stock", "shoppinglist", "add-product"),
            body = jsonBody(
                buildJsonObject {
                    put("product_id", productId)
                    put("list_id", listId)
                    put("product_amount", productAmount)
                    quId?.let { put("qu_id", it) }
                    note?.takeIf { it.isNotBlank() }?.let { put("note", it) }
                },
            ),
        )
        // Grocy answers without the item, its userfields need its id
        return try {
            shoppingListItemsOf(connection, productId, listId).firstOrNull()?.id
        } catch (_: GrocyApiException) {
            null
        }
    }

    /** The items of the product on shopping list [listId] as the server has them now. */
    suspend fun shoppingListItemsOf(
        connection: ServerConnection,
        productId: Int,
        listId: Int,
    ): List<ShoppingListItem> = get<List<ShoppingListItemDto>>(
        connection,
        "objects",
        SHOPPING_LIST_ITEMS,
        query = listOf(
            "query[]" to "product_id=$productId",
            "query[]" to "shopping_list_id=$listId",
        ),
    ).map { it.toModel() }

    /** Changes only the item's [amount] (in the stock unit) and [note]. */
    suspend fun setShoppingListItemAmount(
        connection: ServerConnection,
        id: Int,
        amount: Double,
        note: String?,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("objects", SHOPPING_LIST_ITEMS, id.toString()),
            body = jsonBody(
                buildJsonObject {
                    put("amount", amount)
                    put("note", note)
                },
            ),
        )
    }

    /** Every item of every shopping list, with their userfields. */
    suspend fun shoppingListItems(connection: ServerConnection): List<ShoppingListItem> =
        get<List<ShoppingListItemDto>>(connection, "objects", SHOPPING_LIST_ITEMS)
            .map { it.toModel() }

    suspend fun shoppingListItem(connection: ServerConnection, id: Int): ShoppingListItem =
        get<ShoppingListItemDto>(connection, "objects", SHOPPING_LIST_ITEMS, id.toString())
            .toModel()

    /** Creates the item (id [NEW_OBJECT_ID]) or saves it like Grocy's item form; returns its id. */
    suspend fun saveShoppingListItem(connection: ServerConnection, item: ShoppingListItem): Int =
        saveObject(connection, SHOPPING_LIST_ITEMS, item.id, item.toJson())

    /**
     * Checks the item off, or on again; only `done` is sent, so what others changed on the item
     * in the meantime stays. [GrocyApiException.HttpError] once the item is gone.
     */
    suspend fun setShoppingListItemDone(connection: ServerConnection, id: Int, done: Boolean) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("objects", SHOPPING_LIST_ITEMS, id.toString()),
            body = jsonBody(buildJsonObject { put("done", flag(done)) }),
        )
    }

    suspend fun shoppingList(connection: ServerConnection, id: Int): ShoppingList =
        get<ShoppingListDto>(connection, "objects", SHOPPING_LISTS, id.toString()).toModel()

    /** Creates the list (id [NEW_OBJECT_ID]) or renames it; returns its id. */
    suspend fun saveShoppingList(connection: ServerConnection, list: ShoppingList): Int =
        saveObject(connection, SHOPPING_LISTS, list.id, list.toJson())

    /** Saves the list's "Notes" as HTML, which Grocy cleans up itself. */
    suspend fun saveShoppingListDescription(
        connection: ServerConnection,
        listId: Int,
        description: String,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("objects", SHOPPING_LISTS, listId.toString()),
            body = jsonBody(buildJsonObject { put("description", description) }),
        )
    }

    /**
     * Copies list [listId] with its items like Grocy's "Copy" (named "Copy of ...") and returns
     * the copy's id.
     */
    suspend fun copyShoppingList(connection: ServerConnection, listId: Int): Int {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("stock", "shoppinglist", "copy"),
            body = jsonBody(buildJsonObject { put("list_id", listId) }),
        )
        return decode<CreatedObjectDto>(response).createdObjectId
            ?: throw GrocyApiException.NotGrocyServer()
    }

    /** Removes the items of list [listId], only the done ones with [doneOnly]. */
    suspend fun clearShoppingList(connection: ServerConnection, listId: Int, doneOnly: Boolean) {
        execute(
            connection,
            HttpMethod.Post,
            listOf("stock", "shoppinglist", "clear"),
            body = jsonBody(
                buildJsonObject {
                    put("list_id", listId)
                    put("done_only", doneOnly)
                },
            ),
        )
    }

    /**
     * Grocy's "Add products that are below defined min. stock amount": the server raises or
     * adds the items of those products.
     */
    suspend fun addMissingProductsToShoppingList(connection: ServerConnection, listId: Int) {
        shoppingListAction(connection, "add-missing-products", listId)
    }

    /** Adds the products with overdue stock that are on no list yet. */
    suspend fun addOverdueProductsToShoppingList(connection: ServerConnection, listId: Int) {
        shoppingListAction(connection, "add-overdue-products", listId)
    }

    /** Adds the products with expired stock that are on no list yet. */
    suspend fun addExpiredProductsToShoppingList(connection: ServerConnection, listId: Int) {
        shoppingListAction(connection, "add-expired-products", listId)
    }

    private suspend fun shoppingListAction(
        connection: ServerConnection,
        action: String,
        listId: Int,
    ) {
        execute(
            connection,
            HttpMethod.Post,
            listOf("stock", "shoppinglist", action),
            body = jsonBody(buildJsonObject { put("list_id", listId) }),
        )
    }

    /** Prints the list on the server's thermal printer, with Grocy's header if [printHeader]. */
    suspend fun printShoppingList(connection: ServerConnection, listId: Int, printHeader: Boolean) {
        execute(
            connection,
            HttpMethod.Get,
            listOf("print", "shoppinglist", "thermal"),
            query = listOf("list" to listId.toString(), "printHeader" to printHeader.toString()),
        )
    }

    /** Every stock entry of every product, with the userfields of entries. */
    suspend fun stockEntries(connection: ServerConnection): List<StockEntry> =
        get<List<StockEntryDto>>(connection, "objects", STOCK).map { it.toModel() }

    /** The stock entry [id]; [GrocyApiException.HttpError] once it is used up. */
    suspend fun stockEntry(connection: ServerConnection, id: Int): StockEntry =
        get<StockEntryDto>(connection, "objects", STOCK, id.toString()).toModel()

    /** Changes the stock entry like Grocy's "Edit stock entry"; returns its booking's id. */
    suspend fun editStockEntry(connection: ServerConnection, entry: StockEntry): Int? {
        val response = execute(
            connection,
            HttpMethod.Put,
            listOf("stock", "entry", entry.id.toString()),
            body = jsonBody(
                buildJsonObject {
                    put("amount", entry.amount)
                    put("best_before_date", entry.bestBeforeDate)
                    put("purchased_date", entry.purchasedDate)
                    put("price", entry.price)
                    put("open", entry.open)
                    put("location_id", entry.locationId)
                    put("shopping_location_id", entry.storeId)
                    put("note", entry.note.orEmpty())
                },
            ),
        )
        return decode<List<StockLogDto>>(response).firstOrNull()?.id
    }

    /**
     * Consumes exactly the whole stock entry, as spoiled if [spoiled], like Grocy's "Consume
     * this stock entry"; returns the booking's id for undoing it.
     */
    suspend fun consumeStockEntry(
        connection: ServerConnection,
        entry: StockEntry,
        spoiled: Boolean,
    ): Int? {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("stock", PRODUCTS, entry.productId.toString(), "consume"),
            body = jsonBody(
                buildJsonObject {
                    put("amount", entry.amount)
                    put("spoiled", spoiled)
                    entry.locationId?.let { put("location_id", it) }
                    put("stock_entry_id", entry.stockId)
                    put("exact_amount", true)
                },
            ),
        )
        return decode<List<StockLogDto>>(response).firstOrNull()?.id
    }

    /** Marks the whole stock entry as opened; returns the booking's id for undoing it. */
    suspend fun openStockEntry(connection: ServerConnection, entry: StockEntry): Int? {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("stock", PRODUCTS, entry.productId.toString(), "open"),
            body = jsonBody(
                buildJsonObject {
                    put("amount", entry.amount)
                    put("stock_entry_id", entry.stockId)
                },
            ),
        )
        return decode<List<StockLogDto>>(response).firstOrNull()?.id
    }

    /**
     * Consumes [amount] (in the stock unit) of the product like the buttons of Grocy's stock
     * overview, sub products standing in for a parent; returns the transaction for undoing it.
     */
    suspend fun consumeProduct(
        connection: ServerConnection,
        productId: Int,
        amount: Double,
        spoiled: Boolean,
    ): String? {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("stock", PRODUCTS, productId.toString(), "consume"),
            body = jsonBody(
                buildJsonObject {
                    put("amount", amount)
                    put("spoiled", spoiled)
                    put("allow_subproduct_substitution", true)
                },
            ),
        )
        return decode<List<StockLogDto>>(response).firstOrNull()?.transactionId
    }

    /**
     * Marks [amount] (in the stock unit) of the product as opened like the button of Grocy's
     * stock overview; returns the transaction for undoing it.
     */
    suspend fun openProduct(connection: ServerConnection, productId: Int, amount: Double): String? {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("stock", PRODUCTS, productId.toString(), "open"),
            body = jsonBody(
                buildJsonObject {
                    put("amount", amount)
                    put("allow_subproduct_substitution", true)
                },
            ),
        )
        return decode<List<StockLogDto>>(response).firstOrNull()?.transactionId
    }

    /** What Grocy's stock pages read of a product: amounts, last purchase, next due date. */
    suspend fun productStockDetails(connection: ServerConnection, productId: Int) =
        get<ProductStockDetailsDto>(connection, "stock", PRODUCTS, productId.toString())
            .toModel(productId)

    /**
     * The locations where the product has stock, with [includeSubProducts] also those of its
     * sub products, like Grocy's consume page.
     */
    suspend fun productLocationAmounts(
        connection: ServerConnection,
        productId: Int,
        includeSubProducts: Boolean,
    ): List<ProductLocationAmount> = get<List<ProductLocationAmountDto>>(
        connection,
        "stock",
        PRODUCTS,
        productId.toString(),
        "locations",
        query = subProductsQuery(includeSubProducts),
    ).map { it.toModel() }

    /** The product's stock entries in Grocy's consume order, see [productLocationAmounts]. */
    suspend fun productStockEntries(
        connection: ServerConnection,
        productId: Int,
        includeSubProducts: Boolean,
    ): List<StockEntry> = get<List<StockEntryDto>>(
        connection,
        "stock",
        PRODUCTS,
        productId.toString(),
        "entries",
        query = subProductsQuery(includeSubProducts),
    ).map { it.toModel() }

    /** The normal recipes (no meal plan entries), id to name, for the consume page. */
    suspend fun recipes(connection: ServerConnection): Map<Int, String> =
        get<List<RecipeDto>>(
            connection,
            "objects",
            "recipes",
            query = listOf("query[]" to "type=$NORMAL_RECIPE_TYPE"),
        )
            .filter { it.type == null || it.type == NORMAL_RECIPE_TYPE }
            .associate { it.id to it.name.orEmpty() }

    /** Grocy's normal recipes with their userfields, meal plan entries left out. */
    suspend fun recipeObjects(connection: ServerConnection): List<Recipe> =
        get<List<RecipeObjectDto>>(
            connection,
            "objects",
            RECIPES,
            query = listOf("query[]" to "type=$NORMAL_RECIPE_TYPE"),
        ).filter { it.isNormal }.map { it.toModel() }

    /**
     * The recipes Grocy keeps for its meal plan by itself (per day, week and planned recipe),
     * without what it computed for them.
     */
    suspend fun mealPlanRecipes(connection: ServerConnection): List<MealPlanRecipe> =
        get<List<RecipeObjectDto>>(
            connection,
            "objects",
            RECIPES,
            query = listOf("query[]" to "type!=$NORMAL_RECIPE_TYPE"),
        ).mapNotNull { it.toMealPlanRecipe() }

    suspend fun recipe(connection: ServerConnection, id: Int): Recipe =
        get<RecipeObjectDto>(connection, "objects", RECIPES, id.toString()).toModel()

    /** Creates the recipe (id [NEW_OBJECT_ID]) or saves it like Grocy's form; returns its id. */
    suspend fun saveRecipe(connection: ServerConnection, recipe: Recipe): Int =
        saveObject(connection, RECIPES, recipe.id, recipe.toJson())

    /** Only the desired servings, like the servings field of Grocy's recipe page. */
    suspend fun saveDesiredServings(connection: ServerConnection, recipeId: Int, servings: Double) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("objects", RECIPES, recipeId.toString()),
            body = jsonBody(buildJsonObject { put("desired_servings", servings) }),
        )
    }

    /** What Grocy computed for every recipe at its desired servings. */
    suspend fun recipesFulfillment(connection: ServerConnection): List<RecipeFulfillment> =
        get<List<RecipeFulfillmentDto>>(connection, RECIPES, "fulfillment").map { it.toModel() }

    suspend fun recipeIngredients(connection: ServerConnection): List<RecipeIngredient> =
        get<List<RecipeIngredientDto>>(connection, "objects", RECIPE_INGREDIENTS)
            .map { it.toModel() }

    suspend fun recipeIngredient(connection: ServerConnection, id: Int): RecipeIngredient =
        get<RecipeIngredientDto>(connection, "objects", RECIPE_INGREDIENTS, id.toString())
            .toModel()

    /** Creates the ingredient (id [NEW_OBJECT_ID]) or saves it; returns its id. */
    suspend fun saveRecipeIngredient(
        connection: ServerConnection,
        ingredient: RecipeIngredient,
    ): Int = saveObject(connection, RECIPE_INGREDIENTS, ingredient.id, ingredient.toJson())

    suspend fun recipeNestings(connection: ServerConnection): List<RecipeNesting> =
        get<List<RecipeNestingDto>>(connection, "objects", RECIPE_NESTINGS).map { it.toModel() }

    suspend fun recipeNesting(connection: ServerConnection, id: Int): RecipeNesting =
        get<RecipeNestingDto>(connection, "objects", RECIPE_NESTINGS, id.toString()).toModel()

    /** Creates the included recipe (id [NEW_OBJECT_ID]) or saves it; returns its id. */
    suspend fun saveRecipeNesting(connection: ServerConnection, nesting: RecipeNesting): Int =
        saveObject(connection, RECIPE_NESTINGS, nesting.id, nesting.toJson())

    /** The ingredients of the normal recipes as Grocy resolved them, included recipes' too. */
    suspend fun resolvedRecipeIngredients(
        connection: ServerConnection,
    ): List<ResolvedRecipeIngredient> =
        get<List<ResolvedRecipeIngredientDto>>(
            connection,
            "objects",
            "recipes_pos_resolved",
            query = listOf("query[]" to "recipe_type=normal"),
        ).map { it.toModel() }

    /** Copies the recipe like Grocy's "Copy" (named "Copy of ...") and returns the copy's id. */
    suspend fun copyRecipe(connection: ServerConnection, id: Int): Int {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf(RECIPES, id.toString(), "copy"),
            body = jsonBody(JsonObject(emptyMap())),
        )
        return decode<CreatedObjectDto>(response).createdObjectId
            ?: throw GrocyApiException.NotGrocyServer()
    }

    /** Grocy's "Consume all ingredients needed by this recipe". */
    suspend fun consumeRecipe(connection: ServerConnection, id: Int) {
        execute(
            connection,
            HttpMethod.Post,
            listOf(RECIPES, id.toString(), "consume"),
            body = jsonBody(JsonObject(emptyMap())),
        )
    }

    /** Grocy's "Put missing products on shopping list", but those of [excludedProductIds]. */
    suspend fun addMissingRecipeProductsToShoppingList(
        connection: ServerConnection,
        id: Int,
        excludedProductIds: List<Int>,
    ) {
        execute(
            connection,
            HttpMethod.Post,
            listOf(RECIPES, id.toString(), "add-not-fulfilled-products-to-shoppinglist"),
            body = jsonBody(
                buildJsonObject {
                    put("excludedProductIds", JsonArray(excludedProductIds.map(::JsonPrimitive)))
                },
            ),
        )
    }

    /** Prints the recipe's grocycode on the label printer, from the server. */
    suspend fun printRecipeLabel(connection: ServerConnection, id: Int) {
        execute(connection, HttpMethod.Get, listOf(RECIPES, id.toString(), "printlabel"))
    }

    /** The sections of Grocy's meal plan, in their order. */
    suspend fun mealPlanSections(connection: ServerConnection): List<MealPlanSection> =
        get<List<MealPlanSectionDto>>(connection, "objects", MEAL_PLAN_SECTIONS)
            .map { it.toModel() }

    suspend fun mealPlanSection(connection: ServerConnection, id: Int): MealPlanSection =
        get<MealPlanSectionDto>(connection, "objects", MEAL_PLAN_SECTIONS, id.toString())
            .toModel()

    /** Creates the section (id [NEW_OBJECT_ID]) or saves it; returns its id. */
    suspend fun saveMealPlanSection(connection: ServerConnection, section: MealPlanSection): Int =
        saveObject(connection, MEAL_PLAN_SECTIONS, section.id, section.toJson())

    /** Every entry of Grocy's meal plan. */
    suspend fun mealPlan(connection: ServerConnection): List<MealPlanEntry> =
        get<List<MealPlanEntryDto>>(connection, "objects", MEAL_PLAN).map { it.toModel() }

    /** The meal plan's entries on [day] ("YYYY-MM-DD"), like Grocy's "Copy this day" reads them. */
    suspend fun mealPlanOfDay(connection: ServerConnection, day: String): List<MealPlanEntry> =
        get<List<MealPlanEntryDto>>(
            connection,
            "objects",
            MEAL_PLAN,
            query = listOf("query[]" to "day=$day"),
        ).map { it.toModel() }.filter { it.day == day }

    suspend fun mealPlanEntry(connection: ServerConnection, id: Int): MealPlanEntry =
        get<MealPlanEntryDto>(connection, "objects", MEAL_PLAN, id.toString()).toModel()

    /** Creates the entry (id [NEW_OBJECT_ID]) or saves it like Grocy's dialogs; returns its id. */
    suspend fun saveMealPlanEntry(connection: ServerConnection, entry: MealPlanEntry): Int =
        saveObject(connection, MEAL_PLAN, entry.id, entry.toJson())

    /** Grocy's "Mark this item as done" and "... as undone". */
    suspend fun setMealPlanEntryDone(connection: ServerConnection, id: Int, done: Boolean) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("objects", MEAL_PLAN, id.toString()),
            body = jsonBody(buildJsonObject { put("done", flag(done)) }),
        )
    }

    /**
     * Grocy's "Add to meal plan": [servings] of the recipe on [day] ("YYYY-MM-DD") in section
     * [sectionId].
     */
    suspend fun addRecipeToMealPlan(
        connection: ServerConnection,
        recipeId: Int,
        day: String,
        servings: Double,
        sectionId: Int,
    ) {
        execute(
            connection,
            HttpMethod.Post,
            listOf("objects", "meal_plan"),
            body = jsonBody(
                buildJsonObject {
                    put("day", day)
                    put("type", "recipe")
                    put("recipe_id", recipeId)
                    put("recipe_servings", servings)
                    put("section_id", sectionId)
                },
            ),
        )
    }

    /** The recipe picture [fileName], scaled by Grocy to at most [maxWidth] pixels. */
    suspend fun recipePicture(
        connection: ServerConnection,
        fileName: String,
        maxWidth: Int,
    ): ByteArray = picture(connection, RECIPE_PICTURES, fileName, maxWidth)

    /** Uploads a recipe picture; Grocy never overwrites a file, so [fileName] must be new. */
    suspend fun uploadRecipePicture(
        connection: ServerConnection,
        fileName: String,
        bytes: ByteArray,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("files", RECIPE_PICTURES, Base64.encode(fileName.encodeToByteArray())),
            body = ByteArrayContent(bytes, ContentType.Application.OctetStream),
        )
    }

    suspend fun deleteRecipePicture(connection: ServerConnection, fileName: String) {
        execute(
            connection,
            HttpMethod.Delete,
            listOf("files", RECIPE_PICTURES, Base64.encode(fileName.encodeToByteArray())),
        )
    }

    /** Grocy's "Purchase" of the product; returns its transaction for undoing it. */
    suspend fun purchaseProduct(
        connection: ServerConnection,
        productId: Int,
        booking: PurchaseBooking,
    ): BookingResult = bookProduct(connection, productId, "add", booking.toJson())

    /** Grocy's "Consume" page's booking; returns its transaction for undoing it. */
    suspend fun consumeProduct(
        connection: ServerConnection,
        productId: Int,
        booking: ConsumeBooking,
    ): BookingResult = bookProduct(connection, productId, "consume", booking.toJson())

    /** Grocy's "Mark as opened" of the consume page; returns its transaction. */
    suspend fun openProduct(
        connection: ServerConnection,
        productId: Int,
        booking: OpenBooking,
    ): BookingResult = bookProduct(connection, productId, "open", booking.toJson())

    /** Grocy's "Transfer"; returns its transaction for undoing it. */
    suspend fun transferProduct(
        connection: ServerConnection,
        productId: Int,
        booking: TransferBooking,
    ): BookingResult = bookProduct(connection, productId, "transfer", booking.toJson())

    /** Grocy's "Inventory"; returns its transaction for undoing it. */
    suspend fun inventoryProduct(
        connection: ServerConnection,
        productId: Int,
        booking: InventoryBooking,
    ): BookingResult = bookProduct(connection, productId, "inventory", booking.toJson())

    /** Posts a booking of the product; Grocy answers with the stock log rows it wrote. */
    private suspend fun bookProduct(
        connection: ServerConnection,
        productId: Int,
        action: String,
        body: JsonObject,
    ): BookingResult {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("stock", PRODUCTS, productId.toString(), action),
            body = jsonBody(body),
        )
        val first = decode<List<StockLogDto>>(response).firstOrNull()
        return BookingResult(first?.transactionId, first?.stockId)
    }

    private fun subProductsQuery(include: Boolean): List<Pair<String, String>> =
        if (include) listOf("include_sub_products" to "true") else emptyList()

    /** Undoes every booking of the transaction [transactionId], like Grocy's "Undo" messages. */
    suspend fun undoTransaction(connection: ServerConnection, transactionId: String) {
        execute(
            connection,
            HttpMethod.Post,
            listOf("stock", "transactions", transactionId, "undo"),
            body = jsonBody(JsonObject(emptyMap())),
        )
    }

    /** Undoes the booking [bookingId] and the ones of the same action, like Grocy's "Undo". */
    suspend fun undoBooking(connection: ServerConnection, bookingId: Int) {
        execute(
            connection,
            HttpMethod.Post,
            listOf("stock", "bookings", bookingId.toString(), "undo"),
            body = jsonBody(JsonObject(emptyMap())),
        )
    }

    /**
     * The stock journal, newest first: bookings since [since] ("YYYY-MM-DD", all without), of
     * [productId] only if given.
     */
    suspend fun stockLog(
        connection: ServerConnection,
        since: String?,
        productId: Int? = null,
    ): List<StockLogEntry> = get<List<StockLogDto>>(
        connection,
        "objects",
        "stock_log",
        query = buildList {
            since?.let { add("query[]" to "row_created_timestamp>=$it") }
            productId?.let { add("query[]" to "product_id=$it") }
            add("order" to "row_created_timestamp:desc")
        },
    ).map { it.toModel() }

    /**
     * Bookings of the stock journal with their prices, for the price history of the spendings:
     * those matching every one of [conditions], Grocy's `query[]` filters like
     * "purchased_date>=2026-11-01".
     */
    suspend fun priceLog(
        connection: ServerConnection,
        conditions: List<String>,
    ): List<PriceLogRow> = get<List<PriceLogDto>>(
        connection,
        "objects",
        "stock_log",
        query = conditions.map { "query[]" to it },
    ).map { it.toModel() }

    /**
     * Grocy's public link to the calendar in iCal format, which holds a key of its own; the server
     * creates that key the first time. Never store or log it.
     */
    suspend fun calendarSharingLink(connection: ServerConnection): String =
        get<CalendarSharingLinkDto>(connection, "calendar", "ical", "sharing-link").url

    /** Saves one user setting, e.g. a stock setting, as Grocy's settings pages do. */
    suspend fun saveUserSetting(
        connection: ServerConnection,
        key: String,
        value: UserSettingValue,
    ) {
        val json = when (value) {
            is UserSettingValue.Flag -> JsonPrimitive(value.value)
            is UserSettingValue.Whole -> JsonPrimitive(value.value)
            is UserSettingValue.Number -> JsonPrimitive(value.value)
            is UserSettingValue.Text -> JsonPrimitive(value.value)
        }
        execute(
            connection,
            HttpMethod.Put,
            listOf("user", "settings", key),
            body = jsonBody(buildJsonObject { put("value", json) }),
        )
    }

    /** Prints the product's grocycode on the label printer, from the server. */
    suspend fun printProductLabel(connection: ServerConnection, productId: Int) {
        execute(
            connection,
            HttpMethod.Get,
            listOf("stock", PRODUCTS, productId.toString(), "printlabel"),
        )
    }

    /** Prints the stock entry's label on the label printer, from the server. */
    suspend fun printStockEntryLabel(connection: ServerConnection, entryId: Int) {
        execute(
            connection,
            HttpMethod.Get,
            listOf("stock", "entry", entryId.toString(), "printlabel"),
        )
    }

    /** Current stock, one entry per product that is in stock. */
    suspend fun stock(connection: ServerConnection): List<StockAmount> =
        get<List<StockDto>>(connection, "stock").map { it.toModel() }

    /** How much is missing of each product below its min. stock amount, by product id. */
    suspend fun missingProducts(connection: ServerConnection): Map<Int, Double> =
        get<VolatileStockDto>(connection, "stock", "volatile").missingProducts
            .associate { it.id to (it.amountMissing ?: 0.0) }

    /** The last purchase of every product purchased once. */
    suspend fun lastPurchases(connection: ServerConnection): List<ProductPurchase> =
        get<List<LastPurchaseDto>>(connection, "objects", "products_last_purchased")
            .map { it.toModel() }

    /** The average purchase price per stock unit of every product with prices, by product. */
    suspend fun averagePrices(connection: ServerConnection): Map<Int, Double> =
        get<List<AveragePriceDto>>(connection, "objects", "products_average_price")
            .mapNotNull { dto -> dto.price?.let { dto.productId to it } }
            .toMap()

    /** The amount of every product in stock per location. */
    suspend fun stockLocations(connection: ServerConnection): List<StockLocationAmount> =
        get<List<StockLocationDto>>(connection, "objects", "stock_current_locations")
            .map { it.toModel() }

    /** The products on any shopping list. */
    suspend fun productsOnShoppingLists(connection: ServerConnection): Set<Int> =
        get<List<ShoppingListItemDto>>(connection, "objects", "shopping_list")
            .mapNotNull { it.productId }
            .toSet()

    /**
     * Grocy's "Product overview" of an active product (disabled ones are rejected with
     * [GrocyApiException.HttpError]); [withPriceHistory] also downloads its purchase prices.
     */
    suspend fun productOverview(
        connection: ServerConnection,
        productId: Int,
        withPriceHistory: Boolean,
    ): ProductOverview = coroutineScope {
        val id = productId.toString()
        val priceHistory = if (withPriceHistory) {
            async {
                get<List<PriceHistoryDto>>(connection, "stock", PRODUCTS, id, "price-history")
                    .mapNotNull { it.toModel() }
            }
        } else {
            null
        }
        val details = get<ProductDetailsDto>(connection, "stock", PRODUCTS, id)
        details.toModel(productId, priceHistory?.await().orEmpty())
    }

    /** Definitions of the userfields of [entity], e.g. "products". */
    suspend fun userfields(connection: ServerConnection, entity: String): List<Userfield> =
        get<List<UserfieldDto>>(
            connection,
            "objects",
            USERFIELDS,
            query = listOf("query[]" to "entity=$entity"),
        ).map { it.toModel() }

    /** Definitions of the userfields of every entity. */
    suspend fun allUserfields(connection: ServerConnection): List<Userfield> =
        get<List<UserfieldDto>>(connection, "objects", USERFIELDS).map { it.toModel() }

    suspend fun userfield(connection: ServerConnection, id: Int): Userfield =
        get<UserfieldDto>(connection, "objects", USERFIELDS, id.toString()).toModel()

    suspend fun saveUserfield(connection: ServerConnection, userfield: Userfield): Int =
        saveObject(connection, USERFIELDS, userfield.id, userfield.toJson())

    /** Creates an object of [entity] for [id] 0 (returning Grocy's new id) or updates it. */
    private suspend fun saveObject(
        connection: ServerConnection,
        entity: String,
        id: Int,
        json: JsonObject,
    ): Int {
        if (id != NEW_OBJECT_ID) {
            execute(
                connection,
                HttpMethod.Put,
                listOf("objects", entity, id.toString()),
                body = jsonBody(json),
            )
            return id
        }
        val response =
            execute(connection, HttpMethod.Post, listOf("objects", entity), body = jsonBody(json))
        return decode<CreatedObjectDto>(response).createdObjectId
            ?: throw GrocyApiException.NotGrocyServer()
    }

    /** Creates [product] (its id is ignored) and returns the id Grocy gave it. */
    suspend fun addProduct(connection: ServerConnection, product: Product): Int {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("objects", PRODUCTS),
            body = jsonBody(product.toJson()),
        )
        return decode<CreatedObjectDto>(response).createdObjectId
            ?: throw GrocyApiException.NotGrocyServer()
    }

    suspend fun editProduct(connection: ServerConnection, product: Product) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("objects", PRODUCTS, product.id.toString()),
            body = jsonBody(product.toJson()),
        )
    }

    /** Deletes the object [id] of [entity] (the name of Grocy's `objects` path). */
    suspend fun deleteObject(connection: ServerConnection, entity: String, id: Int) {
        execute(connection, HttpMethod.Delete, listOf("objects", entity, id.toString()))
    }

    /** Copies the product like Grocy's "Copy" (named "Copy of ...") and returns the copy's id. */
    suspend fun copyProduct(connection: ServerConnection, id: Int): Int {
        val response = execute(
            connection,
            HttpMethod.Post,
            listOf("stock", PRODUCTS, id.toString(), "copy"),
            body = jsonBody(JsonObject(emptyMap())),
        )
        return decode<CreatedObjectDto>(response).createdObjectId
            ?: throw GrocyApiException.NotGrocyServer()
    }

    /** Replaces every use of product [removeId] by [keepId] and deletes [removeId]. */
    suspend fun mergeProducts(connection: ServerConnection, keepId: Int, removeId: Int) {
        merge(connection, listOf("stock", PRODUCTS), keepId, removeId)
    }

    /** Replaces every use of chore [removeId] by [keepId] and deletes [removeId]. */
    suspend fun mergeChores(connection: ServerConnection, keepId: Int, removeId: Int) {
        merge(connection, listOf(CHORES), keepId, removeId)
    }

    private suspend fun merge(
        connection: ServerConnection,
        path: List<String>,
        keepId: Int,
        removeId: Int,
    ) {
        execute(
            connection,
            HttpMethod.Post,
            path + listOf(keepId.toString(), "merge", removeId.toString()),
            body = jsonBody(JsonObject(emptyMap())),
        )
    }

    /** Saves the userfield [values] by field name of one object of [entity]. */
    suspend fun setUserfields(
        connection: ServerConnection,
        entity: String,
        objectId: Int,
        values: Map<String, String?>,
    ) {
        setUserfields(connection, entity, objectId.toString(), values)
    }

    /** Like the other [setUserfields] for objects with text ids, e.g. a stock entry's stock id. */
    suspend fun setUserfields(
        connection: ServerConnection,
        entity: String,
        objectId: String,
        values: Map<String, String?>,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("userfields", entity, objectId),
            body = jsonBody(JsonObject(values.mapValues { JsonPrimitive(it.value) })),
        )
    }

    /** The product picture [fileName], scaled by Grocy to at most [maxWidth] pixels. */
    suspend fun productPicture(
        connection: ServerConnection,
        fileName: String,
        maxWidth: Int,
    ): ByteArray = picture(connection, PRODUCT_PICTURES, fileName, maxWidth)

    private suspend fun picture(
        connection: ServerConnection,
        group: String,
        fileName: String,
        maxWidth: Int,
    ): ByteArray {
        val response = execute(
            connection,
            HttpMethod.Get,
            listOf("files", group, Base64.encode(fileName.encodeToByteArray())),
            query = listOf("force_serve_as" to "picture", "best_fit_width" to maxWidth.toString()),
        )
        return response.bodyAsBytes()
    }

    /** Uploads a product picture; Grocy never overwrites a file, so [fileName] must be new. */
    suspend fun uploadProductPicture(
        connection: ServerConnection,
        fileName: String,
        bytes: ByteArray,
    ) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("files", PRODUCT_PICTURES, Base64.encode(fileName.encodeToByteArray())),
            body = ByteArrayContent(bytes, ContentType.Application.OctetStream),
        )
    }

    suspend fun deleteProductPicture(connection: ServerConnection, fileName: String) {
        execute(
            connection,
            HttpMethod.Delete,
            listOf("files", PRODUCT_PICTURES, Base64.encode(fileName.encodeToByteArray())),
        )
    }

    /**
     * Uploads the file of a file or picture userfield; Grocy never overwrites a file, so
     * [fileName] must be new.
     */
    suspend fun uploadUserfile(connection: ServerConnection, fileName: String, bytes: ByteArray) {
        execute(
            connection,
            HttpMethod.Put,
            listOf("files", USER_FILES, Base64.encode(fileName.encodeToByteArray())),
            body = ByteArrayContent(bytes, ContentType.Application.OctetStream),
        )
    }

    suspend fun deleteUserfile(connection: ServerConnection, fileName: String) {
        execute(
            connection,
            HttpMethod.Delete,
            listOf("files", USER_FILES, Base64.encode(fileName.encodeToByteArray())),
        )
    }

    private suspend inline fun <reified T> get(
        connection: ServerConnection,
        vararg path: String,
        query: List<Pair<String, String>> = emptyList(),
    ): T {
        val response = execute(connection, HttpMethod.Get, path.toList(), query)
        return try {
            decode(response)
        } catch (e: GrocyApiException.NotGrocyServer) {
            // A proxy may show its login page at the server's own address instead of redirecting
            proxyLogins?.report(connection, e)
            throw e
        }
    }

    private suspend inline fun <reified T> decode(response: HttpResponse): T =
        try {
            response.body<T>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw GrocyApiException.NotGrocyServer(e)
        }

    /** Sends a request and maps failures to [GrocyApiException]s. */
    private suspend fun execute(
        connection: ServerConnection,
        method: HttpMethod,
        path: List<String>,
        query: List<Pair<String, String>> = emptyList(),
        body: OutgoingContent? = null,
    ): HttpResponse = try {
        checkedResponse(connection, method, path, query, body)
    } catch (e: GrocyApiException) {
        proxyLogins?.report(connection, e)
        throw e
    }

    private suspend fun checkedResponse(
        connection: ServerConnection,
        method: HttpMethod,
        path: List<String>,
        query: List<Pair<String, String>>,
        body: OutgoingContent?,
    ): HttpResponse {
        var response = send(connection, method, path, query, body)
        if (response.status == HttpStatusCode.Unauthorized &&
            connection is ServerConnection.HomeAssistant
        ) {
            // Also the answer to an expired ingress session, so one fresh session decides
            ingress.invalidate(connection)
            response = send(connection, method, path, query, body)
        }
        when {
            response.status == HttpStatusCode.Unauthorized -> throw GrocyApiException.Unauthorized()
            // Redirects Ktor does not follow (writes, HTTPS to HTTP) and, with status 0, those
            // the browser stopped
            response.status.value == 0 || response.status.value in REDIRECTS ->
                throw GrocyApiException.Redirected(redirectTarget(response))
            !response.status.isSuccess() -> throw GrocyApiException.HttpError(
                statusCode = response.status.value,
                serverMessage = errorMessageOf(response),
            )
        }
        if (connection is ServerConnection.HomeAssistant) {
            ingress.markUsed(connection)
        }
        return response
    }

    /** The server address a redirect points to, null where the browser hides it. */
    private fun redirectTarget(response: HttpResponse): String? =
        response.headers[HttpHeaders.Location]?.let { location ->
            serverUrlOf(URLBuilder(response.request.url).takeFrom(location).buildString())
        }

    /** Grocy explains rejected requests in `error_message`, e.g. a name that exists already. */
    private suspend fun errorMessageOf(response: HttpResponse): String? =
        try {
            GrocyJson.decodeFromString<ErrorDto>(response.bodyAsText()).errorMessage
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }

    private suspend fun send(
        connection: ServerConnection,
        method: HttpMethod,
        path: List<String>,
        query: List<Pair<String, String>>,
        body: OutgoingContent?,
    ): HttpResponse {
        val ingressSession = (connection as? ServerConnection.HomeAssistant)
            ?.let { ingress.session(it) }
        val baseUrl = connection.serverUrl + ingressSession?.ingressPath.orEmpty()
        val apiKey = connection.apiKey
        return request {
            httpClient.request(baseUrl) {
                this.method = method
                attributes.put(SecretsOrigin, originOf(Url(baseUrl)))
                url {
                    appendPathSegments("api", *path.toTypedArray())
                    query.forEach { (name, value) -> parameters.append(name, value) }
                    if (apiKey != null && apiKeyAsQueryParameter) {
                        parameters.append(API_KEY_HEADER, apiKey)
                    }
                }
                if (apiKey != null && !apiKeyAsQueryParameter) {
                    header(API_KEY_HEADER, apiKey)
                }
                (connection as? ServerConnection.ApiKey)?.let { apiKeyConnection ->
                    apiKeyConnection.headers.forEach { (name, value) -> header(name, value) }
                    apiKeyConnection.proxyCookies?.let { header(HttpHeaders.Cookie, it) }
                }
                if (ingressSession != null) {
                    header(HttpHeaders.Cookie, "$INGRESS_COOKIE=${ingressSession.sessionId}")
                }
                if (body != null) {
                    setBody(body)
                }
            }
        }
    }

    private suspend inline fun request(block: () -> HttpResponse): HttpResponse =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: GrocyApiException) {
            throw e
        } catch (e: Throwable) {
            // Throwable, not Exception: on Wasm a failed fetch arrives as a Kotlin Error
            throw connectionFailure(e)
        }

    companion object {
        /** Header name, and query parameter name where the header cannot be used. */
        const val API_KEY_HEADER = "GROCY-API-KEY"

        /** Id of objects that do not exist on the server yet. */
        const val NEW_OBJECT_ID = 0

        private const val PRODUCTS = "products"
        private const val PRODUCT_GROUPS = "product_groups"
        private const val LOCATIONS = "locations"
        private const val QUANTITY_UNITS = "quantity_units"
        private const val STORES = "shopping_locations"
        private const val CHORES = "chores"
        private const val CHORES_LOG = "chores_log"
        private const val BATTERIES = "batteries"
        private const val BATTERY_CHARGE_CYCLES = "battery_charge_cycles"
        private const val EQUIPMENT = "equipment"
        private const val EQUIPMENT_MANUALS = "equipmentmanuals"
        private const val USER_FILES = "userfiles"
        private const val TASK_CATEGORIES = "task_categories"
        private const val TASKS = "tasks"
        private const val USERENTITIES = "userentities"
        private const val USEROBJECTS = "userobjects"
        private const val USERFIELDS = "userfields"
        private const val USERS = "users"
        private const val USER_PICTURES = "userpictures"
        private const val PERMISSION_HIERARCHY = "permission_hierarchy"
        private const val PRODUCT_PICTURES = "productpictures"
        private const val RECIPES = "recipes"
        private const val RECIPE_INGREDIENTS = "recipes_pos"
        private const val RECIPE_NESTINGS = "recipes_nestings"
        private const val MEAL_PLAN = "meal_plan"
        private const val MEAL_PLAN_SECTIONS = "meal_plan_sections"
        private const val RECIPE_PICTURES = "recipepictures"
        private const val PRODUCT_BARCODES = "product_barcodes"
        private const val QU_CONVERSIONS = "quantity_unit_conversions"
        private const val STOCK = "stock"
        private const val SHOPPING_LIST_ITEMS = "shopping_list"
        private const val SHOPPING_LISTS = "shopping_lists"

        private const val INGRESS_COOKIE = "ingress_session"

        private val REDIRECTS = 300..399
    }
}

/**
 * JSON with exactly `application/json` as content type: Grocy compares the header as string and
 * rejects it with a charset parameter.
 */
private fun jsonBody(json: JsonObject): OutgoingContent =
    TextContent(json.toString(), ContentType.Application.Json)

private val ServerConnection.apiKey: String?
    get() = when (this) {
        is ServerConnection.ApiKey -> apiKey
        is ServerConnection.HomeAssistant -> apiKey
        is ServerConnection.Demo -> null
    }

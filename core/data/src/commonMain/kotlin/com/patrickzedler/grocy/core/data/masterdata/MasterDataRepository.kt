package com.patrickzedler.grocy.core.data.masterdata

import androidx.room3.withWriteTransaction
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.ProductOverviewEntity
import com.patrickzedler.grocy.core.database.ProductThumbnailEntity
import com.patrickzedler.grocy.core.database.ServerValueEntity
import com.patrickzedler.grocy.core.database.toEntity
import com.patrickzedler.grocy.core.database.toModel
import com.patrickzedler.grocy.core.model.GrocyPermission
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.SystemInfo
import com.patrickzedler.grocy.core.model.User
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
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettingValue
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.random.Random
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.json.Json

/**
 * Grocy's master data, offline first: screens read the local [GrocyDatabase], [refresh]
 * downloads the server's state into it. Changes are online only and update the database with
 * what the server saved.
 *
 * @param connection the logged in server, null after a logout.
 */
class MasterDataRepository(
    private val api: GrocyApi,
    private val database: GrocyDatabase,
    private val connection: suspend () -> ServerConnection?,
    private val random: Random = Random.Default,
    // One for all repositories, so downloads that start together ask the server once
    private val changes: ServerChanges = ServerChanges(api, database),
) {

    private val dao = database.masterDataDao()

    val products: Flow<List<Product>> =
        dao.observeProducts().map { list -> list.map { it.toModel() } }

    val productGroups: Flow<List<ProductGroup>> =
        dao.observeProductGroups().map { list -> list.map { it.toModel() } }

    val locations: Flow<List<Location>> =
        dao.observeLocations().map { list -> list.map { it.toModel() } }

    val quantityUnits: Flow<List<QuantityUnit>> =
        dao.observeQuantityUnits().map { list -> list.map { it.toModel() } }

    val stores: Flow<List<Store>> = dao.observeStores().map { list -> list.map { it.toModel() } }

    val productBarcodes: Flow<List<ProductBarcode>> =
        dao.observeProductBarcodes().map { list -> list.map { it.toModel() } }

    val stock: Flow<List<StockAmount>> =
        dao.observeStock().map { list -> list.map { it.toModel() } }

    /** The defined conversions, default ones and the overrides of products. */
    val quantityUnitConversions: Flow<List<QuantityUnitConversion>> =
        dao.observeQuantityUnitConversions().map { list -> list.map { it.toModel() } }

    /** Every conversion Grocy derived from the defined ones. */
    val resolvedQuantityUnitConversions: Flow<List<ResolvedQuantityUnitConversion>> =
        dao.observeResolvedQuantityUnitConversions().map { list -> list.map { it.toModel() } }

    val shoppingLists: Flow<List<ShoppingList>> =
        dao.observeShoppingLists().map { list -> list.map { it.toModel() } }

    val chores: Flow<List<Chore>> = dao.observeChores().map { list -> list.map { it.toModel() } }

    val batteries: Flow<List<Battery>> =
        dao.observeBatteries().map { list -> list.map { it.toModel() } }

    val taskCategories: Flow<List<TaskCategory>> =
        dao.observeTaskCategories().map { list -> list.map { it.toModel() } }

    val userentities: Flow<List<Userentity>> =
        dao.observeUserentities().map { list -> list.map { it.toModel() } }

    /** The server's users; empty when the API key's user may not read them. */
    val users: Flow<List<User>> = dao.observeUsers().map { list -> list.map { it.toModel() } }

    /** The logged in user, known once the users, chores or tasks were downloaded. */
    val currentUserId: Flow<Int?> =
        dao.observeServerValue(CURRENT_USER_ID).map { it?.json?.toIntOrNull() }

    /** The userfields of every entity, ordered by entity and like Grocy's forms. */
    val allUserfields: Flow<List<Userfield>> =
        dao.observeAllUserfields().map { list -> list.map { it.toModel() } }

    /** Grocy's defaults until the server's configuration was downloaded once. */
    val serverConfig: Flow<ServerConfig> =
        observeValue(SERVER_CONFIG, ServerConfig.serializer(), ServerConfig())

    val userSettings: Flow<UserSettings> =
        observeValue(USER_SETTINGS, UserSettings.serializer(), UserSettings())

    /** Version of the server, null until it was downloaded once. */
    val systemInfo: Flow<SystemInfo?> =
        observeValue(SYSTEM_INFO, SystemInfo.serializer().nullable, null)

    fun product(id: Int): Flow<Product?> = dao.observeProduct(id).map { it?.toModel() }

    /** The stored "Product overview" of a product, null until it was downloaded once. */
    fun productOverview(productId: Int): Flow<ProductOverview?> =
        dao.observeProductOverview(productId).map { entity ->
            entity?.let { decodeOrNull(ProductOverview.serializer(), it.json) }
        }

    /**
     * Downloads the "Product overview" of an active product and stores it for offline use.
     *
     * @param withPriceHistory false when the server does not track prices.
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun refreshProductOverview(productId: Int, withPriceHistory: Boolean) {
        changes.download("product_overview $productId $withPriceHistory", requireConnection()) {
            val overview = api.productOverview(requireConnection(), productId, withPriceHistory)
            val json = Json.encodeToString(ProductOverview.serializer(), overview)
            dao.upsertProductOverview(ProductOverviewEntity(productId, json))
        }
    }

    fun userfields(entity: String): Flow<List<Userfield>> =
        dao.observeUserfields(entity).map { list -> list.map { it.toModel() } }

    /**
     * Downloads all master data and replaces the local copy at once.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline; the local
     *   data stays as it was.
     */
    suspend fun refresh() {
        changes.download("master_data", requireConnection(), oncePerProcess = true) {
            val connection = requireConnection()
            val download = coroutineScope {
                val products = async { api.products(connection) }
                val groups = async { api.productGroups(connection) }
                val locations = async { api.locations(connection) }
                val units = async { api.quantityUnits(connection) }
                val stores = async { api.stores(connection) }
                val barcodes = async { api.productBarcodes(connection) }
                val conversions = async { api.quantityUnitConversions(connection) }
                val resolved = async { api.resolvedQuantityUnitConversions(connection) }
                val shoppingLists = async { api.shoppingLists(connection) }
                val stock = async { api.stock(connection) }
                val chores = async { api.chores(connection) }
                val batteries = async { api.batteries(connection) }
                val taskCategories = async { api.taskCategories(connection) }
                val userentities = async { api.userentities(connection) }
                val userfields = async { api.allUserfields(connection) }
                // Reading users needs a permission of its own, the rest works without them
                val users = async { usersOrNull(connection) { userfields.await() } }
                val config = async { api.serverConfig(connection) }
                val settings = async { api.userSettings(connection) }
                val systemInfo = async { api.systemInfo(connection) }
                Download(
                    products = products.await(),
                    productGroups = groups.await(),
                    locations = locations.await(),
                    quantityUnits = units.await(),
                    stores = stores.await(),
                    barcodes = barcodes.await(),
                    conversions = conversions.await(),
                    resolvedConversions = resolved.await(),
                    shoppingLists = shoppingLists.await(),
                    stock = stock.await(),
                    chores = chores.await(),
                    batteries = batteries.await(),
                    taskCategories = taskCategories.await(),
                    userentities = userentities.await(),
                    users = users.await(),
                    userfields = userfields.await(),
                    config = config.await(),
                    settings = settings.await(),
                    systemInfo = systemInfo.await(),
                )
            }
            database.withWriteTransaction {
                dao.deleteProducts()
                dao.insertProducts(download.products.map { it.toEntity() })
                dao.deleteProductGroups()
                dao.insertProductGroups(download.productGroups.map { it.toEntity() })
                dao.deleteLocations()
                dao.insertLocations(download.locations.map { it.toEntity() })
                dao.deleteQuantityUnits()
                dao.insertQuantityUnits(download.quantityUnits.map { it.toEntity() })
                dao.deleteStores()
                dao.insertStores(download.stores.map { it.toEntity() })
                dao.deleteProductBarcodes()
                dao.insertProductBarcodes(download.barcodes.map { it.toEntity() })
                dao.deleteQuantityUnitConversions()
                dao.insertQuantityUnitConversions(download.conversions.map { it.toEntity() })
                storeResolvedConversions(download.resolvedConversions)
                dao.deleteShoppingLists()
                dao.insertShoppingLists(download.shoppingLists.map { it.toEntity() })
                dao.deleteStock()
                dao.insertStock(download.stock.map { it.toEntity() })
                dao.deleteChores()
                dao.insertChores(download.chores.map { it.toEntity() })
                dao.deleteBatteries()
                dao.insertBatteries(download.batteries.map { it.toEntity() })
                dao.deleteTaskCategories()
                dao.insertTaskCategories(download.taskCategories.map { it.toEntity() })
                dao.deleteUserentities()
                dao.insertUserentities(download.userentities.map { it.toEntity() })
                // Without the permission the stored users stay, they still name assignments
                download.users?.let { users ->
                    dao.deleteUsers()
                    dao.insertUsers(users.map { it.toEntity() })
                }
                dao.deleteUserfields()
                dao.insertUserfields(download.userfields.map { it.toEntity() })
                storeConfiguration(download.config, download.settings, download.systemInfo)
                dao.deleteUnusedThumbnails()
                dao.deleteUnusedProductOverviews()
            }
        }
    }

    /**
     * Downloads only what names, groups and counts the items of a shopping list, for the watch,
     * which never needs the rest of the master data.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline; the local
     *   data stays as it was.
     */
    suspend fun refreshShoppingListNames() {
        val connection = requireConnection()
        val download = coroutineScope {
            val products = async { api.products(connection) }
            val units = async { api.quantityUnits(connection) }
            val groups = async { api.productGroups(connection) }
            val stores = async { api.stores(connection) }
            val resolved = async { api.resolvedQuantityUnitConversions(connection) }
            val config = async { api.serverConfig(connection) }
            val settings = async { api.userSettings(connection) }
            ShoppingListNames(
                products = products.await(),
                units = units.await(),
                groups = groups.await(),
                stores = stores.await(),
                resolved = resolved.await(),
                config = config.await(),
                settings = settings.await(),
            )
        }
        database.withWriteTransaction {
            dao.deleteProducts()
            dao.insertProducts(download.products.map { it.toEntity() })
            dao.deleteQuantityUnits()
            dao.insertQuantityUnits(download.units.map { it.toEntity() })
            dao.deleteProductGroups()
            dao.insertProductGroups(download.groups.map { it.toEntity() })
            dao.deleteStores()
            dao.insertStores(download.stores.map { it.toEntity() })
            storeResolvedConversions(download.resolved)
            dao.upsertServerValue(value(SERVER_CONFIG, ServerConfig.serializer(), download.config))
            dao.upsertServerValue(
                value(USER_SETTINGS, UserSettings.serializer(), download.settings),
            )
        }
    }

    /**
     * Downloads only the locations, for the watch, which names the default location of its due
     * products and never needs the rest of the master data.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline; the local
     *   data stays as it was.
     */
    suspend fun refreshLocations() {
        val locations = api.locations(requireConnection())
        database.withWriteTransaction {
            dao.deleteLocations()
            dao.insertLocations(locations.map { it.toEntity() })
        }
    }

    /**
     * Downloads only the chores and the users they are assigned to, for the watch, which never
     * needs the rest of the master data.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline; the local
     *   data stays as it was.
     */
    suspend fun refreshChoresAndUsers() {
        val connection = requireConnection()
        val (chores, users) = coroutineScope {
            val chores = async { api.chores(connection) }
            val users = async { usersOrNull(connection) }
            chores.await() to users.await()
        }
        database.withWriteTransaction {
            dao.deleteChores()
            dao.insertChores(chores.map { it.toEntity() })
            // Without the permission the stored users stay, like in refresh
            users?.let {
                dao.deleteUsers()
                dao.insertUsers(it.map { user -> user.toEntity() })
            }
        }
    }

    private suspend fun storeResolvedConversions(resolved: List<ResolvedQuantityUnitConversion>) {
        dao.deleteResolvedQuantityUnitConversions()
        dao.insertResolvedQuantityUnitConversions(resolved.map { it.toEntity() })
    }

    /**
     * The users, null without Grocy's permission to read them; with [userfields] their values
     * of the fields Grocy's users have, one request per user, which only those fields are worth.
     */
    private suspend fun usersOrNull(
        connection: ServerConnection,
        userfields: (suspend () -> List<Userfield>)? = null,
    ): List<User>? {
        val users = try {
            api.users(connection)
        } catch (e: GrocyApiException.HttpError) {
            if (e.statusCode == HTTP_FORBIDDEN) return null else throw e
        }
        if (userfields == null || userfields().none { it.entity == USERS }) return users
        val parallel = Semaphore(MAX_PARALLEL_VALUE_REQUESTS)
        return coroutineScope {
            users.map { user ->
                async {
                    parallel.withPermit {
                        user.copy(userfields = api.userobjectValues(connection, USERS, user.id))
                    }
                }
            }.awaitAll()
        }
    }

    /**
     * Downloads the users with their userfield values for Grocy's users page.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.HttpError] 403 without the permission to
     *   read users; the stored users stay as they were.
     */
    suspend fun refreshUsers() {
        changes.download("users", requireConnection()) {
            val connection = requireConnection()
            val users = coroutineScope {
                val users = async { usersOrNull(connection) { api.allUserfields(connection) } }
                refreshCurrentUser()
                users.await()
            } ?: throw GrocyApiException.HttpError(HTTP_FORBIDDEN, null)
            storeUsers(users)
        }
    }

    /**
     * Downloads who is logged in, e.g. for the settings' "Change password" of the own account.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun refreshCurrentUser() {
        val user = api.currentUser(requireConnection())
        dao.upsertServerValue(ServerValueEntity(CURRENT_USER_ID, user.id.toString()))
    }

    /**
     * The logged in user with their userfield values, for editing their own account, which
     * needs no permission to read the other users. Online only.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun currentUser(): User {
        val connection = requireConnection()
        val user = api.currentUser(connection)
        return user.copy(userfields = api.userobjectValues(connection, USERS, user.id))
    }

    private suspend fun storeUsers(users: List<User>) {
        database.withWriteTransaction {
            dao.deleteUsers()
            dao.insertUsers(users.map { it.toEntity() })
        }
    }

    /**
     * Creates [user] (id [NEW_OBJECT_ID]) with [password] or edits it like Grocy's user form,
     * keeping the password while [password] is null, then its changed [userfields] and its
     * [picture]; stores the users anew. Online only.
     *
     * @return the id of the user, new for a created one.
     * @throws GrocyApiException if the server cannot be reached or rejects the user.
     */
    suspend fun saveUser(
        user: User,
        password: String?,
        userfields: Map<String, String?> = emptyMap(),
        picture: PictureChange = PictureChange.Keep,
    ): Int {
        val connection = requireConnection()
        val oldPicture = user.pictureFileName
        val newPicture = (picture as? PictureChange.Replace)?.let { pictureFileName(it.fileName) }
        val saved = when (picture) {
            PictureChange.Keep -> user
            PictureChange.Delete -> user.copy(pictureFileName = null)
            is PictureChange.Replace -> user.copy(pictureFileName = newPicture)
        }
        val id = api.saveUser(connection, saved, password)
        if (userfields.isNotEmpty()) {
            api.setUserfields(connection, USERS, id, userfields)
        }
        if (picture is PictureChange.Replace && newPicture != null) {
            api.uploadUserPicture(connection, newPicture, picture.bytes)
        }
        // Like Grocy's form, which deletes the old file when the picture is removed or replaced
        if (picture != PictureChange.Keep && oldPicture != null) {
            runCatchingApi { api.deleteUserPicture(connection, oldPicture) }
        }
        usersOrNull(connection) { api.allUserfields(connection) }?.let { storeUsers(it) }
        return id
    }

    /** The user picture [fileName] as Grocy scales it for [maxWidth] pixels. */
    suspend fun userPicture(fileName: String, maxWidth: Int): ByteArray =
        api.userPicture(requireConnection(), fileName, maxWidth)

    /** Grocy's permission tree; reading it needs no permission. */
    suspend fun permissions(): List<GrocyPermission> = api.permissions(requireConnection())

    /** The permissions granted to user [userId]; needs Grocy's "ADMIN". */
    suspend fun userPermissions(userId: Int): Set<Int> =
        api.userPermissions(requireConnection(), userId)

    /** Grants user [userId] exactly [permissionIds]; needs Grocy's "ADMIN". */
    suspend fun setUserPermissions(userId: Int, permissionIds: Collection<Int>) {
        api.setUserPermissions(requireConnection(), userId, permissionIds)
    }

    /**
     * Downloads the server's version, configuration and the user's settings again, e.g. after
     * the server was updated or reconfigured.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun reloadConfiguration() {
        val connection = requireConnection()
        val (config, settings, systemInfo) = coroutineScope {
            val config = async { api.serverConfig(connection) }
            val settings = async { api.userSettings(connection) }
            val systemInfo = async { api.systemInfo(connection) }
            Triple(config.await(), settings.await(), systemInfo.await())
        }
        database.withWriteTransaction { storeConfiguration(config, settings, systemInfo) }
    }

    /**
     * Saves [newValue] as one of the user's settings ([key] like Grocy's, e.g.
     * "stock_due_soon_days"), then stores the user's settings as the server has them now.
     * Online only.
     *
     * @throws GrocyApiException if the server cannot be reached or rejects the value.
     */
    suspend fun saveUserSetting(key: String, newValue: UserSettingValue) {
        val connection = requireConnection()
        api.saveUserSetting(connection, key, newValue)
        val settings = api.userSettings(connection)
        dao.upsertServerValue(value(USER_SETTINGS, UserSettings.serializer(), settings))
    }

    /** Downloads only the server's version, which an update of the server changes. */
    suspend fun refreshSystemInfo(): SystemInfo {
        val systemInfo = api.systemInfo(requireConnection())
        dao.upsertServerValue(value(SYSTEM_INFO, SystemInfo.serializer(), systemInfo))
        return systemInfo
    }

    private suspend fun storeConfiguration(
        config: ServerConfig,
        settings: UserSettings,
        systemInfo: SystemInfo,
    ) {
        dao.upsertServerValue(value(SERVER_CONFIG, ServerConfig.serializer(), config))
        dao.upsertServerValue(value(USER_SETTINGS, UserSettings.serializer(), settings))
        dao.upsertServerValue(value(SYSTEM_INFO, SystemInfo.serializer(), systemInfo))
    }

    /**
     * The picture [fileName] of a product, scaled for the product list: stored for offline use,
     * downloaded once when missing.
     */
    suspend fun productThumbnail(fileName: String): ByteArray {
        dao.thumbnail(fileName)?.let { return it }
        val bytes = api.productPicture(requireConnection(), fileName, THUMBNAIL_WIDTH)
        dao.upsertThumbnail(ProductThumbnailEntity(fileName, bytes))
        return bytes
    }

    /**
     * Downloads the list pictures not stored yet, so the list shows them offline too. One the
     * server cannot deliver, e.g. a deleted file, does not keep the others from being stored.
     */
    suspend fun downloadMissingThumbnails() {
        dao.missingThumbnails().forEach { fileName ->
            try {
                productThumbnail(fileName)
            } catch (_: GrocyApiException.HttpError) {
                // The list shows its placeholder for it
            }
        }
    }

    /**
     * Creates or updates [product] on the server like Grocy's product form does, then stores
     * what the server saved. Online only.
     *
     * @param userfields changed userfield values by name; untouched fields are not sent.
     * @return the id of the product, new for a created one.
     * @throws GrocyApiException if the server cannot be reached or rejects the product.
     */
    suspend fun saveProduct(
        product: Product,
        userfields: Map<String, String?> = emptyMap(),
        picture: PictureChange = PictureChange.Keep,
    ): Int {
        val connection = requireConnection()
        val oldPicture = product.pictureFileName
        val newPicture = (picture as? PictureChange.Replace)?.let { pictureFileName(it.fileName) }
        val saved = when (picture) {
            PictureChange.Keep -> product
            PictureChange.Delete -> product.copy(pictureFileName = null)
            is PictureChange.Replace -> product.copy(pictureFileName = newPicture)
        }

        val id = if (product.id == NEW_OBJECT_ID) {
            api.addProduct(connection, saved)
        } else {
            api.editProduct(connection, saved)
            product.id
        }
        if (userfields.isNotEmpty()) {
            api.setUserfields(connection, PRODUCTS, id, userfields)
        }
        if (picture is PictureChange.Replace && newPicture != null) {
            api.uploadProductPicture(connection, newPicture, picture.bytes)
        }
        // Old pictures are removed only once the product no longer refers to them; a copy keeps
        // its original's file name, so it may still show it
        if (picture != PictureChange.Keep && oldPicture != null) {
            runCatchingApi {
                val stillUsed = api.productsWithPicture(connection, oldPicture)
                    .any { it.id != id && it.pictureFileName == oldPicture }
                if (!stillUsed) api.deleteProductPicture(connection, oldPicture)
            }
        }
        dao.upsertProduct(api.product(connection, id).toEntity())
        return id
    }

    /**
     * Creates the location (id [NEW_OBJECT_ID]) or updates it like Grocy's form does, then
     * stores what the server saved. Online only, like all following saves.
     *
     * @param userfields changed userfield values by name; untouched fields are not sent.
     * @return the id of the location, new for a created one.
     * @throws GrocyApiException if the server cannot be reached or rejects the location.
     */
    suspend fun saveLocation(location: Location, userfields: Map<String, String?>): Int =
        saveObject(LOCATIONS, userfields, { api.saveLocation(it, location) }) { connection, id ->
            dao.upsertLocation(api.location(connection, id).toEntity())
        }

    suspend fun saveStore(store: Store, userfields: Map<String, String?>): Int =
        saveObject(STORES, userfields, { api.saveStore(it, store) }) { connection, id ->
            dao.upsertStore(api.store(connection, id).toEntity())
        }

    suspend fun saveQuantityUnit(unit: QuantityUnit, userfields: Map<String, String?>): Int =
        saveObject(QUANTITY_UNITS, userfields, { api.saveQuantityUnit(it, unit) }) { c, id ->
            dao.upsertQuantityUnit(api.quantityUnit(c, id).toEntity())
        }

    suspend fun saveProductGroup(group: ProductGroup, userfields: Map<String, String?>): Int =
        saveObject(PRODUCT_GROUPS, userfields, { api.saveProductGroup(it, group) }) { c, id ->
            dao.upsertProductGroup(api.productGroup(c, id).toEntity())
        }

    suspend fun saveChore(chore: Chore, userfields: Map<String, String?>): Int =
        saveObject(
            CHORES,
            userfields,
            save = { api.saveChore(it, chore) },
            alongside = api::calculateNextChoreAssignment,
        ) { connection, id ->
            dao.upsertChore(api.chore(connection, id).toEntity())
        }

    suspend fun saveBattery(battery: Battery, userfields: Map<String, String?>): Int =
        saveObject(BATTERIES, userfields, { api.saveBattery(it, battery) }) { connection, id ->
            dao.upsertBattery(api.battery(connection, id).toEntity())
        }

    suspend fun saveTaskCategory(category: TaskCategory, userfields: Map<String, String?>): Int =
        saveObject(TASK_CATEGORIES, userfields, { api.saveTaskCategory(it, category) }) { c, id ->
            dao.upsertTaskCategory(api.taskCategory(c, id).toEntity())
        }

    /** Creates or updates a product's barcode like Grocy's barcode form. */
    suspend fun saveProductBarcode(barcode: ProductBarcode, userfields: Map<String, String?>): Int =
        saveObject(PRODUCT_BARCODES, userfields, { api.saveProductBarcode(it, barcode) }) { c, id ->
            dao.upsertProductBarcode(api.productBarcode(c, id).toEntity())
        }

    /**
     * Grocy's "External barcode lookup": the server's plugin creates the product it finds for
     * [barcode], which is then downloaded; returns its id, null when nothing was found.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun externalBarcodeLookup(barcode: String): Int? {
        val id = api.externalBarcodeLookup(requireConnection(), barcode) ?: return null
        refresh()
        return id
    }

    /**
     * Creates or updates a conversion like Grocy's conversion form; the conversions Grocy
     * derives change with it, so they are downloaded again.
     */
    suspend fun saveQuantityUnitConversion(
        conversion: QuantityUnitConversion,
        userfields: Map<String, String?>,
    ): Int = saveObject(
        entity = QU_CONVERSIONS,
        userfields = userfields,
        save = { api.saveQuantityUnitConversion(it, conversion) },
    ) { connection, id ->
        val saved = api.quantityUnitConversion(connection, id)
        val resolved = api.resolvedQuantityUnitConversions(connection)
        database.withWriteTransaction {
            dao.upsertQuantityUnitConversion(saved.toEntity())
            storeResolvedConversions(resolved)
        }
    }

    /** The objects of a userentity with their values, as last downloaded. */
    fun userobjects(userentityId: Int): Flow<List<Userobject>> =
        dao.observeUserobjects(userentityId).map { list -> list.map { it.toModel() } }

    /**
     * Downloads the objects of the userentity [name]. Not part of [refresh]: Grocy has their
     * values only one object per request, which only the entity's page is worth.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline; the stored
     *   objects stay as they were.
     */
    suspend fun refreshUserobjects(name: String) {
        changes.download("userobjects $name", requireConnection()) {
            val known = userentities.first().firstOrNull { it.name == name }
            // Opened from a link before the entities were downloaded
            if (known == null) refresh()
            val userentity = known ?: userentities.first().firstOrNull { it.name == name }
                ?: return@download
            val connection = requireConnection()
            val fieldEntity = USERENTITY_PREFIX + name
            val parallel = Semaphore(MAX_PARALLEL_VALUE_REQUESTS)
            val objects = coroutineScope {
                api.userobjects(connection, userentity).map { userobject ->
                    async {
                        parallel.withPermit {
                            userobject.copy(
                                userfields = api.userobjectValues(
                                    connection,
                                    fieldEntity,
                                    userobject.id,
                                ),
                            )
                        }
                    }
                }.awaitAll()
            }
            database.withWriteTransaction {
                dao.deleteUserobjects(userentity.id)
                dao.insertUserobjects(objects.map { it.toEntity() })
            }
        }
    }

    /** Creates or re-saves an object of [userentity] with the changed values of its fields. */
    suspend fun saveUserobject(
        userentity: Userentity,
        id: Int,
        userfields: Map<String, String?>,
    ): Int {
        val fieldEntity = USERENTITY_PREFIX + userentity.name
        return saveObject(
            entity = fieldEntity,
            userfields = userfields,
            save = { api.saveUserobject(it, id, userentity.id) },
        ) { connection, savedId ->
            val values = api.userobjectValues(connection, fieldEntity, savedId)
            dao.upsertUserobject(Userobject(savedId, userentity.id, values).toEntity())
        }
    }

    /** Userentities have no userfields of their own. */
    suspend fun saveUserentity(userentity: Userentity): Int =
        saveObject(USERENTITIES, emptyMap(), { api.saveUserentity(it, userentity) }) { c, id ->
            dao.upsertUserentity(api.userentity(c, id).toEntity())
        }

    suspend fun saveUserfield(userfield: Userfield): Int =
        saveObject(USERFIELDS, emptyMap(), { api.saveUserfield(it, userfield) }) { c, id ->
            dao.upsertUserfield(api.userfield(c, id).toEntity())
        }

    /**
     * Saves an object with [save], then its changed [userfields] and what [alongside] sends
     * (both at once), then stores the result.
     */
    private suspend fun saveObject(
        entity: String,
        userfields: Map<String, String?>,
        save: suspend (ServerConnection) -> Int,
        alongside: (suspend (ServerConnection, id: Int) -> Unit)? = null,
        store: suspend (ServerConnection, id: Int) -> Unit,
    ): Int {
        val connection = requireConnection()
        val id = save(connection)
        // The requests after saving are independent, so the form waits for one round trip less
        coroutineScope {
            if (alongside != null) launch { alongside(connection, id) }
            if (userfields.isNotEmpty()) {
                api.setUserfields(connection, entity, id, userfields)
            }
        }
        store(connection, id)
        return id
    }

    /** The name of equipment [id] as stored, which Grocy's question before deleting it shows. */
    suspend fun equipmentName(id: Int): String? =
        database.equipmentDao().observeEquipment().first().find { it.id == id }?.name

    /** The name of task [id] as stored, which Grocy's question before deleting it shows. */
    suspend fun taskName(id: Int): String? =
        database.taskDao().observeTasks().first().find { it.id == id }?.name

    /**
     * Deletes the object [id] of [entity] (one of the entity names below) on the server, which
     * removes everything that refers to it there, and its local copy. Online only.
     */
    suspend fun deleteObject(entity: String, id: Int) {
        // Grocy deletes users through a path of their own
        if (entity == USERS) {
            api.deleteUser(requireConnection(), id)
        } else {
            api.deleteObject(requireConnection(), entity, id)
        }
        when (entity) {
            PRODUCTS -> {
                dao.deleteProduct(id)
                dao.deleteProductOverview(id)
            }
            LOCATIONS -> dao.deleteLocation(id)
            STORES -> dao.deleteStore(id)
            QUANTITY_UNITS -> dao.deleteQuantityUnit(id)
            PRODUCT_GROUPS -> dao.deleteProductGroup(id)
            CHORES -> dao.deleteChore(id)
            BATTERIES -> dao.deleteBattery(id)
            TASK_CATEGORIES -> dao.deleteTaskCategory(id)
            TASKS -> database.taskDao().deleteTask(id)
            EQUIPMENT -> database.equipmentDao().deleteEquipment(id)
            USERENTITIES -> dao.deleteUserentity(id)
            USEROBJECTS -> dao.deleteUserobject(id)
            USERFIELDS -> dao.deleteUserfield(id)
            USERS -> dao.deleteUser(id)
            PRODUCT_BARCODES -> dao.deleteProductBarcode(id)
            QU_CONVERSIONS -> {
                dao.deleteQuantityUnitConversion(id)
                // Grocy derives the others anew
                val resolved = api.resolvedQuantityUnitConversions(requireConnection())
                database.withWriteTransaction { storeResolvedConversions(resolved) }
            }
        }
    }

    /** Copies the product on the server like Grocy's "Copy" and returns the copy's id. */
    suspend fun copyProduct(id: Int): Int {
        val connection = requireConnection()
        val copyId = api.copyProduct(connection, id)
        // Grocy copies the product's own conversions with it
        val (product, conversions, resolved) = coroutineScope {
            val product = async { api.product(connection, copyId) }
            val conversions = async { api.quantityUnitConversions(connection) }
            val resolved = async { api.resolvedQuantityUnitConversions(connection) }
            Triple(product.await(), conversions.await(), resolved.await())
        }
        database.withWriteTransaction {
            dao.upsertProduct(product.toEntity())
            dao.deleteQuantityUnitConversions()
            dao.insertQuantityUnitConversions(conversions.map { it.toEntity() })
            storeResolvedConversions(resolved)
        }
        return copyId
    }

    /**
     * Merges product [removeId] into [keepId] on the server, then downloads everything again:
     * the merge changes whatever referred to the removed product. Online only.
     */
    suspend fun mergeProducts(keepId: Int, removeId: Int) {
        api.mergeProducts(requireConnection(), keepId, removeId)
        refresh()
    }

    /** Prints chore [id]'s grocycode on the server's label printer. */
    suspend fun printChoreLabel(id: Int) {
        api.printChoreLabel(requireConnection(), id)
    }

    /** Merges chore [removeId] into [keepId] like [mergeProducts]. */
    suspend fun mergeChores(keepId: Int, removeId: Int) {
        api.mergeChores(requireConnection(), keepId, removeId)
        refresh()
    }

    /**
     * The picture [fileName] of a product, scaled by the server to [maxWidth] pixels; offline
     * the stored list picture, which is smaller.
     *
     * @throws GrocyApiException when it is neither stored nor downloadable.
     */
    suspend fun productPictureOrThumbnail(fileName: String, maxWidth: Int): ByteArray = try {
        productPicture(fileName, maxWidth)
    } catch (e: GrocyApiException) {
        dao.thumbnail(fileName) ?: throw e
    }

    /**
     * Uploads the file of a file or picture userfield under the new [fileName], online only;
     * see `encodeUserfieldFile` for the value that refers to it.
     */
    suspend fun uploadUserfile(fileName: String, bytes: ByteArray) {
        api.uploadUserfile(requireConnection(), fileName, bytes)
    }

    /** Removes a userfield's file nothing refers to anymore; a failure leaves it on the server. */
    suspend fun deleteUserfile(fileName: String) {
        runCatchingApi { api.deleteUserfile(requireConnection(), fileName) }
    }

    /** The picture [fileName] of a product, scaled by the server to [maxWidth] pixels. */
    suspend fun productPicture(fileName: String, maxWidth: Int): ByteArray =
        api.productPicture(requireConnection(), fileName, maxWidth)

    /** True once a complete download worked since the login, so empty tables are really empty. */
    val isEverythingDownloaded: Flow<Boolean> =
        dao.observeServerValue(EVERYTHING_DOWNLOADED).map { it != null }

    suspend fun markEverythingDownloaded() {
        storeServerValue(EVERYTHING_DOWNLOADED, "true")
    }

    /** A value the app keeps about the server, e.g. what it downloaded last; gone at logout. */
    suspend fun storedServerValue(key: String): String? = dao.observeServerValue(key).first()?.json

    suspend fun storeServerValue(key: String, value: String) {
        dao.upsertServerValue(ServerValueEntity(key, value))
    }

    /** Forgets the data of the server, e.g. on logout. */
    suspend fun clear() {
        database.clearAllTables()
    }

    private suspend fun requireConnection(): ServerConnection =
        connection() ?: throw GrocyApiException.Unauthorized()

    /** Like Grocy: random prefix (it never overwrites files) plus the cleaned original name. */
    private fun pictureFileName(originalName: String): String {
        val prefix = (1..2).joinToString("") { random.nextLong(0, Long.MAX_VALUE).toString(36) }
        return prefix + cleanFileName(originalName)
    }

    private fun <T> observeValue(key: String, serializer: KSerializer<T>, default: T): Flow<T> =
        dao.observeServerValue(key).map { value ->
            value?.let { decodeOrNull(serializer, it.json) } ?: default
        }

    private fun <T> value(key: String, serializer: KSerializer<T>, value: T) =
        ServerValueEntity(key, Json.encodeToString(serializer, value))

    private fun <T> decodeOrNull(serializer: KSerializer<T>, json: String): T? = try {
        lenientJson.decodeFromString(serializer, json)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private class ShoppingListNames(
        val products: List<Product>,
        val units: List<QuantityUnit>,
        val groups: List<ProductGroup>,
        val stores: List<Store>,
        val resolved: List<ResolvedQuantityUnitConversion>,
        val config: ServerConfig,
        val settings: UserSettings,
    )

    private class Download(
        val products: List<Product>,
        val productGroups: List<ProductGroup>,
        val locations: List<Location>,
        val quantityUnits: List<QuantityUnit>,
        val stores: List<Store>,
        val barcodes: List<ProductBarcode>,
        val conversions: List<QuantityUnitConversion>,
        val resolvedConversions: List<ResolvedQuantityUnitConversion>,
        val shoppingLists: List<ShoppingList>,
        val stock: List<StockAmount>,
        val chores: List<Chore>,
        val batteries: List<Battery>,
        val taskCategories: List<TaskCategory>,
        val userentities: List<Userentity>,
        /** Null without the permission to read users. */
        val users: List<User>?,
        val userfields: List<Userfield>,
        val config: ServerConfig,
        val settings: UserSettings,
        val systemInfo: SystemInfo,
    )

    companion object {
        /** Id of an object that does not exist on the server yet. */
        const val NEW_OBJECT_ID = GrocyApi.NEW_OBJECT_ID

        /** Id of a product that does not exist on the server yet. */
        const val NEW_PRODUCT_ID = NEW_OBJECT_ID

        // Grocy's entity names, e.g. of userfields
        private const val EVERYTHING_DOWNLOADED = "everything_downloaded"

        const val PRODUCTS = "products"
        const val LOCATIONS = "locations"
        const val STORES = "shopping_locations"
        const val QUANTITY_UNITS = "quantity_units"
        const val PRODUCT_GROUPS = "product_groups"
        const val CHORES = "chores"
        const val BATTERIES = "batteries"
        const val TASK_CATEGORIES = "task_categories"
        const val TASKS = "tasks"
        const val EQUIPMENT = "equipment"
        const val USERENTITIES = "userentities"
        const val USEROBJECTS = "userobjects"
        const val USERS = "users"
        private const val MAX_PARALLEL_VALUE_REQUESTS = 6
        const val USERFIELDS = "userfields"
        const val PRODUCT_BARCODES = "product_barcodes"
        const val QU_CONVERSIONS = "quantity_unit_conversions"
        const val SHOPPING_LIST = "shopping_list"

        /** Userfields of stock entries belong to their `stock_id`. */
        const val STOCK = "stock"

        /** Prefix of the userfield entity of a userentity, e.g. "userentity-books". */
        const val USERENTITY_PREFIX = "userentity-"

        private const val HTTP_FORBIDDEN = 403

        /** Server value of the logged in user's id, which chores and tasks store too. */
        const val CURRENT_USER_ID = "current_user_id"

        /** Pixels of a list picture: the 56.dp of the list on screens of up to 3.5x density. */
        const val THUMBNAIL_WIDTH = 196
        private const val SERVER_CONFIG = "server_config"
        private const val USER_SETTINGS = "user_settings"
        private const val SYSTEM_INFO = "system_info"
    }
}

/** What happens to a product's picture when it is saved. */
sealed interface PictureChange {
    data object Keep : PictureChange

    data object Delete : PictureChange

    /** A new picture, uploaded under a new name derived from [fileName]. */
    class Replace(val bytes: ByteArray, val fileName: String) : PictureChange
}

/** File name without spaces and characters other than ASCII, as Grocy's web frontend does it. */
fun cleanFileName(name: String): String = name.lowercase()
    .replace("ä", "ae")
    .replace("ö", "oe")
    .replace("ü", "ue")
    .replace("ß", "ss")
    .filter { it.code in 0x21..0x7E && it !in "/\\?%*:|\"<>" }
    .ifEmpty { "picture" }

/** Leftovers such as an old picture must not fail an otherwise saved change. */
private suspend fun runCatchingApi(block: suspend () -> Unit) {
    try {
        block()
    } catch (_: GrocyApiException) {
        // The file stays on the server, nothing refers to it anymore
    }
}

// Stored values of older versions may hold keys this version no longer knows
private val lenientJson = Json { ignoreUnknownKeys = true }

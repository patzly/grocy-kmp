package com.patrickzedler.grocy.feature.masterdata.api

import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.navigation.DetailRoute
import com.patrickzedler.grocy.core.navigation.Route
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * Overview of the master data categories, like Grocy's "Manage master data" menu; a detail of
 * the start screen, beside it where the window is wide enough.
 */
@Serializable
@SerialName("masterdata")
data object MasterDataRoute : DetailRoute

// Every list opens its objects as details, beside it where the window is wide enough; details
// without id create a new object

@Serializable
@SerialName("masterdata/products")
data object ProductsRoute : Route

/** Edits the product with [productId], or creates a new product without one. */
@Serializable
@SerialName("masterdata/product")
data class ProductRoute(
    val productId: Int? = null,
    /** A code a new product is created for, Grocy's "Add as new product and prefill barcode". */
    val barcode: String? = null,
    /** The text a new product is named after, Grocy's "Add as new product". */
    val name: String? = null,
    /** Back to the form that asked for the product once it is saved, like Grocy's `returnto`. */
    val returnsWhenSaved: Boolean = false,
    /** The product comes from the server's barcode lookup, the user's presets go over it. */
    val appliesPresets: Boolean = false,
    /** A new product starts with the values of this one, without name, barcodes and picture. */
    val copyOf: Int? = null,
) : DetailRoute

@Serializable
@SerialName("masterdata/locations")
data object LocationsRoute : Route

@Serializable
@SerialName("masterdata/location")
data class LocationRoute(val id: Int? = null) : DetailRoute

@Serializable
@SerialName("masterdata/stores")
data object StoresRoute : Route

@Serializable
@SerialName("masterdata/store")
data class StoreRoute(val id: Int? = null) : DetailRoute

@Serializable
@SerialName("masterdata/quantityunits")
data object QuantityUnitsRoute : Route

@Serializable
@SerialName("masterdata/quantityunit")
data class QuantityUnitRoute(val id: Int? = null) : DetailRoute

@Serializable
@SerialName("masterdata/productgroups")
data object ProductGroupsRoute : Route

@Serializable
@SerialName("masterdata/productgroup")
data class ProductGroupRoute(val id: Int? = null) : DetailRoute

@Serializable
@SerialName("masterdata/chores")
data object ChoresRoute : Route

/** The form of chore [id], of a new chore without one, filled in from chore [copyOf] if given. */
@Serializable
@SerialName("masterdata/chore")
data class ChoreRoute(val id: Int? = null, val copyOf: Int? = null) : DetailRoute

@Serializable
@SerialName("masterdata/batteries")
data object BatteriesRoute : Route

/** The form of battery [id], of a new one without, filled in from battery [copyOf] if given. */
@Serializable
@SerialName("masterdata/battery")
data class BatteryRoute(val id: Int? = null, val copyOf: Int? = null) : DetailRoute

@Serializable
@SerialName("masterdata/taskcategories")
data object TaskCategoriesRoute : Route

@Serializable
@SerialName("masterdata/taskcategory")
data class TaskCategoryRoute(val id: Int? = null) : DetailRoute

/** The userfields, only those of [entity] (e.g. "products") if given, like Grocy's filter. */
@Serializable
@SerialName("masterdata/userfields")
data class UserfieldsRoute(val entity: String? = null) : Route

/** Edits a userfield, or creates one for [entity] without [id]. */
@Serializable
@SerialName("masterdata/userfield")
data class UserfieldRoute(val id: Int? = null, val entity: String? = null) : DetailRoute

@Serializable
@SerialName("masterdata/userentities")
data object UserentitiesRoute : Route

/** Grocy's page of the userentity [entity] (its name), opened from its sidebar entry. */
@Serializable
@SerialName("userobjects")
data class UserobjectsRoute(val entity: String) : Route

/** An object of the userentity [entity], a new one without [id]. */
@Serializable
@SerialName("userobject")
data class UserobjectRoute(val entity: String, val id: Int? = null) : DetailRoute

@Serializable
@SerialName("masterdata/userentity")
data class UserentityRoute(val id: Int? = null) : DetailRoute

/** Grocy's users page, opened from the settings. */
@Serializable
@SerialName("users")
data object UsersRoute : Route

/**
 * Edits user [id], or creates one without; [changePassword] turns on its "Change password"
 * like Grocy's `changepw` of the user menu.
 */
@Serializable
@SerialName("user")
data class UserRoute(val id: Int? = null, val changePassword: Boolean = false) : DetailRoute

/** Grocy's permissions page of user [id]. */
@Serializable
@SerialName("user/permissions")
data class UserPermissionsRoute(val id: Int) : DetailRoute

val masterDataRouteSerializers = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(MasterDataRoute::class, MasterDataRoute.serializer())
        subclass(ProductsRoute::class, ProductsRoute.serializer())
        subclass(ProductRoute::class, ProductRoute.serializer())
        subclass(LocationsRoute::class, LocationsRoute.serializer())
        subclass(LocationRoute::class, LocationRoute.serializer())
        subclass(StoresRoute::class, StoresRoute.serializer())
        subclass(StoreRoute::class, StoreRoute.serializer())
        subclass(QuantityUnitsRoute::class, QuantityUnitsRoute.serializer())
        subclass(QuantityUnitRoute::class, QuantityUnitRoute.serializer())
        subclass(ProductGroupsRoute::class, ProductGroupsRoute.serializer())
        subclass(ProductGroupRoute::class, ProductGroupRoute.serializer())
        subclass(ChoresRoute::class, ChoresRoute.serializer())
        subclass(ChoreRoute::class, ChoreRoute.serializer())
        subclass(BatteriesRoute::class, BatteriesRoute.serializer())
        subclass(BatteryRoute::class, BatteryRoute.serializer())
        subclass(TaskCategoriesRoute::class, TaskCategoriesRoute.serializer())
        subclass(TaskCategoryRoute::class, TaskCategoryRoute.serializer())
        subclass(UserfieldsRoute::class, UserfieldsRoute.serializer())
        subclass(UserfieldRoute::class, UserfieldRoute.serializer())
        subclass(UserentitiesRoute::class, UserentitiesRoute.serializer())
        subclass(UserentityRoute::class, UserentityRoute.serializer())
        subclass(UserobjectsRoute::class, UserobjectsRoute.serializer())
        subclass(UserobjectRoute::class, UserobjectRoute.serializer())
        subclass(UsersRoute::class, UsersRoute.serializer())
        subclass(UserRoute::class, UserRoute.serializer())
        subclass(UserPermissionsRoute::class, UserPermissionsRoute.serializer())
    }
}

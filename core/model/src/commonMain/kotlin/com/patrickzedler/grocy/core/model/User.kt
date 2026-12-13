package com.patrickzedler.grocy.core.model

/** A user of the server as Grocy's users page shows it; [displayName] is Grocy's. */
data class User(
    val id: Int,
    val username: String,
    val displayName: String,
    val firstName: String? = null,
    val lastName: String? = null,
    /** The user's picture in Grocy's `userpictures` files, null without one. */
    val pictureFileName: String? = null,
    /** Userfield values by field name. */
    val userfields: Map<String, String?> = emptyMap(),
)

/**
 * A permission of Grocy's tree (`permission_hierarchy`): [name] is Grocy's key, e.g. "ADMIN" or
 * "STOCK_PURCHASE", whose children a granted parent includes.
 */
data class GrocyPermission(val id: Int, val name: String, val parentId: Int?)

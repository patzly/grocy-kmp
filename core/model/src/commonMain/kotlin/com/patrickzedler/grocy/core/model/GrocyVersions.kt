package com.patrickzedler.grocy.core.model

/** How a server's Grocy version fits the versions the app was built for. */
enum class GrocyCompatibility {
    SUPPORTED,

    /** Older than [GrocyVersions.MINIMUM], the API lacks what the app reads. */
    TOO_OLD,

    /** A major version after [GrocyVersions.NEWEST_KNOWN_MAJOR], which may change the API. */
    NEWER,
}

/**
 * The Grocy versions the app knows. [MINIMUM] is the oldest one everything here works with, which
 * `GrocyServerTest` checks on a real server: before 4.4 products lack `default_purchase_price_type`
 * and cannot be saved, before 4.4.2 the API does not name the permissions of users. Later features
 * are offered from the version that added them.
 */
object GrocyVersions {
    const val MINIMUM = "4.4.2"

    /** `POST /stock/products/{productId}/copy`. */
    const val PRODUCT_COPY = "4.7.1"

    /** `POST /stock/shoppinglist/copy`. */
    const val SHOPPING_LIST_COPY = "4.8.0"

    /** The user setting `product_presets_default_due_type`. */
    const val DUE_TYPE_PRESET = "4.8.0"

    const val NEWEST_KNOWN_MAJOR = 4

    /** Where [version] stands; an unreadable one is taken as supported, the API decides then. */
    fun compatibility(version: String): GrocyCompatibility {
        val parts = partsOf(version) ?: return GrocyCompatibility.SUPPORTED
        return when {
            compare(parts, partsOf(MINIMUM)!!) < 0 -> GrocyCompatibility.TOO_OLD
            parts.first() > NEWEST_KNOWN_MAJOR -> GrocyCompatibility.NEWER
            else -> GrocyCompatibility.SUPPORTED
        }
    }

    /** Whether [version] is [minimum] or later; an unknown or unreadable one counts as later. */
    fun isAtLeast(version: String?, minimum: String): Boolean {
        val parts = version?.let(::partsOf) ?: return true
        return compare(parts, partsOf(minimum)!!) >= 0
    }

    // "4.7.1", also with a suffix like "4.7.1-dev" or a "v" in front
    private fun partsOf(version: String): List<Int>? {
        val numbers = Regex("""\d+(\.\d+)*""").find(version)?.value ?: return null
        return numbers.split('.').map { it.toIntOrNull() ?: return null }
    }

    private fun compare(a: List<Int>, b: List<Int>): Int {
        for (i in 0 until maxOf(a.size, b.size)) {
            val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (difference != 0) return difference
        }
        return 0
    }
}

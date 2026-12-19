package com.patrickzedler.grocy.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GrocyVersionsTest {

    @Test
    fun theOldestTestedVersionAndLaterOnesAreSupported() {
        assertEquals(GrocyCompatibility.SUPPORTED, GrocyVersions.compatibility("4.4.2"))
        assertEquals(GrocyCompatibility.SUPPORTED, GrocyVersions.compatibility("4.7.1"))
    }

    @Test
    fun versionsTheAppWasNotBuiltForAreTooOld() {
        assertEquals(GrocyCompatibility.TOO_OLD, GrocyVersions.compatibility("3.3.2"))
        assertEquals(GrocyCompatibility.TOO_OLD, GrocyVersions.compatibility("4.4.1"))
    }

    @Test
    fun aLaterMajorVersionIsNewerThanTheAppKnows() {
        assertEquals(GrocyCompatibility.NEWER, GrocyVersions.compatibility("5.0.0"))
    }

    @Test
    fun suffixesAndPrefixesAreIgnoredAndGarbageIsLeftToTheApi() {
        assertEquals(GrocyCompatibility.TOO_OLD, GrocyVersions.compatibility("v3.3.2-dev"))
        assertEquals(GrocyCompatibility.SUPPORTED, GrocyVersions.compatibility("pre-release"))
    }

    @Test
    fun featuresNeedTheVersionThatAddedThem() {
        assertTrue(GrocyVersions.isAtLeast("4.7.1", GrocyVersions.PRODUCT_COPY))
        assertTrue(GrocyVersions.isAtLeast("4.10", GrocyVersions.PRODUCT_COPY))
        assertFalse(GrocyVersions.isAtLeast("4.7.0", GrocyVersions.PRODUCT_COPY))
        // Not downloaded yet: offered, the server answers
        assertTrue(GrocyVersions.isAtLeast(null, GrocyVersions.PRODUCT_COPY))
    }

    @Test
    fun shoppingListsAreCopiedSinceGrocy48() {
        assertFalse(GrocyVersions.isAtLeast("4.7.1", GrocyVersions.SHOPPING_LIST_COPY))
        assertTrue(GrocyVersions.isAtLeast("4.8.0", GrocyVersions.SHOPPING_LIST_COPY))
    }
}

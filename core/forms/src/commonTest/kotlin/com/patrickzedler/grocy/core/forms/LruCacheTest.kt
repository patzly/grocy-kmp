package com.patrickzedler.grocy.core.forms

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LruCacheTest {

    // Each value's size is its length
    private val cache = LruCache<String, String>(maxSize = 10, sizeOf = { it.length.toLong() })

    @Test
    fun keptValuesComeBack() {
        cache.put("a", "1234")

        assertEquals("1234", cache["a"])
    }

    @Test
    fun theLeastRecentlyUsedGoesFirstWhenFull() {
        cache.put("a", "1234")
        cache.put("b", "1234")
        cache["a"]

        cache.put("c", "1234")

        assertEquals("1234", cache["a"])
        assertNull(cache["b"])
        assertEquals("1234", cache["c"])
    }

    @Test
    fun replacingAValueFreesItsSize() {
        cache.put("a", "12345678")
        cache.put("a", "12")

        cache.put("b", "12345678")

        assertEquals("12", cache["a"])
        assertEquals("12345678", cache["b"])
    }

    @Test
    fun aValueLargerThanTheCacheIsNotKept() {
        cache.put("a", "1234")

        cache.put("b", "12345678901")

        assertNull(cache["b"])
        assertEquals("1234", cache["a"])
    }

    @Test
    fun clearingDropsAllValues() {
        cache.put("a", "1234")
        cache.put("b", "1234")

        cache.clear()

        assertNull(cache["a"])
        assertNull(cache["b"])
    }

    @Test
    fun aClearedCacheHasItsFullSizeAgain() {
        cache.put("a", "1234")
        cache.clear()

        cache.put("b", "1234567890")

        assertEquals("1234567890", cache["b"])
    }
}

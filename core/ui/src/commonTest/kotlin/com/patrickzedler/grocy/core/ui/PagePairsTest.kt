package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class PagePairsTest {

    @Test
    fun anEvenCountFillsEveryPairLikeABook() {
        assertEquals(listOf(0 to 1, 2 to 3), pagePairs(4))
    }

    @Test
    fun anOddCountLeavesTheLastPageAlone() {
        assertEquals(listOf(0 to 1, 2 to null), pagePairs(3))
        assertEquals(listOf(0 to null), pagePairs(1))
    }

    @Test
    fun noPagesNoPairs() {
        assertEquals(emptyList(), pagePairs(0))
    }
}

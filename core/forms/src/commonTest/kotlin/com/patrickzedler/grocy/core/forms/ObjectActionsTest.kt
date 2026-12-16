package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObjectActionsTest {

    @Test
    fun productsCanBeCopiedMergedAndDeletedLikeInGrocy() {
        assertEquals(
            listOf(ObjectAction.COPY, ObjectAction.MERGE, ObjectAction.DELETE),
            objectActionsOf(MasterDataRepository.PRODUCTS),
        )
    }

    @Test
    fun productsAreCopiedOnlyByGrocyVersionsWhoseApiCopiesThem() {
        assertEquals(
            listOf(ObjectAction.MERGE, ObjectAction.DELETE),
            objectActionsOf(MasterDataRepository.PRODUCTS, grocyVersion = "4.7.0"),
        )
        assertEquals(
            ObjectAction.COPY,
            objectActionsOf(MasterDataRepository.PRODUCTS, grocyVersion = "4.7.1").first(),
        )
    }

    @Test
    fun choresCanBeCopiedMergedAndDeleted() {
        assertEquals(
            listOf(ObjectAction.COPY, ObjectAction.MERGE, ObjectAction.DELETE),
            objectActionsOf(MasterDataRepository.CHORES),
        )
    }

    @Test
    fun batteriesCanBeCopiedAndDeleted() {
        assertEquals(
            listOf(ObjectAction.COPY, ObjectAction.DELETE),
            objectActionsOf(MasterDataRepository.BATTERIES),
        )
    }

    @Test
    fun mergeNeedsTwoDifferentObjects() {
        assertEquals(MergeError.REQUIRED, mergeErrorOf(keepId = 1, removeId = null))
        assertEquals(MergeError.REQUIRED, mergeErrorOf(keepId = null, removeId = 2))
        assertEquals(MergeError.SAME, mergeErrorOf(keepId = 1, removeId = 1))
        assertNull(mergeErrorOf(keepId = 1, removeId = 2))
    }
}

package com.patrickzedler.grocy.feature.masterdata.impl.users

import com.patrickzedler.grocy.core.model.GrocyPermission
import kotlin.test.Test
import kotlin.test.assertEquals

class PermissionTreeTest {

    private val tree = listOf(
        GrocyPermission(1, "ADMIN", null),
        GrocyPermission(2, "USERS", 1),
        GrocyPermission(3, "USERS_CREATE", 2),
        GrocyPermission(4, "STOCK", 1),
        GrocyPermission(5, "STOCK_PURCHASE", 4),
    )

    @Test
    fun rootComesAloneThenEachBranchAsGroup() {
        val groups = permissionGroups(tree, granted = emptySet())

        assertEquals(
            listOf(listOf(1), listOf(2, 3), listOf(4, 5)),
            groups.map { group -> group.map { it.id } },
        )
    }

    @Test
    fun grantedParentChecksAndDisablesEverythingBelowIt() {
        val groups = permissionGroups(tree, granted = setOf(2))

        val users = groups[1]
        assertEquals(listOf(true, true), users.map { it.checked })
        assertEquals(listOf(true, false), users.map { it.enabled })
        assertEquals(listOf(false, false), groups[2].map { it.checked })
    }

    @Test
    fun grantedRootIncludesEveryPermission() {
        val rows = permissionGroups(tree, granted = setOf(1)).flatten()

        assertEquals(true, rows.all { it.checked })
        assertEquals(listOf(1), rows.filter { it.enabled }.map { it.id })
    }

    @Test
    fun saveSendsOnlyWhatNoGrantedParentIncludes() {
        val ids = permissionsToSave(tree, granted = setOf(2, 3, 5))

        assertEquals(setOf(2, 5), ids)
    }
}

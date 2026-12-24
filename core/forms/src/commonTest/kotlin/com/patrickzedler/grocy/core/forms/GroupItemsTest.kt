package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.design.component.FieldPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class GroupItemsTest {

    // Field counts of the items: 0 is a row
    private val row = 0
    private val field = 1

    @Test
    fun aFieldKeepsItsSupportingLineWhenSomethingFollows() {
        val slots = groupSlots(listOf(field, field))

        assertEquals(listOf(FieldPlacement(0, 1, true)), slots[0].placements)
        assertEquals(listOf(FieldPlacement(0, 1, false)), slots[1].placements)
    }

    @Test
    fun theLastFieldOfAGroupKeepsNothing() {
        val slots = groupSlots(listOf(row, field))

        assertFalse(slots.last().placements.single().reservesSupportingLine)
    }

    @Test
    fun rowsAreSegmentedByTheirRuns() {
        val slots = groupSlots(listOf(row, row, field, row, row, row))

        assertEquals(listOf(0 to 2, 1 to 2), slots.take(2).map { it.rowIndex to it.rowCount })
        assertEquals(
            listOf(0 to 3, 1 to 3, 2 to 3),
            slots.drop(3).map { it.rowIndex to it.rowCount },
        )
    }

    @Test
    fun aFieldAfterRowsGetsTheSpaceBeforeIt() {
        val slots = groupSlots(listOf(row, field, field, row))

        assertEquals(listOf(false, true, false, false), slots.map { it.spaceBefore })
    }

    @Test
    fun connectedFieldsKeepTheLineOnlyBelowTheLast() {
        val slots = groupSlots(listOf(3, row))

        assertEquals(
            listOf(
                FieldPlacement(0, 3, false),
                FieldPlacement(1, 3, false),
                FieldPlacement(2, 3, true),
            ),
            slots[0].placements,
        )
    }

    @Test
    fun hiddenFieldsLeaveNoGapInTheConnection() {
        val connected = connectedFields(null, fieldItem {}, fieldItem {})

        assertEquals(2, (connected as GroupItem.Fields).fields.size)
    }

    @Test
    fun oneFieldLeftIsNoConnectionAndNoneIsNothing() {
        assertEquals(1, (connectedFields(fieldItem {}, null) as GroupItem.Fields).fields.size)
        assertNull(connectedFields(null, null))
    }

    @Test
    fun moreThanThreeFieldsDoNotConnect() {
        assertFailsWith<IllegalArgumentException> {
            connectedFields(fieldItem {}, fieldItem {}, fieldItem {}, fieldItem {})
        }
    }

    @Test
    fun rowsDoNotConnect() {
        assertFailsWith<IllegalArgumentException> {
            connectedFields(fieldItem {}, rowItem { _, _ -> })
        }
    }

    @Test
    fun anErrorReplacesTheHint() {
        assertEquals("Error", supportingTextOf(error = "Error", hint = "Hint"))
        assertEquals("Hint", supportingTextOf(error = null, hint = "Hint"))
        assertNull(supportingTextOf(error = null, hint = null))
    }
}

package com.patrickzedler.grocy.core.forms

import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.FieldPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GroupItemsTest {

    @Test
    fun fieldsOfOneItemAreConnected() {
        assertEquals(
            listOf(FieldPlacement(0, 3), FieldPlacement(1, 3), FieldPlacement(2, 3)),
            connectedPlacements(3),
        )
    }

    @Test
    fun aFieldAloneIsOnItsOwn() {
        assertEquals(listOf(FieldPlacement.Single), connectedPlacements(1))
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
    fun twoShortFieldsStandSideBySideInTheItemOfANarrowPhone() {
        // A 360 dp phone without the screen's margins and the item's padding, 16 dp each
        assertTrue(fitsSideBySide(296.dp, FieldRowDefaults.MinFieldWidth, fontScale = 1f))
    }

    @Test
    fun aLargerFontStacksThemOnAPhone() {
        assertFalse(fitsSideBySide(296.dp, FieldRowDefaults.MinFieldWidth, fontScale = 1.3f))
    }

    @Test
    fun wideFieldsStandSideBySideOnlyInWideWindows() {
        // The items of a large phone, then of a small tablet
        assertFalse(fitsSideBySide(348.dp, FieldRowDefaults.WideMinFieldWidth, fontScale = 1f))
        assertTrue(fitsSideBySide(536.dp, FieldRowDefaults.WideMinFieldWidth, fontScale = 1f))
    }

    @Test
    fun theFieldsOfARowAre16DpApart() {
        assertEquals(16.dp, FieldRowDefaults.Gap)
    }

    @Test
    fun connectedFieldsAre2DpApartLikeSegmentedItems() {
        assertEquals(2.dp, FieldRowDefaults.ConnectedGap)
    }

    @Test
    fun aRowOfOneFieldIsThatFieldAndOfNoneIsNothing() {
        val item = fieldItem {}

        assertEquals(item, fieldRow(null, item))
        assertNull(fieldRow(null, null))
        assertTrue((fieldRow(item, fieldItem {}) as GroupItem.Fields).row != null)
    }

    @Test
    fun onlySingleFieldsStandInARow() {
        assertFailsWith<IllegalArgumentException> {
            fieldRow(connectedFields(fieldItem {}, fieldItem {}), fieldItem {})
        }
        assertFailsWith<IllegalArgumentException> { fieldRow(rowItem { _, _ -> }, fieldItem {}) }
    }

    @Test
    fun anErrorReplacesTheHint() {
        assertEquals("Error", supportingTextOf(error = "Error", hint = "Hint"))
        assertEquals("Hint", supportingTextOf(error = null, hint = "Hint"))
        assertNull(supportingTextOf(error = null, hint = null))
    }
}

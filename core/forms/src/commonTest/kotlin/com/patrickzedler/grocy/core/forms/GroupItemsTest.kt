package com.patrickzedler.grocy.core.forms

import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.OuterCorners
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GroupItemsTest {

    @Test
    fun connectedFieldsRoundTheGroupsOuterCorners() {
        // Two lines, the second of 2 fields side by side
        assertEquals(OuterCorners(true, true, false, false), outerCorners(0, 2, 0, 1))
        assertEquals(OuterCorners(false, false, false, true), outerCorners(1, 2, 0, 2))
        assertEquals(OuterCorners(false, false, true, false), outerCorners(1, 2, 1, 2))
        // A field in the middle of 3 lines has only inner corners
        assertEquals(OuterCorners(false, false, false, false), outerCorners(1, 3, 0, 1))
        assertEquals(OuterCorners(true, true, true, true), outerCorners(0, 1, 0, 1))
    }

    @Test
    fun upTo3FieldsConnect() {
        val field = fieldItem {}
        val other = fieldItem {}

        val connected = connectedFields(field, null, fieldRow(other, fieldItem {}))

        assertTrue(connected is GroupItem.Connected)
        assertEquals(2, connected.parts.size)
        assertFailsWith<IllegalArgumentException> {
            connectedFields(field, other, fieldRow(fieldItem {}, fieldItem {}))
        }
        assertFailsWith<IllegalArgumentException> {
            connectedFields(field, rowItem { _, _ -> })
        }
    }

    @Test
    fun oneFieldLeftStandsAlone() {
        val field = fieldItem {}

        assertSame(field, connectedFields(field, null))
        assertNull(connectedFields(null, null))
        // A row on its own stays a row of fields on their own, 16 dp apart
        val row = fieldRow(field, fieldItem {})
        assertSame(row, connectedFields(row, null))
    }

    @Test
    fun itemsThatFollowEachOtherAreOneSegmentedRun() {
        // Switch, field, two switches, field
        assertEquals(
            listOf(
                SegmentPlace(0, 1),
                null,
                SegmentPlace(0, 2),
                SegmentPlace(1, 2),
                null,
            ),
            segmentPlaces(listOf(true, false, true, true, false)),
        )
    }

    @Test
    fun aGroupOfFieldsHasNoSegments() {
        assertEquals(listOf(null, null), segmentPlaces(listOf(false, false)))
        assertEquals(emptyList(), segmentPlaces(emptyList()))
    }

    @Test
    fun aFieldKeepsMaterialsSpacingWithItsHintLine() {
        // The field's reserved hint line is the space, after it nothing more
        assertEquals(0.dp, gapBefore(previousIsRow = false, isRow = false))
        assertEquals(0.dp, gapBefore(previousIsRow = false, isRow = true))
    }

    @Test
    fun aFieldAfterAnItemKeeps16Dp() {
        // Only below a field Material's 20 dp, for a hint that appears
        assertEquals(16.dp, gapBefore(previousIsRow = true, isRow = false))
    }

    @Test
    fun aGroupEndingInAFieldLeavesItsSpacingToTheHintLine() {
        // 20 dp from the field to the next group, not 20 and the group's 16
        assertEquals(16.dp, endOverlap(lastIsField = true, spacingFollows = true))
        assertEquals(0.dp, endOverlap(lastIsField = false, spacingFollows = true))
        // At a dialog's end the hint line would be cut off
        assertEquals(0.dp, endOverlap(lastIsField = true, spacingFollows = false))
    }

    @Test
    fun itemsKeepTheSegmentedGap() {
        assertEquals(2.dp, gapBefore(previousIsRow = true, isRow = true))
        assertEquals(0.dp, gapBefore(previousIsRow = null, isRow = true))
    }

    @Test
    fun twoShortFieldsStandSideBySideOnANarrowPhone() {
        // A 360 dp phone without the screen's margins, 16 dp each
        assertTrue(fitsSideBySide(328.dp, FieldRowDefaults.MinFieldWidth, fontScale = 1f))
    }

    @Test
    fun aLargerFontStacksThemOnAPhone() {
        assertFalse(fitsSideBySide(328.dp, FieldRowDefaults.MinFieldWidth, fontScale = 1.3f))
    }

    @Test
    fun wideFieldsStandSideBySideOnlyInWideWindows() {
        // A large phone, then a small tablet, without the screen's margins
        assertFalse(fitsSideBySide(380.dp, FieldRowDefaults.WideMinFieldWidth, fontScale = 1f))
        assertTrue(fitsSideBySide(568.dp, FieldRowDefaults.WideMinFieldWidth, fontScale = 1f))
    }

    @Test
    fun theBreakpointsStayWhereTheyWereWithFieldsInItems() {
        // Fields in items had 16 dp less on each side, with 140 and 220 dp as their least width
        val itemPadding = 32.dp
        for (width in listOf(327.dp, 328.dp, 487.dp, 488.dp, 600.dp)) {
            assertEquals(
                fitsSideBySide(width - itemPadding, 140.dp, fontScale = 1f),
                fitsSideBySide(width, FieldRowDefaults.MinFieldWidth, fontScale = 1f),
                "$width",
            )
            assertEquals(
                fitsSideBySide(width - itemPadding, 220.dp, fontScale = 1f),
                fitsSideBySide(width, FieldRowDefaults.WideMinFieldWidth, fontScale = 1f),
                "$width",
            )
        }
    }

    @Test
    fun theFieldsOfARowAre16DpApart() {
        assertEquals(16.dp, FieldRowDefaults.Gap)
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
            fieldRow(stackedFields(fieldItem {}, fieldItem {}), fieldItem {})
        }
        assertFailsWith<IllegalArgumentException> { fieldRow(rowItem { _, _ -> }, fieldItem {}) }
    }

    @Test
    fun onlyFieldsStack() {
        assertEquals(2, (stackedFields(fieldItem {}, fieldItem {}) as GroupItem.Fields).fields.size)
        assertFailsWith<IllegalArgumentException> {
            stackedFields(fieldItem {}, rowItem { _, _ -> })
        }
    }

    @Test
    fun anErrorReplacesTheHint() {
        assertEquals("Error", supportingTextOf(error = "Error", hint = "Hint"))
        assertEquals("Hint", supportingTextOf(error = null, hint = "Hint"))
        assertNull(supportingTextOf(error = null, hint = null))
    }
}

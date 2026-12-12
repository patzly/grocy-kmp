package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SecondColumnTest {

    @Test
    fun aTabletInLandscapeShowsBothColumns() {
        assertTrue(showsSecondColumn(width = 1280.dp))
    }

    @Test
    fun theExpandedWidthClassShowsBothColumnsFromItsFirstDp() {
        assertTrue(showsSecondColumn(width = 840.dp))
    }

    @Test
    fun aPhoneShowsOneList() {
        assertFalse(showsSecondColumn(width = 411.dp))
    }

    @Test
    fun aFoldInBookPostureShowsBothColumnsInAMediumWindow() {
        val fold = WindowFold(verticalHinge = Rect(700f, 0f, 700f, 1800f), horizontalHinge = null)

        assertTrue(showsSecondColumn(width = 673.dp, fold = fold))
    }

    @Test
    fun aFoldInTabletopPostureShowsBothRows() {
        val fold = WindowFold(verticalHinge = null, horizontalHinge = Rect(0f, 900f, 1600f, 900f))

        assertTrue(showsSecondColumn(width = 700.dp, fold = fold))
    }
}

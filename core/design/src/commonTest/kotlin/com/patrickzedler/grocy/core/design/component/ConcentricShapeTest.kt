package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ConcentricShapeTest {

    // Like a segmented first item: large corners on top, small ones below
    private val item = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomEnd = 4.dp,
        bottomStart = 4.dp,
    )

    private fun ConcentricShape.rect(
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ): RoundRect = roundRect(Size(100f, 50f), layoutDirection, Density(1f))

    @Test
    fun eachCornerIsTheItemsRadiusLessThePadding() {
        val shape = ConcentricShape(item, 8.dp, 8.dp, 8.dp, 8.dp)

        val rect = shape.rect()

        assertEquals(CornerRadius(12f), rect.topLeftCornerRadius)
        assertEquals(CornerRadius(12f), rect.topRightCornerRadius)
        assertEquals(CornerRadius.Zero, rect.bottomLeftCornerRadius)
        assertEquals(CornerRadius.Zero, rect.bottomRightCornerRadius)
    }

    @Test
    fun anUnevenPaddingMakesTheCornerElliptical() {
        val shape = ConcentricShape(item, 4.dp, 12.dp, 4.dp, 12.dp)

        assertEquals(CornerRadius(16f, 8f), shape.rect().topLeftCornerRadius)
    }

    @Test
    fun cornersAwayFromTheItemMirrorTheOppositeOnes() {
        val shape = ConcentricShape(item, 8.dp, 8.dp, 8.dp, bottom = null)

        val rect = shape.rect()

        assertEquals(CornerRadius(12f), rect.bottomLeftCornerRadius)
        assertEquals(CornerRadius(12f), rect.bottomRightCornerRadius)
    }

    @Test
    fun rightToLeftTheStartCornersAreOnTheRight() {
        val shape = ConcentricShape(
            RoundedCornerShape(topStart = 20.dp),
            start = 8.dp,
            top = 8.dp,
            end = 8.dp,
            bottom = 8.dp,
        )

        val rect = shape.rect(LayoutDirection.Rtl)

        assertEquals(CornerRadius(12f), rect.topRightCornerRadius)
        assertEquals(CornerRadius.Zero, rect.topLeftCornerRadius)
    }

    @Test
    fun percentCornersAreTakenOfTheItemsSize() {
        // 116 x 66 item, 50% of its smaller side: a 33 radius
        val shape = ConcentricShape(RoundedCornerShape(50), 8.dp, 8.dp, 8.dp, 8.dp)

        assertEquals(CornerRadius(25f), shape.rect().topLeftCornerRadius)
    }
}

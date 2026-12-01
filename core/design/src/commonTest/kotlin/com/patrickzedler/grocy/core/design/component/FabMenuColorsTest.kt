package com.patrickzedler.grocy.core.design.component

import androidx.compose.material3.lightColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals

class FabMenuColorsTest {

    private val scheme = lightColorScheme()

    @Test
    fun closedFabIsTheVibrantToolbarsTertiaryFab() {
        val colors = fabMenuColors(scheme)

        assertEquals(scheme.tertiaryContainer, colors.fabContainer)
        assertEquals(scheme.onTertiaryContainer, colors.fabContent)
    }

    @Test
    fun openFabAndItemsStayInTheTertiarySet() {
        val colors = fabMenuColors(scheme)

        assertEquals(scheme.tertiary, colors.openFabContainer)
        assertEquals(scheme.onTertiary, colors.openFabContent)
        assertEquals(scheme.tertiaryContainer, colors.itemContainer)
        assertEquals(scheme.onTertiaryContainer, colors.itemContent)
    }
}

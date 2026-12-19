package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShownPictureTest {

    private val scope = SaverScope { true }

    private fun restored(shown: ShownPicture): ShownPicture = with(ShownPicture.Saver) {
        restore(scope.save(shown)!!)!!
    }

    @Test
    fun theOpenPictureSurvivesARecreation() {
        val restored = restored(ShownPicture("milk.jpg", "Milk"))

        assertEquals("milk.jpg", restored.fileName)
        assertEquals("Milk", restored.productName)
    }

    @Test
    fun aHiddenPictureStaysHidden() {
        val shown = ShownPicture("milk.jpg", "Milk")

        shown.hide()

        assertNull(restored(shown).fileName)
    }
}

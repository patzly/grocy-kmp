package com.patrickzedler.grocy.core.wear

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WearSplashTest {

    @Test
    fun theSplashStaysUntilTheStoredLoginIsRead() {
        assertTrue(keepsSplash(WearState.Loading))
    }

    @Test
    fun theSplashGoesOnceTheLoginIsKnown() {
        assertFalse(keepsSplash(WearState.LoggedOut))
        assertFalse(keepsSplash(WearState.LoggedIn(WearShoppingState())))
    }
}

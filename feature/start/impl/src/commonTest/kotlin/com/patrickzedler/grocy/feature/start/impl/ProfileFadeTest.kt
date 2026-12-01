package com.patrickzedler.grocy.feature.start.impl

import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileFadeTest {

    @Test
    fun theCircleAppearsAsFastAsTheRipple() {
        assertEquals(15, profileFadeMillis(appearing = true))
    }

    @Test
    fun theCircleLeavesAsSlowlyAsTheRipple() {
        assertEquals(150, profileFadeMillis(appearing = false))
    }
}

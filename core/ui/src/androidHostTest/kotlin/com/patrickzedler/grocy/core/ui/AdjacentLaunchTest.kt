package com.patrickzedler.grocy.core.ui

import android.content.Intent
import kotlin.test.Test
import kotlin.test.assertEquals

class AdjacentLaunchTest {

    private val adjacent = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT

    @Test
    fun opensBesideTheAppInSplitScreen() {
        assertEquals(adjacent, viewIntentFlags(isInMultiWindowMode = true, isPc = false))
    }

    @Test
    fun opensBesideTheAppOnADesktop() {
        assertEquals(adjacent, viewIntentFlags(isInMultiWindowMode = false, isPc = true))
    }

    @Test
    fun opensInFrontOfTheAppInFullScreen() {
        assertEquals(
            Intent.FLAG_ACTIVITY_NEW_TASK,
            viewIntentFlags(isInMultiWindowMode = false, isPc = false),
        )
    }
}

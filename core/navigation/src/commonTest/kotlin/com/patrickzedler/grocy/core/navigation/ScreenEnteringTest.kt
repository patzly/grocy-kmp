package com.patrickzedler.grocy.core.navigation

import androidx.compose.animation.EnterExitState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScreenEnteringTest {
    @Test
    fun screenMovingInIsEntering() {
        assertTrue(isEntering(EnterExitState.PreEnter, EnterExitState.Visible))
    }

    @Test
    fun screenThatArrivedIsNotEntering() {
        assertFalse(isEntering(EnterExitState.Visible, EnterExitState.Visible))
    }

    @Test
    fun screenMovingOutIsNotEntering() {
        assertFalse(isEntering(EnterExitState.Visible, EnterExitState.PostExit))
    }

    @Test
    fun screenTurnedBackWhileLeavingIsEntering() {
        // A predictive back that was cancelled brings the screen back
        assertTrue(isEntering(EnterExitState.PostExit, EnterExitState.Visible))
    }
}

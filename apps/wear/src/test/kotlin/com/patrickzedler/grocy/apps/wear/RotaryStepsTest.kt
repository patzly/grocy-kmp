package com.patrickzedler.grocy.apps.wear

import kotlin.test.Test
import kotlin.test.assertEquals

class RotaryStepsTest {

    @Test
    fun smallTurnsAddUpToAStep() {
        val (none, rest) = rotarySteps(0f, 30f)

        assertEquals(0 to 30f, none to rest)
        assertEquals(1 to 10f, rotarySteps(rest, 40f))
    }

    @Test
    fun aFastTurnMakesSeveralSteps() {
        assertEquals(2 to 10f, rotarySteps(0f, 130f))
        assertEquals(-1 to -10f, rotarySteps(0f, -70f))
    }

    @Test
    fun turningBackStartsOver() {
        assertEquals(0 to 0f, rotarySteps(20f, -10f))
    }
}

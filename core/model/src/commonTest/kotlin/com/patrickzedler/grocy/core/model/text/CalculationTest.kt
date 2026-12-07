package com.patrickzedler.grocy.core.model.text

import kotlin.test.Test
import kotlin.test.assertEquals

class CalculationTest {

    @Test
    fun plusMinusTimesAndDividedAreCalculated() {
        assertEquals(Calculation.Result(5.0), calculate("2+3"))
        assertEquals(Calculation.Result(-1.0), calculate("2-3"))
        assertEquals(Calculation.Result(6.0), calculate("2*3"))
        assertEquals(Calculation.Result(1.5), calculate("3/2"))
    }

    @Test
    fun timesAndDividedComeBeforePlusAndMinus() {
        assertEquals(Calculation.Result(7.0), calculate("1+2*3"))
        assertEquals(Calculation.Result(9.0), calculate("(1+2)*3"))
        assertEquals(Calculation.Result(2.0), calculate("8/2/2"))
        assertEquals(Calculation.Result(1.0), calculate("4-2-1"))
    }

    @Test
    fun spacesAnywhereAreIgnored() {
        assertEquals(Calculation.Result(12.0), calculate(" 2 0 / 2+ 2 "))
        assertEquals(Calculation.Result(1000.5), calculate("1 000 + 0,5"))
    }

    @Test
    fun theRealTimesAndDividedSignsWorkLikeAsteriskAndSlash() {
        assertEquals(Calculation.Result(6.0), calculate("2×3"))
        assertEquals(Calculation.Result(6.0), calculate("2·3"))
        assertEquals(Calculation.Result(2.0), calculate("6÷3"))
        assertEquals(Calculation.Result(2.0), calculate("6:3"))
        assertEquals(Calculation.Result(1.0), calculate("3−2"))
    }

    @Test
    fun bothDecimalSeparatorsWork() {
        assertEquals(Calculation.Result(3.0), calculate("1,5*2"))
        assertEquals(Calculation.Result(3.0), calculate("1.5*2"))
    }

    @Test
    fun aSignBeforeANumberOrBracketIsAllowed() {
        assertEquals(Calculation.Result(-6.0), calculate("2*-3"))
        assertEquals(Calculation.Result(1.0), calculate("-(1-2)"))
        assertEquals(Calculation.Result(5.0), calculate("+2+3"))
    }

    @Test
    fun aPlainNumberIsNoCalculation() {
        assertEquals(Calculation.None, calculate("2,5"))
        assertEquals(Calculation.None, calculate("-3"))
        assertEquals(Calculation.None, calculate(""))
        assertEquals(Calculation.None, calculate("   "))
    }

    @Test
    fun textWithoutOperatorsIsLeftToTheFieldsChecks() {
        assertEquals(Calculation.None, calculate("abc"))
        assertEquals(Calculation.None, calculate("1,5,3"))
    }

    @Test
    fun wrongCalculationsAreInvalid() {
        assertEquals(Calculation.Invalid, calculate("2+"))
        assertEquals(Calculation.Invalid, calculate("*2"))
        assertEquals(Calculation.Invalid, calculate("2**3"))
        assertEquals(Calculation.Invalid, calculate("2*--3"))
        assertEquals(Calculation.Invalid, calculate("(2+3"))
        assertEquals(Calculation.Invalid, calculate("2+3)"))
        assertEquals(Calculation.Invalid, calculate("(2)3"))
        assertEquals(Calculation.Invalid, calculate("2+a"))
        assertEquals(Calculation.Invalid, calculate("1,5,3+1"))
    }

    @Test
    fun dividingByZeroIsInvalid() {
        assertEquals(Calculation.Invalid, calculate("1/0"))
        assertEquals(Calculation.Invalid, calculate("1/(2-2)"))
    }

    @Test
    fun aCalculationIsSavedAsItsResult() {
        assertEquals(1500.0, parseNumberInput("6*250"))
        assertEquals(1.5, parseNumberInput("1,5"))
    }

    @Test
    fun aWrongCalculationIsNoNumberToSave() {
        assertEquals(null, parseNumberInput("2*"))
        assertEquals(null, parseNumberInput("1/0"))
    }

    @Test
    fun theResultKeepsAtMostFourDecimalPlaces() {
        assertEquals("0.3333", calculatedText("1/3"))
        assertEquals("0,3333", calculatedText("1/3", decimalSeparator = ','))
        assertEquals(4, numberInputPlaces("1/3"))
        assertEquals(0, numberInputPlaces("2*3"))
    }

    @Test
    fun textThatIsNoCalculationStaysAsTyped() {
        assertEquals("1,50", calculatedText("1,50"))
        assertEquals("abc", calculatedText("abc"))
        assertEquals(2, numberInputPlaces("1,50"))
    }
}

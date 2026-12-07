package com.patrickzedler.grocy.core.model.text

/** What a number field's text is when the user asks for its result. */
sealed interface Calculation {
    /** A plain number or something else that is no calculation, left to the field's checks. */
    data object None : Calculation

    /** The calculation's [value]. */
    data class Result(val value: Double) : Calculation

    /** A calculation that is written wrong or has no result, e.g. "2*" or "1/0". */
    data object Invalid : Calculation
}

/**
 * Calculates [text] typed into a number field, e.g. "2 × 1,5 + 3": plus, minus, times ("*",
 * "×", "·"), divided by ("/", "÷", ":") and brackets, times and divided before plus and minus.
 * Spaces anywhere are ignored, numbers take "." or "," as decimal separator like
 * [parseDecimal]. A plain number, also with a sign, is no calculation.
 */
fun calculate(text: String): Calculation {
    val expression = text.filterNot { it.isWhitespace() || it in INVISIBLE_SPACES }
        .map { OPERATOR_ALIASES[it] ?: it }
        .joinToString("")
    if (expression.isEmpty() || parseDecimal(expression) != null) return Calculation.None
    if (expression.none { it in OPERATORS }) return Calculation.None
    val value = CalculationParser(expression).parse() ?: return Calculation.Invalid
    return if (value.isFinite()) Calculation.Result(value) else Calculation.Invalid
}

/** Decimal places a calculation's result keeps, e.g. "1/3" becomes "0.3333". */
const val CALCULATION_DECIMALS = 4

/**
 * The [text] of a number field as the number it stands for: a calculation becomes its result
 * with at most [CALCULATION_DECIMALS] places and [decimalSeparator], everything else stays.
 * Fields calculate on Enter and when the focus leaves them; this is the same for saving, so a
 * calculation never counts as an invalid number.
 */
fun calculatedText(text: String, decimalSeparator: Char = '.'): String =
    when (val calculation = calculate(text)) {
        is Calculation.Result ->
            formatDecimal(calculation.value, CALCULATION_DECIMALS, decimalSeparator)

        Calculation.None, Calculation.Invalid -> text
    }

/** A number the user typed, also as a calculation like "6*250"; null if it is none. */
fun parseNumberInput(text: String): Double? = parseDecimal(calculatedText(text))

/** The decimal places of what the user typed, of a calculation's result for one. */
fun numberInputPlaces(text: String): Int = decimalPlaces(calculatedText(text))

/** A recursive descent parser of [expression], whose operators are already "+-* /" only. */
private class CalculationParser(private val expression: String) {
    private var position = 0

    /** The value of the whole expression, null if it is written wrong. */
    fun parse(): Double? {
        val value = sum() ?: return null
        return value.takeIf { position == expression.length }
    }

    private fun sum(): Double? {
        var value = product() ?: return null
        while (true) {
            val operator = peek()?.takeIf { it == '+' || it == '-' } ?: return value
            position++
            val operand = product() ?: return null
            value = if (operator == '+') value + operand else value - operand
        }
    }

    private fun product(): Double? {
        var value = factor() ?: return null
        while (true) {
            val operator = peek()?.takeIf { it == '*' || it == '/' } ?: return value
            position++
            val operand = factor() ?: return null
            if (operator == '/' && operand == 0.0) return null
            value = if (operator == '*') value * operand else value / operand
        }
    }

    // A number or bracket with at most one sign before it, "2*-3" but not "2*--3"
    private fun factor(): Double? {
        val sign = peek()?.takeIf { it == '+' || it == '-' }
        if (sign != null) position++
        val value = bracket() ?: number() ?: return null
        return if (sign == '-') -value else value
    }

    private fun bracket(): Double? {
        if (peek() != '(') return null
        position++
        val value = sum() ?: return null
        if (peek() != ')') return null
        position++
        return value
    }

    private fun number(): Double? {
        val start = position
        while (peek()?.let { it.isDigit() || it == '.' || it == ',' } == true) position++
        return parseDecimal(expression.substring(start, position))
    }

    private fun peek(): Char? = expression.getOrNull(position)
}

private const val OPERATORS = "+-*/()"

// The signs people use for the same operation, as the parser's own
private val OPERATOR_ALIASES = mapOf(
    '×' to '*',
    '·' to '*',
    '⋅' to '*',
    '∗' to '*',
    '÷' to '/',
    ':' to '/',
    '∕' to '/',
    '−' to '-',
    '–' to '-',
)

// Spaces isWhitespace does not count on every platform
private const val INVISIBLE_SPACES = "   ​"

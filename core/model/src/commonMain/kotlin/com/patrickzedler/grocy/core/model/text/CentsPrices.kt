package com.patrickzedler.grocy.core.model.text

/**
 * The [text] of a price field that takes its last [decimals] digits as the decimal places, like a
 * cash register (issue #35): "85" is "0.85", "119" is "1.19". The digits come in from the right
 * and the field always shows the price it saves, with [separator]. A typed separator changes
 * nothing, so the digits around it still count. Text that is no plain number, e.g. a
 * calculation, stays as it is: null. [previous] is the text before the change: emptied of its
 * digits by deleting, the field is empty, a 0 typed into it is 0.00.
 */
fun centsPriceText(text: String, previous: String, decimals: Int, separator: Char): String? {
    if (decimals <= 0 || text.any { !it.isDigit() && it !in SEPARATORS }) return null
    val digits = text.filter { it.isDigit() }
    val significant = digits.trimStart('0')
    if (significant.isEmpty() && (digits.isEmpty() || text.length < previous.length)) return ""
    val padded = significant.padStart(decimals + 1, '0')
    return padded.dropLast(decimals) + separator + padded.takeLast(decimals)
}

/**
 * A price set by the app, e.g. the last one, as [centsPriceText] shows it: "2" is "2.00", so
 * digits typed after it count as cents. Null where nothing changes, also for a price with more
 * places than [decimals], which typing would otherwise round.
 */
fun centsPriceOf(text: String, decimals: Int, separator: Char): String? {
    if (decimals <= 0 || parseDecimal(text) == null || text.trim().startsWith('-')) return null
    val places = decimalPlaces(text)
    if (places > decimals) return null
    val digits = text.trim().filter { it.isDigit() } + "0".repeat(decimals - places)
    return centsPriceText(digits, previous = "", decimals, separator)?.takeIf { it != text }
}

private val SEPARATORS = charArrayOf('.', ',')

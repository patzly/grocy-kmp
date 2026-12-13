package com.patrickzedler.grocy.core.wear

/** A cooking step as the watch shows it with the wrist down: its number of [count] and text. */
data class WearAmbientStep(val number: Int, val count: Int, val text: String)

/** The step on [page] of [steps] for the ambient screen, null when there is none. */
fun cookingAmbientStep(steps: List<String>, page: Int): WearAmbientStep? =
    steps.getOrNull(page)?.let { WearAmbientStep(number = page + 1, count = steps.size, text = it) }

/** What is still to buy, in the list's order: the ambient screen leaves the done items out. */
val WearShoppingState.ambientItems: List<WearShoppingItem>
    get() = groups.flatMap { it.items }.filterNot { it.done }

/**
 * How far the ambient screen moves in dp at [minute], so displays that need burn-in protection
 * never light the same pixels for long: a small square, one corner per minute.
 */
fun burnInOffset(minute: Int): Pair<Int, Int> = BurnInOffsets[minute.mod(BurnInOffsets.size)]

private val BurnInOffsets = listOf(0 to 0, 4 to 0, 4 to 4, 0 to 4)

package com.patrickzedler.grocy.core.assistant

import com.patrickzedler.grocy.core.model.text.FuzzySearch
import com.patrickzedler.grocy.core.model.text.normalizedForSearch

/** What [matchByName] found: the one meant, nothing, or several to choose from. */
internal sealed interface NameMatch<out T> {
    data class Found<T>(val item: T) : NameMatch<T>

    data object None : NameMatch<Nothing>

    data class Several(val names: List<String>) : NameMatch<Nothing>
}

/**
 * The item of [items] that an assistant means with [name]: the one called exactly that (case and
 * accents aside), otherwise the only one the app's search finds for it. Several matches are named
 * for asking back, at most [MAX_CANDIDATES], best first.
 */
internal fun <T> matchByName(items: List<T>, name: String, nameOf: (T) -> String): NameMatch<T> {
    val wanted = name.normalizedForSearch()
    if (wanted.isEmpty()) return NameMatch.None
    val exact = items.filter { nameOf(it).normalizedForSearch() == wanted }
    val found = exact.ifEmpty { FuzzySearch.filter(items, name) { listOf(nameOf(it)) } }
    return when (found.size) {
        0 -> NameMatch.None
        1 -> NameMatch.Found(found.single())
        else -> NameMatch.Several(found.take(MAX_CANDIDATES).map(nameOf))
    }
}

/** [NameMatch.Found]'s item, otherwise the [AssistantException] that says why there is none. */
internal fun <T> NameMatch<T>.require(kind: String, name: String): T = when (this) {
    is NameMatch.Found -> item
    NameMatch.None -> throw AssistantException.NotFound(kind, name)
    is NameMatch.Several -> throw AssistantException.Ambiguous(kind, name, names)
}

private const val MAX_CANDIDATES = 5

package com.patrickzedler.grocy.apps.shared

/** A notification of the app's group as the system shows it. */
internal data class ShownNotification(
    val id: Int,
    val channelId: String,
    val title: String,
    val color: Int,
)

/** The summary of the app's group: its channel and color are the first notification's. */
internal data class GroupSummary(
    val channelId: String,
    val color: Int,
    val titles: List<String>,
)

/**
 * The summary for the notifications [shown], without the one of [goneId] that is going away;
 * null below two, where Android shows a notification on its own.
 */
internal fun groupSummaryOf(shown: List<ShownNotification>, goneId: Int? = null): GroupSummary? {
    val children = shown.filter { it.id != goneId }.sortedBy { it.id }
    if (children.size < 2) return null
    val first = children.first()
    return GroupSummary(first.channelId, first.color, children.map { it.title })
}

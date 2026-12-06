package com.patrickzedler.grocy.core.wear

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** The numbers the app offers watch faces. */
enum class WearComplication {
    /** The items of the shown shopping list not done yet. */
    SHOPPING_LIST,

    /** Chores and tasks overdue or due today together, like the widget. */
    DUE_TODAY,

    /** Expired, overdue and due soon products. */
    DUE_PRODUCTS,
    ;

    /** The areas the number counts, which the server must have. */
    val sections: List<WearSection>
        get() = when (this) {
            SHOPPING_LIST -> listOf(WearSection.SHOPPING_LIST)
            DUE_TODAY -> WearAreaWidget.DUE_TODAY.sections
            DUE_PRODUCTS -> listOf(WearSection.DUE_PRODUCTS)
        }
}

/** What a complication shows. */
sealed interface WearComplicationState {
    /** Nobody is logged in. */
    data object LoggedOut : WearComplicationState

    /** The server switched the complication's areas off. */
    data object Unavailable : WearComplicationState

    /**
     * The number of [status] like the start page counts it, null while nothing was downloaded;
     * a tap opens [section].
     */
    data class Shown(
        val section: WearSection,
        val status: WearSectionStatus,
        val count: Int?,
        val progress: WearComplicationProgress? = null,
    ) : WearComplicationState
}

/** How much of the shopping list is [done] of its [total] items, for a ranged value. */
data class WearComplicationProgress(val done: Int, val total: Int)

/**
 * The complications: from the same flows as the start page and the widgets, downloaded with the
 * widgets' limit of once a minute.
 */
class WearComplications(
    private val home: WearHome,
    private val shoppingList: WearShoppingList,
    private val widgets: WearAreaWidgets,
) {
    /** What [complication] shows while someone is logged in. */
    fun state(complication: WearComplication): Flow<WearComplicationState> =
        combine(home.state, shoppingList.widgetSummary) { home, summary ->
            wearComplicationState(complication, home, summary)
        }.distinctUntilChanged()

    /** Downloads what [complication] counts; offline what is stored stays. */
    suspend fun refresh(complication: WearComplication) {
        when (complication) {
            WearComplication.SHOPPING_LIST -> shoppingList.refreshForWidget()
            WearComplication.DUE_TODAY -> widgets.refresh(WearAreaWidget.DUE_TODAY)
            WearComplication.DUE_PRODUCTS -> widgets.refresh(WearAreaWidget.DUE_PRODUCTS)
        }
    }
}

/** [complication] of the start page [home] and the shown shopping list's [summary]. */
internal fun wearComplicationState(
    complication: WearComplication,
    home: WearHomeState,
    summary: WearWidgetSummary?,
): WearComplicationState {
    val statuses = home.sections.associate { it.section to it.status }
    val section = complication.sections.firstOrNull { it in statuses }
        ?: return WearComplicationState.Unavailable
    val status = when (complication) {
        WearComplication.DUE_TODAY -> dueTodayStatus(statuses)
        WearComplication.SHOPPING_LIST, WearComplication.DUE_PRODUCTS -> statuses.getValue(section)
    }
    val count = when (status) {
        WearSectionStatus.Unknown -> null
        is WearSectionStatus.ToBuy -> status.count
        is WearSectionStatus.Due -> status.overdue + status.dueToday + status.dueSoon
        is WearSectionStatus.DueProducts -> status.expired + status.overdue + status.dueSoon
        is WearSectionStatus.Planned -> status.count - status.done
    }
    val progress = summary
        ?.takeIf { status is WearSectionStatus.ToBuy }
        ?.let { WearComplicationProgress(done = it.total - it.left, total = it.total) }
    return WearComplicationState.Shown(section, status, count, progress)
}

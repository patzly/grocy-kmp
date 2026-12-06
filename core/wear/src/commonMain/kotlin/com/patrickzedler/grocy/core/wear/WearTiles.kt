package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.text.grocyDateTimeOf
import com.patrickzedler.grocy.core.model.text.localNowMillis
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** The tiles of the areas besides the shopping list's. */
enum class WearTile {
    /** Chores and tasks overdue or due today together. */
    DUE_TODAY,
    CHORES,
    TASKS,
    BATTERIES,
    DUE_PRODUCTS,
    MEAL_PLAN,
    ;

    /** The areas the tile shows, which the server must have. */
    val sections: List<WearSection>
        get() = when (this) {
            DUE_TODAY -> listOf(WearSection.CHORES, WearSection.TASKS)
            CHORES -> listOf(WearSection.CHORES)
            TASKS -> listOf(WearSection.TASKS)
            BATTERIES -> listOf(WearSection.BATTERIES)
            DUE_PRODUCTS -> listOf(WearSection.DUE_PRODUCTS)
            MEAL_PLAN -> listOf(WearSection.MEAL_PLAN)
        }
}

/** Where a tap on a tile leads: the page of [section], or its item [id]'s. */
data class WearTileTarget(val section: WearSection, val id: Int? = null)

/** An item of a tile: its name, [alert] when it is overdue or expired. */
data class WearTileLine(val title: String, val target: WearTileTarget, val alert: Boolean)

/** What a tile shows. */
sealed interface WearTileState {
    /** Nobody is logged in. */
    data object LoggedOut : WearTileState

    /** The server switched the tile's areas off. */
    data object Unavailable : WearTileState

    /** The counts like the start page has them, the next items and the area its button opens. */
    data class Shown(
        val status: WearSectionStatus,
        val lines: List<WearTileLine>,
        val section: WearSection,
    ) : WearTileState
}

/** Everything the tiles are built from besides the start page's counts. */
internal data class WearTileData(
    val chores: WearDueData = WearDueData(),
    val batteries: WearDueData = WearDueData(),
    val tasks: List<WearTaskItem> = emptyList(),
    val tasksDueSoonDays: Int = 0,
    val products: List<WearProductSection> = emptyList(),
    val mealPlan: List<WearMealPlanDay> = emptyList(),
)

/**
 * The tiles of the watch: each answers from the database at once, [refresh] then downloads its
 * areas at most once a minute; a changed [state] asks the system to update the tile.
 */
class WearTiles(
    private val home: WearHome,
    private val chores: WearChores,
    private val tasks: WearTasks,
    private val batteries: WearBatteries,
    private val dueProducts: WearDueProducts,
    private val mealPlan: WearMealPlan,
    private val today: () -> Long = ::todayEpochDay,
    private val now: () -> String = { grocyDateTimeOf(localNowMillis()) },
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private val dueData = combine(
        chores.data,
        batteries.data,
        tasks.items,
        tasks.dueSoonDays,
    ) { chores, batteries, tasks, tasksDueSoonDays ->
        WearTileData(
            chores = chores,
            batteries = batteries,
            tasks = tasks,
            tasksDueSoonDays = tasksDueSoonDays,
        )
    }

    private val data: Flow<WearTileData> = combine(
        dueData,
        dueProducts.data,
        mealPlan.data,
    ) { due, products, meals ->
        due.copy(
            products = wearDueProducts(
                products,
                today(),
                dueProducts.language,
                dueProducts.decimalSeparator,
            ),
            mealPlan = wearMealPlanDays(meals, today(), mealPlan.format()),
        )
    }

    /** What [tile] shows while someone is logged in. */
    fun state(tile: WearTile): Flow<WearTileState> =
        combine(home.state, data) { home, data -> wearTileState(tile, home, data, today(), now()) }
            .distinctUntilChanged()

    private val lastDownloads = mutableMapOf<WearTile, TimeMark>()

    /** Downloads what [tile] shows at most once per [minimumAge]; offline what is stored stays. */
    suspend fun refresh(tile: WearTile, minimumAge: Duration = REFRESH_INTERVAL) {
        val last = lastDownloads[tile]
        if (last != null && last.elapsedNow() < minimumAge) return
        lastDownloads[tile] = timeSource.markNow()
        try {
            when (tile) {
                WearTile.DUE_TODAY -> {
                    chores.refresh()
                    tasks.refresh()
                }
                WearTile.CHORES -> chores.refresh()
                WearTile.TASKS -> tasks.refresh()
                WearTile.BATTERIES -> batteries.refresh()
                WearTile.DUE_PRODUCTS -> dueProducts.refresh()
                // Not the recipes: the start page's download, the tile names what is stored
                WearTile.MEAL_PLAN -> mealPlan.refreshPlan()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GrocyApiException) {
            // Offline the tile shows what is stored
        }
    }

    private companion object {
        val REFRESH_INTERVAL = 1.minutes
    }
}

/**
 * [tile] of the start page [home] and the areas' [data] on [today] at [now]: the start page's
 * counts and the next items in the order of the areas' pages.
 */
internal fun wearTileState(
    tile: WearTile,
    home: WearHomeState,
    data: WearTileData,
    today: Long,
    now: String,
): WearTileState {
    val statuses = home.sections.associate { it.section to it.status }
    // The first area the server has, e.g. the tasks of "due today" without chores
    val section = tile.sections.firstOrNull { it in statuses } ?: return WearTileState.Unavailable
    return when (tile) {
        WearTile.DUE_TODAY -> {
            // Stored items of an area switched off since stay out like its count
            val chores = choreLines(data, now, WearSection.CHORES)
                .takeIf { WearSection.CHORES in statuses }.orEmpty()
            val tasks = taskLines(data, today).takeIf { WearSection.TASKS in statuses }.orEmpty()
            val lines = (chores + tasks)
                .filter { it.group != WearDueGroup.DUE_SOON }
                .sortedWith(compareBy({ it.group }, { it.due.orEmpty().take(DATE_LENGTH) }))
                .map { it.line }
            WearTileState.Shown(dueTodayStatus(statuses), lines, section)
        }
        WearTile.CHORES -> WearTileState.Shown(
            status = statuses.getValue(WearSection.CHORES),
            lines = choreLines(data, now, WearSection.CHORES).map { it.line },
            section = section,
        )
        WearTile.BATTERIES -> WearTileState.Shown(
            status = statuses.getValue(WearSection.BATTERIES),
            lines = choreLines(data, now, WearSection.BATTERIES).map { it.line },
            section = section,
        )
        WearTile.TASKS -> WearTileState.Shown(
            status = statuses.getValue(WearSection.TASKS),
            lines = taskLines(data, today).map { it.line },
            section = section,
        )
        WearTile.DUE_PRODUCTS -> WearTileState.Shown(
            status = statuses.getValue(WearSection.DUE_PRODUCTS),
            lines = data.products.flatMap { section ->
                section.items.map { product ->
                    WearTileLine(
                        title = product.name,
                        target = WearTileTarget(WearSection.DUE_PRODUCTS, product.id),
                        alert = section.group != WearProductGroup.DUE_SOON,
                    )
                }
            },
            section = section,
        )
        WearTile.MEAL_PLAN -> WearTileState.Shown(
            status = statuses.getValue(WearSection.MEAL_PLAN),
            lines = data.mealPlan.firstOrNull { it.day == WearMealDay.TODAY }?.sections.orEmpty()
                .flatMap { section -> section.entries }
                .filter { !it.done }
                .map { entry ->
                    val target = WearTileTarget(WearSection.MEAL_PLAN, entry.id)
                    WearTileLine(entry.title, target, alert = false)
                },
            section = section,
        )
    }
}

/**
 * Chores and tasks overdue or due today together, from the start page's [statuses]; unknown
 * while neither was downloaded.
 */
internal fun dueTodayStatus(statuses: Map<WearSection, WearSectionStatus>): WearSectionStatus {
    val chores = statuses[WearSection.CHORES] as? WearSectionStatus.Due
    val tasks = statuses[WearSection.TASKS] as? WearSectionStatus.Due
    if (chores == null && tasks == null) return WearSectionStatus.Unknown
    return WearSectionStatus.Due(
        overdue = (chores?.overdue ?: 0) + (tasks?.overdue ?: 0),
        dueToday = (chores?.dueToday ?: 0) + (tasks?.dueToday ?: 0),
        dueSoon = 0,
    )
}

/** A line with what sorts it among the lines of other areas. */
private class DueLine(val line: WearTileLine, val group: WearDueGroup, val due: String?)

private fun choreLines(data: WearTileData, now: String, section: WearSection): List<DueLine> {
    val due = if (section == WearSection.CHORES) data.chores else data.batteries
    return wearDueList(due, now, showAll = false, onlyMine = false).sections
        .filter { it.group != WearDueGroup.SENDING }
        .flatMap { group ->
            group.items.map { item ->
                DueLine(
                    line = WearTileLine(
                        title = item.name,
                        target = WearTileTarget(section, item.id),
                        alert = group.group == WearDueGroup.OVERDUE,
                    ),
                    group = group.group,
                    due = item.next,
                )
            }
        }
}

private fun taskLines(data: WearTileData, today: Long): List<DueLine> =
    wearTasksState(data.tasks, emptySet(), today, data.tasksDueSoonDays, showAll = false).sections
        .mapNotNull { section ->
            val group = when (section.group) {
                WearTaskGroup.OVERDUE -> WearDueGroup.OVERDUE
                WearTaskGroup.DUE_TODAY -> WearDueGroup.DUE_TODAY
                WearTaskGroup.DUE_SOON -> WearDueGroup.DUE_SOON
                WearTaskGroup.LATER, WearTaskGroup.NO_DATE, WearTaskGroup.DONE -> null
            }
            group?.let { section to it }
        }
        .flatMap { (section, group) ->
            section.items.map { task ->
                DueLine(
                    line = WearTileLine(
                        title = task.name,
                        target = WearTileTarget(WearSection.TASKS, task.id),
                        alert = group == WearDueGroup.OVERDUE,
                    ),
                    group = group,
                    due = task.dueDate,
                )
            }
        }

private const val DATE_LENGTH = 10

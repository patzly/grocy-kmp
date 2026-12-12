package com.patrickzedler.grocy.apps.shared.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.User
import com.patrickzedler.grocy.core.model.calendar.CalendarEvent
import com.patrickzedler.grocy.core.model.calendar.CalendarEventKind
import com.patrickzedler.grocy.core.model.calendar.calendarMonthWeeks
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.TaskCategory
import com.patrickzedler.grocy.core.model.recipes.DAYS_PER_WEEK
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingItemAmounts
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.model.text.addMonths
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.model.text.firstDayOfMonth
import com.patrickzedler.grocy.core.model.text.isoDateOf
import com.patrickzedler.grocy.core.model.text.lastDayOfMonth

/** Everything the widgets show, as stored: [today] is the day they show as today. */
internal data class WidgetData(
    val isLoggedIn: Boolean,
    val config: ServerConfig,
    val settings: UserSettings,
    val tasks: List<Task>,
    val events: List<CalendarEvent>,
    val appearance: AppearanceSettings,
    val today: Long,
    val shopping: WidgetShopping = WidgetShopping(),
    val taskCategories: List<TaskCategory> = emptyList(),
    val users: List<User> = emptyList(),
    val sync: WidgetSync = WidgetSync.OK,
    val isRefreshing: Boolean = false,
)

/** How the widgets' last download from the server went, which they show when it failed. */
internal enum class WidgetSync {
    OK,

    /** The server could not be reached or answered with an error; refreshing may help. */
    FAILED,

    /** The server rejected the login; only the app can fix it. */
    REJECTED,
}

/** What the widgets say of [sync]: nothing while it is fine or a refresh runs. */
internal fun syncHintOf(sync: WidgetSync, isRefreshing: Boolean): WidgetSync? =
    sync.takeIf { it != WidgetSync.OK && !isRefreshing }

/** [summary] with the failure [hint] as its second line, a one row widget has no room else. */
internal fun CompactSummary.withSyncHint(hint: String?): CompactSummary =
    if (hint == null) this else copy(detail = hint, detailIsError = true)

/** The stored [WidgetSync], [WidgetSync.OK] for anything this version does not know. */
internal fun widgetSyncOf(stored: String?): WidgetSync =
    WidgetSync.entries.find { it.name == stored } ?: WidgetSync.OK

/** The shopping lists as stored, with the master data that names their items. */
internal data class WidgetShopping(
    val lists: List<ShoppingList> = emptyList(),
    val items: List<ShoppingListItem> = emptyList(),
    val products: List<Product> = emptyList(),
    val quantityUnits: List<QuantityUnit> = emptyList(),
    val conversions: List<ResolvedQuantityUnitConversion> = emptyList(),
)

/** An item still to buy; [details] its amount and note, null if there is nothing to add. */
internal data class WidgetShoppingItem(
    val id: Int,
    val name: String,
    val details: String?,
)

/**
 * What is left to buy on list [listId] by name; an item whose product is not known yet waits for
 * the next download.
 */
internal fun widgetShoppingItemsOf(
    shopping: WidgetShopping,
    listId: Int,
    settings: UserSettings,
    language: String,
    decimalSeparator: Char,
    limit: Int = MAX_ROWS,
): List<WidgetShoppingItem> {
    val products = shopping.products.associateBy { it.id }
    val amounts = ShoppingItemAmounts(
        products = shopping.products,
        quantityUnits = shopping.quantityUnits,
        conversions = shopping.conversions,
        settings = settings,
        language = language,
        decimalSeparator = decimalSeparator,
    )
    return shopping.items
        .filter { it.listId == listId && !it.done }
        .mapNotNull { item ->
            val product = item.productId?.let(products::get)
            val note = item.note?.trim()?.ifEmpty { null }
            val name = product?.name ?: note?.takeIf { item.productId == null }
            name?.let {
                WidgetShoppingItem(
                    id = item.id,
                    name = it,
                    details = listOfNotNull(amounts.of(item), note.takeIf { product != null })
                        .joinToString(" · ")
                        .ifEmpty { null },
                )
            }
        }
        .sortedBy { it.name.lowercase() }
        .take(limit)
}

/** A task still to do, [dueDay] its due date, [category] and [assignee] by name. */
internal data class WidgetTask(
    val id: Int,
    val name: String,
    val dueDay: Long?,
    val isOverdue: Boolean,
    val category: String? = null,
    val assignee: String? = null,
)

/**
 * The tasks to do like Grocy's tasks page sorts them by default, by due date, those without one
 * after them; at most [limit], a widget is no place for hundreds. Categories and users name
 * what Grocy's page shows in its columns.
 */
internal fun widgetTasksOf(
    tasks: List<Task>,
    today: Long,
    categories: List<TaskCategory> = emptyList(),
    users: List<User> = emptyList(),
    limit: Int = MAX_ROWS,
): List<WidgetTask> {
    val categoryNames = categories.associate { it.id to it.name }
    val userNames = users.associate { it.id to it.displayName }
    return tasks
        .filter { !it.done }
        .map { task ->
            val day = task.dueDate?.let(::epochDayOf)
            WidgetTask(
                id = task.id,
                name = task.name,
                dueDay = day,
                isOverdue = day != null && day < today,
                category = task.categoryId?.let(categoryNames::get),
                assignee = task.assignedToUserId?.let(userNames::get),
            )
        }
        .sortedWith(
            compareBy<WidgetTask> { it.dueDay == null }
                .thenBy { it.dueDay }
                .thenBy { it.name.lowercase() },
        )
        .take(limit)
}

/** What a wide task list adds below a task's date: its category and who it is assigned to. */
internal fun taskDetailsOf(task: WidgetTask, isWide: Boolean): String? =
    if (isWide) {
        listOfNotNull(task.category, task.assignee).joinToString(" · ").ifEmpty { null }
    } else {
        null
    }

/** A row of the schedule widget. */
internal sealed interface ScheduleRow {
    /** The heading of a day; today's is the widget's title. */
    data class Day(val epochDay: Long, val isToday: Boolean) : ScheduleRow

    data class Event(val event: CalendarEvent) : ScheduleRow

    /** Today has nothing. */
    data object NothingToday : ScheduleRow
}

/**
 * Today and the days after it that have events, each with its events, like Google's schedule
 * widget; today always, also without events. At most [limit] events, the rest is in the app.
 */
internal fun scheduleRowsOf(
    events: List<CalendarEvent>,
    today: Long,
    limit: Int = MAX_ROWS,
): List<ScheduleRow> {
    val byDay = events.filter { it.epochDay >= today }.take(limit).groupBy { it.epochDay }
    return buildList {
        add(ScheduleRow.Day(today, isToday = true))
        val todays = byDay[today].orEmpty()
        if (todays.isEmpty()) add(ScheduleRow.NothingToday)
        todays.forEach { add(ScheduleRow.Event(it)) }
        byDay.keys.filter { it > today }.sorted().forEach { day ->
            add(ScheduleRow.Day(day, isToday = false))
            byDay.getValue(day).forEach { add(ScheduleRow.Event(it)) }
        }
    }
}

/** Whether the schedule has nothing at all from today on, so its message fills the widget. */
internal fun scheduleIsEmpty(rows: List<ScheduleRow>): Boolean =
    rows.none { it is ScheduleRow.Event }

/** A day of the month widget; [isOutside] of the month it shows. */
internal data class MonthCell(
    val epochDay: Long,
    val isToday: Boolean,
    val isOutside: Boolean,
    val events: List<CalendarEvent>,
)

/** The weeks of the month of [anchor] with the days of other months that fill them. */
internal fun monthCellsOf(
    anchor: Long,
    today: Long,
    firstDayOfWeek: Int,
    events: List<CalendarEvent>,
): List<List<MonthCell>> {
    val first = firstDayOfMonth(anchor)
    val last = lastDayOfMonth(anchor)
    val byDay = events.groupBy { it.epochDay }
    return calendarMonthWeeks(anchor, firstDayOfWeek).map { start ->
        (0 until DAYS_PER_WEEK).map { offset ->
            val day = start + offset
            MonthCell(
                epochDay = day,
                isToday = day == today,
                isOutside = day < first || day > last,
                events = byDay[day].orEmpty(),
            )
        }
    }
}

/**
 * The month the month widget shows: [offset] months from today's, as the user stepped on
 * [steppedOn]. On a later day it shows today's month again, like Google's widget.
 */
internal fun shownMonthOf(offset: Int, steppedOn: Long?, today: Long): Long =
    addMonths(firstDayOfMonth(today), shownMonthOffset(offset, steppedOn, today))

/** The steps away from today's month that still count on [today]. */
internal fun shownMonthOffset(offset: Int, steppedOn: Long?, today: Long): Int =
    if (steppedOn == today) offset else 0

/** How many events fit below a day's number in a cell [cellHeight] dp high, at most four. */
internal fun monthChipPlaces(cellHeight: Float): Int =
    ((cellHeight - MONTH_DAY_HEIGHT) / (MONTH_CHIP_HEIGHT + MONTH_CHIP_GAP)).toInt()
        .coerceIn(0, MAX_MONTH_CHIPS)

/** Whether the days of a month [cellWidth] by [cellHeight] dp each are big enough to tap. */
internal fun monthDayTargets(cellWidth: Float, cellHeight: Float): Boolean =
    cellWidth >= TouchTarget.value && cellHeight >= TouchTarget.value

/** How many of [count] events a cell with [places] shows as chips, keeping one place for dots. */
internal fun shownMonthChips(count: Int, places: Int): Int =
    if (count <= places) count else (places - 1).coerceAtLeast(0)

/**
 * [name] with spaces that never break, so a chip too narrow cuts the line like Google's widgets
 * instead of breaking it after the first word.
 */
internal fun unbroken(name: String): String = name.replace(' ', ' ')

// The month widget's cell: day number, then chips with a gap above each
internal const val MONTH_DAY_HEIGHT = 22f
internal const val MONTH_CHIP_HEIGHT = 16f
internal const val MONTH_CHIP_GAP = 2f
private const val MAX_MONTH_CHIPS = 4
private const val MAX_ROWS = 100

/** How a widget's "+" is drawn in its title row. */
internal enum class HeaderAdd { Wide, Round, None }

/** What a title row [headerLayoutOf] has room for. */
internal data class HeaderLayout(
    val showsTitle: Boolean,
    val add: HeaderAdd,
    val showsRefresh: Boolean = false,
)

/**
 * What fits in a title row [width] wide beside its icon and [actions] icon buttons: the title
 * needs at least [MinTitleWidth]. Narrow the "+" turns round, then the title goes (its icon still
 * names the widget), or with [keepsTitle] the "+" goes first, which the app still offers.
 */
internal fun headerLayoutOf(
    width: Dp,
    actions: Int,
    hasAdd: Boolean,
    keepsTitle: Boolean = false,
    hasRefresh: Boolean = false,
): HeaderLayout {
    val free = width - ChipMargin - HeaderIconSize - HeaderIconGap - HeaderEnd -
        TouchTarget * actions
    val layout = if (!hasAdd) {
        HeaderLayout(free >= MinTitleWidth, HeaderAdd.None)
    } else {
        when {
            free - WideAddWidth >= MinTitleWidth -> HeaderLayout(true, HeaderAdd.Wide)
            free - TouchTarget >= MinTitleWidth -> HeaderLayout(true, HeaderAdd.Round)
            keepsTitle -> HeaderLayout(free >= MinTitleWidth, HeaderAdd.None)
            else -> HeaderLayout(false, HeaderAdd.Round)
        }
    }
    // Refreshing is extra, only where the rest keeps its room; a failed one offers it below
    val add = when (layout.add) {
        HeaderAdd.Wide -> WideAddWidth
        HeaderAdd.Round -> TouchTarget
        HeaderAdd.None -> 0.dp
    }
    val showsRefresh = hasRefresh && layout.showsTitle &&
        free - add - TouchTarget >= MinTitleWidth
    return layout.copy(showsRefresh = showsRefresh)
}

// The parts of a title row: icon, the gap to the title, the end, buttons and the wide "+"
internal val HeaderIconSize = 24.dp
internal val HeaderIconGap = 8.dp
internal val HeaderEnd = 4.dp
internal val TouchTarget = 48.dp
internal val WideAddWidth = 64.dp
internal val MinTitleWidth = 72.dp

/**
 * A widget two cells wide and one high, a single row: [text] and below it [detail] where there is
 * room, [badge] at its end, e.g. how many more there are.
 */
internal data class CompactSummary(
    val text: String,
    val detail: String? = null,
    val badge: String? = null,
    val detailIsError: Boolean = false,
)

/** Whether a widget [height] high shows its one row summary instead of its list or month. */
internal fun isCompact(height: Dp): Boolean = height < CompactHeight

/** Whether the month widget is too small for its grid and shows today instead. */
internal fun isCompactMonth(width: Dp, height: Dp): Boolean =
    isCompact(height) || width < MonthGridMinWidth

/** The next task, overdue ones first like the list, with how many more there are. */
internal fun compactTaskSummaryOf(
    tasks: List<WidgetTask>,
    noTasks: String,
    dateOf: (Long) -> String,
): CompactSummary {
    val next = tasks.firstOrNull() ?: return CompactSummary(noTasks)
    return CompactSummary(
        text = next.name,
        detail = next.dueDay?.let(dateOf),
        badge = moreBadge(tasks.size - 1),
        detailIsError = next.isOverdue,
    )
}

/** Today's next event with its time and section, with how many more today has. */
internal fun compactScheduleSummaryOf(
    events: List<CalendarEvent>,
    today: Long,
    nothingToday: String,
    titleOf: (CalendarEvent) -> String,
): CompactSummary {
    val todays = events.filter { it.epochDay == today }
    val next = todays.firstOrNull() ?: return CompactSummary(nothingToday)
    return CompactSummary(
        text = titleOf(next),
        detail = listOfNotNull(next.time, next.section).joinToString(" · ").ifEmpty { null },
        badge = moreBadge(todays.size - 1),
    )
}

/** The list's name and what is left on it, by name. */
internal fun compactShoppingSummaryOf(
    listName: String,
    items: List<WidgetShoppingItem>,
    empty: String,
): CompactSummary = CompactSummary(
    text = listName,
    detail = items.joinToString(", ") { it.name }.ifEmpty { empty },
    badge = items.size.takeIf { it > 0 }?.toString(),
)

/** Today's date with the names of today's events and how many there are. */
internal fun compactMonthSummaryOf(
    events: List<CalendarEvent>,
    today: Long,
    todayText: String,
): CompactSummary {
    val todays = events.filter { it.epochDay == today }
    return CompactSummary(
        text = todayText,
        detail = todays.joinToString(", ") { it.name }.ifEmpty { null },
        badge = todays.size.takeIf { it > 0 }?.toString(),
    )
}

private fun moreBadge(more: Int): String? = if (more > 0) "+$more" else null

// Below two cells high a widget is one row; the month's grid needs three cells across
internal val CompactHeight = 110.dp
internal val MonthGridMinWidth = 180.dp

/** From four cells across lists show more of each row, like Grocy's columns. */
internal val WideWidth = 250.dp

// The sizes of the widgets in the picker, in the proportions of their target cells
internal val TasksPreviewSize = DpSize(260.dp, 260.dp)
internal val MonthPreviewSize = DpSize(330.dp, 330.dp)
internal val SchedulePreviewSize = DpSize(200.dp, 280.dp)
internal val ShoppingPreviewSize = DpSize(260.dp, 260.dp)

/** The names of what the widgets show in the picker, in the app's language. */
internal class SampleNames(
    val mowLawn: String,
    val buySeeds: String,
    val waterPlants: String,
    val descale: String,
    val milk: String,
    val vacuum: String,
    val spaghetti: String,
    val lunch: String,
    val smokeDetector: String,
    val groceries: String,
    val bread: String,
    val eggs: String,
    val apples: String,
)

/**
 * What the widgets show in the picker around [today]: a few tasks, one of them overdue, and
 * events of every kind with Grocy's colors, so it looks like a household's calendar.
 */
internal fun sampleWidgetData(
    today: Long,
    names: SampleNames,
    appearance: AppearanceSettings,
): WidgetData {
    fun task(id: Int, name: String, day: Long?) =
        Task(id, name, dueDate = day?.let(::isoDateOf))
    val tasks = listOf(
        task(1, names.mowLawn, today + 1),
        task(2, names.buySeeds, today + 6),
        task(3, names.waterPlants, today - 2),
        task(4, names.descale, null),
    )
    val events = listOf(
        CalendarEvent(CalendarEventKind.CHORE, names.vacuum, today, time = "10:00"),
        CalendarEvent(
            CalendarEventKind.MEAL_PLAN_RECIPE,
            names.spaghetti,
            today,
            time = "12:00",
            section = names.lunch,
        ),
        CalendarEvent(CalendarEventKind.TASK, names.mowLawn, today + 1),
        CalendarEvent(CalendarEventKind.PRODUCT, names.milk, today + 2),
        CalendarEvent(CalendarEventKind.BATTERY, names.smokeDetector, today + 4, time = "09:00"),
        CalendarEvent(CalendarEventKind.TASK, names.buySeeds, today + 6),
        CalendarEvent(CalendarEventKind.CHORE, names.vacuum, today + 7, time = "10:00"),
        CalendarEvent(CalendarEventKind.PRODUCT, names.milk, today + 10),
        CalendarEvent(CalendarEventKind.TASK, names.waterPlants, today - 2),
    ).sortedWith(compareBy<CalendarEvent> { it.epochDay }.thenBy { it.time })
    val shoppingItems = listOf(names.milk, names.bread, names.eggs, names.apples)
        .mapIndexed { index, name ->
            ShoppingListItem(
                id = index + 1,
                listId = SAMPLE_SHOPPING_LIST_ID,
                productId = null,
                note = name,
                amount = 1.0,
                quId = null,
                done = false,
            )
        }
    return WidgetData(
        isLoggedIn = true,
        config = ServerConfig(),
        settings = UserSettings(),
        tasks = tasks,
        events = events,
        appearance = appearance,
        today = today,
        shopping = WidgetShopping(
            lists = listOf(ShoppingList(SAMPLE_SHOPPING_LIST_ID, names.groceries)),
            items = shoppingItems,
        ),
    )
}

/** The list the sample data of the picker has. */
internal const val SAMPLE_SHOPPING_LIST_ID = 1

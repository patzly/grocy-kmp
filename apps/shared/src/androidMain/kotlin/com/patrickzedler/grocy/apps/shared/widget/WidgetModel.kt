package com.patrickzedler.grocy.apps.shared.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.calendar.CalendarEvent
import com.patrickzedler.grocy.core.model.calendar.CalendarEventKind
import com.patrickzedler.grocy.core.model.calendar.calendarMonthWeeks
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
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
)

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

/** A task still to do, [dueDay] its due date. */
internal data class WidgetTask(
    val id: Int,
    val name: String,
    val dueDay: Long?,
    val isOverdue: Boolean,
)

/**
 * The tasks to do like Grocy's tasks page sorts them by default, by due date, those without one
 * after them; at most [limit], a widget is no place for hundreds.
 */
internal fun widgetTasksOf(
    tasks: List<Task>,
    today: Long,
    limit: Int = MAX_ROWS,
): List<WidgetTask> = tasks
    .filter { !it.done }
    .map { task ->
        val day = task.dueDate?.let(::epochDayOf)
        WidgetTask(
            id = task.id,
            name = task.name,
            dueDay = day,
            isOverdue = day != null && day < today,
        )
    }
    .sortedWith(
        compareBy<WidgetTask> { it.dueDay == null }
            .thenBy { it.dueDay }
            .thenBy { it.name.lowercase() },
    )
    .take(limit)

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
internal data class HeaderLayout(val showsTitle: Boolean, val add: HeaderAdd)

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
): HeaderLayout {
    val free = width - ChipMargin - HeaderIconSize - HeaderIconGap - HeaderEnd -
        TouchTarget * actions
    if (!hasAdd) return HeaderLayout(free >= MinTitleWidth, HeaderAdd.None)
    return when {
        free - WideAddWidth >= MinTitleWidth -> HeaderLayout(true, HeaderAdd.Wide)
        free - TouchTarget >= MinTitleWidth -> HeaderLayout(true, HeaderAdd.Round)
        keepsTitle -> HeaderLayout(free >= MinTitleWidth, HeaderAdd.None)
        else -> HeaderLayout(false, HeaderAdd.Round)
    }
}

// The parts of a title row: icon, the gap to the title, the end, buttons and the wide "+"
internal val HeaderIconSize = 24.dp
internal val HeaderIconGap = 8.dp
internal val HeaderEnd = 4.dp
internal val TouchTarget = 48.dp
internal val WideAddWidth = 64.dp
internal val MinTitleWidth = 72.dp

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

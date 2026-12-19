package com.patrickzedler.grocy.apps.shared.widget

import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.model.AppearanceSettings
import com.patrickzedler.grocy.core.model.User
import com.patrickzedler.grocy.core.model.calendar.CalendarEvent
import com.patrickzedler.grocy.core.model.calendar.CalendarEventKind
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.TaskCategory
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.network.GrocyApiException
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WidgetModelTest {

    private val today = epochDayOf("2026-11-05")!!

    private fun event(day: String, name: String = "Event") =
        CalendarEvent(CalendarEventKind.TASK, name, epochDayOf(day)!!)

    @Test
    fun theTaskListShowsTasksToDoByDueDateWithTheUndatedLast() {
        val tasks = listOf(
            Task(1, "Someday"),
            Task(2, "Next week", dueDate = "2026-11-12"),
            Task(3, "Done", dueDate = "2026-11-01", done = true),
            Task(4, "Overdue", dueDate = "2026-11-01"),
        )

        val shown = widgetTasksOf(tasks, today)

        assertEquals(listOf("Overdue", "Next week", "Someday"), shown.map { it.name })
        assertTrue(shown[0].isOverdue)
        assertFalse(shown[1].isOverdue)
    }

    @Test
    fun theTaskListShowsAtMostItsLimit() {
        val tasks = (1..5).map { Task(it, "Task $it") }

        assertEquals(3, widgetTasksOf(tasks, today, limit = 3).size)
    }

    @Test
    fun theScheduleStartsTodayAlsoWithoutEvents() {
        val rows = scheduleRowsOf(listOf(event("2026-11-04"), event("2026-11-07")), today)

        assertEquals(
            listOf(
                ScheduleRow.Day(today, isToday = true),
                ScheduleRow.NothingToday,
                ScheduleRow.Day(epochDayOf("2026-11-07")!!, isToday = false),
                ScheduleRow.Event(event("2026-11-07")),
            ),
            rows,
        )
    }

    @Test
    fun theScheduleShowsTodaysEventsBelowTheTitleAndStopsAtItsLimit() {
        val events = listOf(
            event("2026-11-05", "A"),
            event("2026-11-05", "B"),
            event("2026-11-06", "C"),
        )

        val rows = scheduleRowsOf(events, today, limit = 2)

        assertEquals(
            listOf(
                ScheduleRow.Day(today, isToday = true),
                ScheduleRow.Event(events[0]),
                ScheduleRow.Event(events[1]),
            ),
            rows,
        )
    }

    @Test
    fun theMonthFillsItsWeeksWithTheDaysAround() {
        // November 2026 from Monday on: Oct 26 to Dec 6
        val events = listOf(event("2026-11-07"))

        val weeks = monthCellsOf(today, today, firstDayOfWeek = 1, events = events)


        assertEquals(6, weeks.size)
        assertEquals(epochDayOf("2026-10-26"), weeks.first().first().epochDay)
        assertEquals(epochDayOf("2026-12-06"), weeks.last().last().epochDay)
        assertTrue(weeks.first().first().isOutside)
        val days = weeks.flatten()
        assertEquals(listOf(today), days.filter { it.isToday }.map { it.epochDay })
        assertEquals(1, days.single { it.epochDay == epochDayOf("2026-11-07") }.events.size)
    }

    @Test
    fun aSteppedMonthHoldsForTheDayAndReturnsToTodaysAfterwards() {
        assertEquals(epochDayOf("2027-01-01"), shownMonthOf(offset = 2, steppedOn = today, today))
        val tomorrow = today + 1
        assertEquals(
            epochDayOf("2026-11-01"),
            shownMonthOf(offset = 2, steppedOn = today, tomorrow),
        )
        assertEquals(epochDayOf("2026-11-01"), shownMonthOf(offset = 0, steppedOn = null, today))
    }

    @Test
    fun aDayHasAsManyPlacesAsFitUpToFour() {
        assertEquals(0, monthChipPlaces(cellHeight = 30f))
        assertEquals(2, monthChipPlaces(cellHeight = 60f))
        assertEquals(4, monthChipPlaces(cellHeight = 400f))
    }

    @Test
    fun aFullDayKeepsOnePlaceForTheDots() {
        assertEquals(2, shownMonthChips(count = 2, places = 2))
        assertEquals(1, shownMonthChips(count = 3, places = 2))
        assertEquals(0, shownMonthChips(count = 3, places = 0))
    }

    @Test
    fun thePickerShowsTasksAndEventsOfEveryKindAroundToday() {
        val names = SampleNames(
            "Mow", "Seeds", "Water", "Descale", "Milk", "Vacuum", "Pasta", "Lunch", "Smoke",
            "Groceries", "Bread", "Eggs", "Apples",
        )

        val data = sampleWidgetData(today, names, AppearanceSettings())

        assertTrue(data.isLoggedIn)
        assertEquals(4, widgetTasksOf(data.tasks, today).size)
        assertTrue(widgetTasksOf(data.tasks, today).first().isOverdue)
        assertEquals(
            CalendarEventKind.entries.toSet() - setOf(
                CalendarEventKind.MEAL_PLAN_NOTE,
                CalendarEventKind.MEAL_PLAN_PRODUCT,
            ),
            data.events.map { it.kind }.toSet(),
        )
        assertTrue(scheduleRowsOf(data.events, today)[1] is ScheduleRow.Event)
    }

    @Test
    fun thePickerShowsAShoppingListWithItsItems() {
        val names = SampleNames(
            "Mow", "Seeds", "Water", "Descale", "Milk", "Vacuum", "Pasta", "Lunch", "Smoke",
            "Groceries", "Bread", "Eggs", "Apples",
        )

        val data = sampleWidgetData(today, names, AppearanceSettings())

        assertEquals("Groceries", data.shopping.lists.single().name)
        assertEquals(
            listOf("Apples", "Bread", "Eggs", "Milk"),
            widgetShoppingItemsOf(
                data.shopping,
                SAMPLE_SHOPPING_LIST_ID,
                data.settings,
                "en",
                '.',
            ).map { it.name },
        )
    }

    @Test
    fun chipNamesNeverBreakAfterTheirFirstWord() {
        assertEquals("St. Martin's Day", unbroken("St. Martin's Day"))
    }

    @Test
    fun theNextMidnightIsInTheDevicesZone() {
        val berlin = TimeZone.getTimeZone("Europe/Berlin")

        val midnight = ZonedDateTime.of(2026, 11, 6, 0, 0, 0, 0, ZoneId.of("Europe/Berlin"))

        assertEquals(midnight.toInstant().toEpochMilli(), nextMidnightMillis(today, berlin))
    }

    @Test
    fun manifestDeclaresTheWidgetsAndWhatKeepsThemCurrent() {
        val manifest = File("src/androidMain/AndroidManifest.xml").readText()

        listOf(
            "widget.TaskListWidgetReceiver",
            "widget.MonthWidgetReceiver",
            "widget.ScheduleWidgetReceiver",
            "widget.ShoppingListWidgetReceiver",
            "@xml/widget_shopping_info",
            "widget.ShoppingListWidgetConfigureActivity",
            "android.appwidget.action.APPWIDGET_CONFIGURE",
            "widget.WidgetDayReceiver",
            "@xml/widget_tasks_info",
            "@xml/widget_month_info",
            "@xml/widget_schedule_info",
            "android.appwidget.action.APPWIDGET_UPDATE",
            "android.intent.action.LOCALE_CHANGED",
        ).forEach { assertTrue(it in manifest, "$it is missing") }
    }

    @Test
    fun widgetsAreKeptCurrentByTheAppNotByTheSystemsTimer() {
        listOf("tasks", "month", "schedule", "shopping").forEach { name ->
            val info = File("src/androidMain/res/xml/widget_${name}_info.xml").readText()

            assertTrue("""android:updatePeriodMillis="0"""" in info, name)
        }
    }

    private fun shoppingItem(
        id: Int,
        productId: Int? = null,
        note: String? = null,
        amount: Double = 1.0,
        quId: Int? = null,
        listId: Int = 1,
        done: Boolean = false,
    ) = ShoppingListItem(id, listId, productId, note, amount, quId, done)

    private val milk = Product(id = 1, name = "Milk", quIdStock = 1)
    private val shopping = WidgetShopping(
        products = listOf(milk),
        quantityUnits = listOf(
            QuantityUnit(1, "Piece", namePlural = "Pieces"),
            QuantityUnit(2, "Pack", namePlural = "Packs"),
        ),
        conversions = listOf(ResolvedQuantityUnitConversion(1, 1, 2, 0.5)),
    )

    private fun shownItems(data: WidgetShopping, listId: Int = 1) =
        widgetShoppingItemsOf(data, listId, UserSettings(), "en", '.')

    @Test
    fun theShoppingWidgetShowsWhatIsLeftOnItsListByName() {
        val data = shopping.copy(
            items = listOf(
                shoppingItem(1, note = "Zucchini"),
                shoppingItem(2, productId = 1),
                shoppingItem(3, note = "Bought", done = true),
                shoppingItem(4, note = "Other list", listId = 2),
            ),
        )

        assertEquals(listOf("Milk", "Zucchini"), shownItems(data).map { it.name })
    }

    @Test
    fun anItemShowsItsAmountInItsUnitAndItsNote() {
        val data = shopping.copy(
            items = listOf(shoppingItem(1, 1, note = "Organic", amount = 4.0, quId = 2)),
        )

        assertEquals("2 Packs · Organic", shownItems(data).single().details)
    }

    @Test
    fun aNoteWithoutProductIsTheItemsNameAndHasNoAmount() {
        val data = shopping.copy(items = listOf(shoppingItem(1, note = "Candles", amount = 3.0)))

        val item = shownItems(data).single()

        assertEquals("Candles", item.name)
        assertEquals(null, item.details)
    }

    @Test
    fun anItemWhoseProductIsNotKnownYetWaitsForTheNextDownload() {
        val data = shopping.copy(items = listOf(shoppingItem(1, productId = 99, note = "Note")))

        assertTrue(shownItems(data).isEmpty())
    }

    @Test
    fun theChoiceOfAListNeedsALoginAndTheFeature() {
        val lists = listOf(ShoppingList(1, "Groceries"))

        assertEquals(ShoppingListChoice.LoggedOut, shoppingListChoiceOf(false, true, lists))
        assertEquals(ShoppingListChoice.NotAvailable, shoppingListChoiceOf(true, false, lists))
        assertEquals(ShoppingListChoice.Lists(lists), shoppingListChoiceOf(true, true, lists))
    }

    @Test
    fun theShoppingWidgetAsksForItsListAndCanAskAgain() {
        val info = File("src/androidMain/res/xml/widget_shopping_info.xml").readText()

        assertTrue("ShoppingListWidgetConfigureActivity" in info)
        assertTrue("""android:widgetFeatures="reconfigurable"""" in info)
        assertFalse("configuration_optional" in info)
    }

    @Test
    fun aWideTitleRowHasTheTitleAndThePill() {
        assertEquals(HeaderLayout(true, HeaderAdd.Wide), headerLayoutOf(250.dp, 0, true))
    }

    @Test
    fun aNarrowerTitleRowMakesThePlusRound() {
        assertEquals(HeaderLayout(true, HeaderAdd.Round), headerLayoutOf(180.dp, 0, true))
    }

    @Test
    fun theNarrowestTitleRowKeepsTheIconAndThePlus() {
        assertEquals(HeaderLayout(false, HeaderAdd.Round), headerLayoutOf(110.dp, 0, true))
    }

    @Test
    fun theMonthKeepsItsTitleAndDropsThePlusBesideItsButtons() {
        assertEquals(HeaderLayout(true, HeaderAdd.Wide), headerLayoutOf(330.dp, 2, true, true))
        assertEquals(HeaderLayout(true, HeaderAdd.None), headerLayoutOf(250.dp, 2, true, true))
    }

    @Test
    fun theTitleAlwaysHasItsRoomBesideTheActions() {
        listOf(110, 180, 250, 330).forEach { width ->
            listOf(0, 2).forEach { actions ->
                val layout = headerLayoutOf(width.dp, actions, hasAdd = true)
                val add = when (layout.add) {
                    HeaderAdd.Wide -> WideAddWidth
                    HeaderAdd.Round -> TouchTarget
                    HeaderAdd.None -> 0.dp
                }
                val title = width.dp - ChipMargin - HeaderIconSize - HeaderIconGap - HeaderEnd -
                    TouchTarget * actions - add

                assertTrue(!layout.showsTitle || title >= MinTitleWidth, "$width dp, $actions")
            }
        }
    }

    @Test
    fun daysAreTappedOneByOneFrom48DpOn() {
        assertTrue(monthDayTargets(48f, 48f))
        assertFalse(monthDayTargets(47f, 60f))
        assertFalse(monthDayTargets(60f, 47f))
    }

    @Test
    fun everyPreviewHasTheProportionsOfTheWidgetsTargetSize() {
        val previews = mapOf(
            "tasks" to TasksPreviewSize,
            "month" to MonthPreviewSize,
            "schedule" to SchedulePreviewSize,
            "shopping" to ShoppingPreviewSize,
        )
        previews.forEach { (name, size) ->
            val info = File("src/androidMain/res/xml/widget_${name}_info.xml").readText()
            val cells = attribute(info, "targetCellWidth").toFloat() /
                attribute(info, "targetCellHeight").toFloat()

            val ratio = size.width / size.height / cells
            assertTrue(ratio in 0.8f..1.2f, "$name preview is $size")
        }
    }

    @Test
    fun widgetsHaveNoMaximumSize() {
        listOf("tasks", "month", "schedule", "shopping").forEach { name ->
            val info = File("src/androidMain/res/xml/widget_${name}_info.xml").readText()

            assertFalse("maxResize" in info, name)
        }
    }

    @Test
    fun everyLanguageNamesAndDescribesTheWidgetsApart() {
        val folders = File("src/androidMain/res").listFiles { file ->
            file.name.startsWith("values") && File(file, "strings.xml").exists()
        }!!
        val widgets = listOf("tasks", "month", "schedule", "shopping")
        folders.forEach { folder ->
            val strings = File(folder, "strings.xml").readText()
            val labels = widgets.map { stringOf(strings, "widget_${it}_label") }

            assertEquals(widgets.size, labels.distinct().size, folder.name)
            widgets.forEach { widget ->
                assertTrue(stringOf(strings, "widget_${widget}_description").isNotBlank())
            }
        }
    }

    private fun attribute(xml: String, name: String): String =
        Regex("""android:$name="([^"]*)"""").find(xml)!!.groupValues[1]

    private fun stringOf(xml: String, name: String): String =
        Regex("""<string name="$name">([^<]*)</string>""").find(xml)?.groupValues?.get(1)
            ?: error("$name is missing")

    @Test
    fun aWidgetBelowTwoCellsHighIsOneRow() {
        assertTrue(isCompact(109.dp))
        assertFalse(isCompact(110.dp))
    }

    @Test
    fun aNarrowMonthShowsTodayInsteadOfItsGrid() {
        assertTrue(isCompactMonth(width = 179.dp, height = 300.dp))
        assertFalse(isCompactMonth(width = 180.dp, height = 110.dp))
    }

    @Test
    fun aCompactTaskListSaysThereAreNoTasks() {
        val summary = compactTaskSummaryOf(emptyList(), "No tasks") { "" }

        assertEquals(CompactSummary("No tasks"), summary)
    }

    @Test
    fun aCompactTaskListShowsTheNextTaskOverdueFirstWithHowManyMore() {
        val tasks = widgetTasksOf(
            listOf(
                Task(1, "Later", dueDate = "2026-11-09"),
                Task(2, "Overdue", dueDate = "2026-11-01"),
                Task(3, "Undated"),
            ),
            today,
        )

        val summary = compactTaskSummaryOf(tasks, "No tasks") { "day $it" }

        assertEquals(
            CompactSummary(
                text = "Overdue",
                detail = "day ${epochDayOf("2026-11-01")}",
                badge = "+2",
                detailIsError = true,
            ),
            summary,
        )
    }

    @Test
    fun aCompactScheduleShowsTodaysNextEventWithHowManyMoreToday() {
        val events = listOf(
            CalendarEvent(CalendarEventKind.CHORE, "Vacuum", today, time = "10:00"),
            CalendarEvent(CalendarEventKind.TASK, "Mow", today),
            event("2026-11-06", "Tomorrow"),
        )

        val summary = compactScheduleSummaryOf(events, today, "Nothing") { "Title ${it.name}" }

        assertEquals(CompactSummary("Title Vacuum", "10:00", "+1"), summary)
    }

    @Test
    fun aCompactScheduleWithoutEventsTodaySaysSo() {
        val summary = compactScheduleSummaryOf(listOf(event("2026-11-06")), today, "Nothing") { "" }

        assertEquals(CompactSummary("Nothing"), summary)
    }

    @Test
    fun aCompactShoppingListNamesWhatIsLeftAndCountsIt() {
        val items = listOf(WidgetShoppingItem(1, "Milk", null), WidgetShoppingItem(2, "Eggs", null))

        assertEquals(
            CompactSummary("Groceries", "Milk, Eggs", "2"),
            compactShoppingSummaryOf("Groceries", items, "Empty"),
        )
        assertEquals(
            CompactSummary("Groceries", "Empty"),
            compactShoppingSummaryOf("Groceries", emptyList(), "Empty"),
        )
    }

    @Test
    fun aCompactMonthShowsTodayWithItsEventsAndTheirNumber() {
        val events = listOf(event("2026-11-05", "Milk"), event("2026-11-05", "Mow"))

        assertEquals(
            CompactSummary("Thu, 5 Nov", "Milk, Mow", "2"),
            compactMonthSummaryOf(events, today, "Thu, 5 Nov"),
        )
        assertEquals(
            CompactSummary("Thu, 5 Nov"),
            compactMonthSummaryOf(emptyList(), today, "Thu, 5 Nov"),
        )
    }

    @Test
    fun anEmptyScheduleFillsTheWidgetWithItsMessage() {
        assertTrue(scheduleIsEmpty(scheduleRowsOf(emptyList(), today)))
        assertFalse(scheduleIsEmpty(scheduleRowsOf(listOf(event("2026-11-08")), today)))
    }

    @Test
    fun aWideTaskListNamesTheCategoryAndTheAssignee() {
        val tasks = widgetTasksOf(
            listOf(Task(1, "Mow", categoryId = 4, assignedToUserId = 2)),
            today,
            categories = listOf(TaskCategory(4, "Garden")),
            users = listOf(User(2, "alex", "Alex")),
        )

        assertEquals("Garden · Alex", taskDetailsOf(tasks.single(), isWide = true))
        assertEquals(null, taskDetailsOf(tasks.single(), isWide = false))
    }

    @Test
    fun aTaskWithoutCategoryOrAssigneeAddsNothing() {
        val task = widgetTasksOf(listOf(Task(1, "Mow", categoryId = 9)), today).single()

        assertEquals(null, taskDetailsOf(task, isWide = true))
    }

    @Test
    fun everyWidgetCanBeTwoCellsWideAndOneHigh() {
        listOf("tasks", "month", "schedule", "shopping").forEach { name ->
            val info = File("src/androidMain/res/xml/widget_${name}_info.xml").readText()

            assertEquals("110dp", attribute(info, "minResizeWidth"), name)
            assertEquals("40dp", attribute(info, "minResizeHeight"), name)
        }
    }

    @Test
    fun aStoredSyncStaysReadable() {
        assertEquals(WidgetSync.OK, widgetSyncOf("OK"))
        assertEquals(WidgetSync.FAILED, widgetSyncOf("FAILED"))
        assertEquals(WidgetSync.REJECTED, widgetSyncOf("REJECTED"))
    }

    @Test
    fun anUnknownOrMissingSyncCountsAsFine() {
        assertEquals(WidgetSync.OK, widgetSyncOf(null))
        assertEquals(WidgetSync.OK, widgetSyncOf("STALE"))
    }

    @Test
    fun aRejectedLoginIsForTheAppAndEverythingElseMayBeRefreshed() {
        assertEquals(WidgetSync.REJECTED, widgetSyncOf(GrocyApiException.Unauthorized()))
        assertEquals(
            WidgetSync.REJECTED,
            widgetSyncOf(GrocyApiException.HomeAssistantTokenRejected()),
        )
        assertEquals(
            WidgetSync.REJECTED,
            widgetSyncOf(GrocyApiException.HomeAssistantForbidden()),
        )
        assertEquals(
            WidgetSync.FAILED,
            widgetSyncOf(GrocyApiException.Unreachable(IllegalStateException())),
        )
        assertEquals(WidgetSync.FAILED, widgetSyncOf(GrocyApiException.HttpError(500)))
    }

    @Test
    fun aFailureIsShownUntilARefreshRuns() {
        assertEquals(null, syncHintOf(WidgetSync.OK, isRefreshing = false))
        assertEquals(WidgetSync.FAILED, syncHintOf(WidgetSync.FAILED, isRefreshing = false))
        assertEquals(null, syncHintOf(WidgetSync.FAILED, isRefreshing = true))
    }

    @Test
    fun aOneRowWidgetShowsAFailureAsItsSecondLine() {
        val summary = CompactSummary("Milk", "Today", "+1")

        assertEquals(summary, summary.withSyncHint(null))
        assertEquals(
            CompactSummary("Milk", "Could not update", "+1", detailIsError = true),
            summary.withSyncHint("Could not update"),
        )
    }

    @Test
    fun refreshingOnlyTakesRoomTheRestDoesNotNeed() {
        assertTrue(headerLayoutOf(330.dp, 0, hasAdd = true, hasRefresh = true).showsRefresh)
        assertTrue(headerLayoutOf(330.dp, 2, true, true, hasRefresh = true).showsRefresh)
        assertFalse(headerLayoutOf(180.dp, 0, hasAdd = true, hasRefresh = true).showsRefresh)
        assertFalse(headerLayoutOf(330.dp, 0, hasAdd = true).showsRefresh)
    }

    @Test
    fun widgetsHaveTheirOwnErrorLayoutInEveryLanguage() {
        assertTrue(File("src/androidMain/res/layout/widget_error.xml").exists())
        File("src/androidMain/res").listFiles { file ->
            file.name.startsWith("values") && File(file, "strings.xml").exists()
        }!!.forEach { folder ->
            val strings = File(folder, "strings.xml").readText()

            assertTrue(stringOf(strings, "widget_error").isNotBlank(), folder.name)
        }
    }
}

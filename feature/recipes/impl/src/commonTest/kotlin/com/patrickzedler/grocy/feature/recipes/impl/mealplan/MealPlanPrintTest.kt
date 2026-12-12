package com.patrickzedler.grocy.feature.recipes.impl.mealplan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MealPlanPrintTest {

    private val days = listOf(
        PrintedMealPlanDay("Monday", "Dec 7", listOf("€4.50", "900 kcal per day")),
        PrintedMealPlanDay("Tuesday", "Dec 8", emptyList()),
    )

    private val soup = PrintedMealPlanEntry("Soup", listOf("2 servings", "Enough in stock"), false)

    private fun plan(
        sections: List<PrintedMealPlanSection>,
        weekCosts: String? = "Week costs: €12.00",
    ) = PrintedMealPlan("Meal plan", "Dec 7 – 13, 2026", weekCosts, days, sections)

    @Test
    fun headerNamesTheWeekAndItsCosts() {
        val body = mealPlanPrintBody(plan(emptyList()))

        assertTrue("<h1>Meal plan</h1>\n<h3>Dec 7 – 13, 2026</h3>" in body)
        assertTrue("Week costs: €12.00" in body)
    }

    @Test
    fun withoutPriceTrackingNoWeekCostsArePrinted() {
        val body = mealPlanPrintBody(plan(emptyList(), weekCosts = null))

        assertFalse("Week costs" in body)
    }

    @Test
    fun everyDayIsAColumnWithItsDateAndSummary() {
        val body = mealPlanPrintBody(plan(emptyList()))

        val headers = Regex("<th>([^<]+)<br>").findAll(body).map { it.groupValues[1] }.toList()
        assertEquals(listOf("Monday", "Tuesday"), headers)
        assertTrue("<div class=\"small muted\">900 kcal per day</div>" in body)
    }

    @Test
    fun everySectionIsARowWithItsEntriesUnderTheirDay() {
        val sections = listOf(
            PrintedMealPlanSection("Lunch · 12:00", listOf(listOf(soup), emptyList())),
        )

        val body = mealPlanPrintBody(plan(sections))

        assertTrue(
            "<tr><th>Lunch · 12:00</th><td><div class=\"entry\"><div>Soup</div>" +
                "<div class=\"small muted\">2 servings</div>" +
                "<div class=\"small muted\">Enough in stock</div></div></td><td></td></tr>" in body,
        )
    }

    @Test
    fun withoutNamedSectionsThereIsNoColumnOfNames() {
        val sections = listOf(PrintedMealPlanSection(null, listOf(listOf(soup), emptyList())))

        val body = mealPlanPrintBody(plan(sections))

        assertFalse("<th></th>" in body)
        assertTrue("<tr><td><div class=\"entry\">" in body)
    }

    @Test
    fun doneEntriesAreStruckThrough() {
        val done = soup.copy(done = true)
        val sections = listOf(PrintedMealPlanSection(null, listOf(listOf(done), emptyList())))

        val body = mealPlanPrintBody(plan(sections))

        assertTrue("<div class=\"done\">Soup</div>" in body)
    }

    @Test
    fun namesAreEscaped() {
        val entry = PrintedMealPlanEntry("<b>Fish & chips</b>", emptyList(), false)
        val sections = listOf(PrintedMealPlanSection("<i>", listOf(listOf(entry), emptyList())))

        val body = mealPlanPrintBody(plan(sections))

        assertFalse("<b>" in body)
        assertFalse("<i>" in body)
        assertTrue("&lt;b&gt;Fish &amp; chips&lt;/b&gt;" in body)
    }
}

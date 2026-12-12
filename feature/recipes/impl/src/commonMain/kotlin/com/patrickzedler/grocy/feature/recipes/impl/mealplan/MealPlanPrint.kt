package com.patrickzedler.grocy.feature.recipes.impl.mealplan

import com.patrickzedler.grocy.core.ui.escapeHtml

/** An entry as Grocy prints it: its name, struck through when done, and what is below it. */
internal data class PrintedMealPlanEntry(
    val name: String,
    val lines: List<String>,
    val done: Boolean,
)

/** A day's column header: weekday, date and Grocy's summary of the day (costs, energy). */
internal data class PrintedMealPlanDay(
    val weekday: String,
    val date: String,
    val summary: List<String>,
)

/** A row of the week: the section's name and time (null for the default one), entries per day. */
internal data class PrintedMealPlanSection(
    val label: String?,
    val days: List<List<PrintedMealPlanEntry>>,
)

/** The week as printed; [weekCosts] is Grocy's "Week costs", null without price tracking. */
internal data class PrintedMealPlan(
    val title: String,
    val week: String,
    val weekCosts: String?,
    val days: List<PrintedMealPlanDay>,
    val sections: List<PrintedMealPlanSection>,
)

/**
 * Grocy's printed meal plan, its page as the browser prints it: the week with its costs, then
 * the grid of a column per day and a row per section; the buttons and pictures stay on the
 * screen. The column of section names is left out while no section has a name.
 */
internal fun mealPlanPrintBody(plan: PrintedMealPlan): String = buildString {
    append("<h1>${plan.title.escapeHtml()}</h1>\n")
    append("<h3>${plan.week.escapeHtml()}</h3>\n")
    plan.weekCosts?.let { append("<p class=\"muted\">${it.escapeHtml()}</p>\n") }
    val labelled = plan.sections.any { it.label != null }
    append("<table class=\"week\">\n<thead><tr>")
    if (labelled) append("<th></th>")
    plan.days.forEach { day ->
        append("<th>${day.weekday.escapeHtml()}<br>")
        append("<span class=\"small muted\">${day.date.escapeHtml()}</span>")
        day.summary.forEach { append("<div class=\"small muted\">${it.escapeHtml()}</div>") }
        append("</th>")
    }
    append("</tr></thead>\n<tbody>\n")
    plan.sections.forEach { section ->
        append("<tr>")
        if (labelled) append("<th>${section.label.orEmpty().escapeHtml()}</th>")
        section.days.forEach { entries ->
            append("<td>")
            entries.forEach { appendEntry(it) }
            append("</td>")
        }
        append("</tr>\n")
    }
    append("</tbody>\n</table>\n")
}

private fun StringBuilder.appendEntry(entry: PrintedMealPlanEntry) {
    append("<div class=\"entry\">")
    val nameClass = if (entry.done) " class=\"done\"" else ""
    append("<div$nameClass>${entry.name.escapeHtml()}</div>")
    entry.lines.forEach { append("<div class=\"small muted\">${it.escapeHtml()}</div>") }
    append("</div>")
}

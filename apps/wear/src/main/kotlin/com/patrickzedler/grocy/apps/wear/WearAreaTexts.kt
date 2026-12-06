package com.patrickzedler.grocy.apps.wear

import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_battery_charging_full
import com.patrickzedler.grocy.core.resources.ic_rounded_checklist
import com.patrickzedler.grocy.core.resources.ic_rounded_cleaning_services
import com.patrickzedler.grocy.core.resources.ic_rounded_kitchen
import com.patrickzedler.grocy.core.resources.ic_rounded_restaurant
import com.patrickzedler.grocy.core.resources.ic_rounded_shopping_cart
import com.patrickzedler.grocy.core.resources.masterdata_batteries
import com.patrickzedler.grocy.core.resources.masterdata_chores
import com.patrickzedler.grocy.core.resources.meal_plan_title
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.start_meal_plan_nothing
import com.patrickzedler.grocy.core.resources.start_shopping_list_nothing
import com.patrickzedler.grocy.core.resources.start_shopping_list_undone
import com.patrickzedler.grocy.core.resources.stock_entry_due_soon
import com.patrickzedler.grocy.core.resources.tasks_title
import com.patrickzedler.grocy.core.resources.wear_due_soon
import com.patrickzedler.grocy.core.resources.wear_due_today
import com.patrickzedler.grocy.core.resources.wear_expired
import com.patrickzedler.grocy.core.resources.wear_meal_plan_done
import com.patrickzedler.grocy.core.resources.wear_meal_plan_left
import com.patrickzedler.grocy.core.resources.wear_nothing_due
import com.patrickzedler.grocy.core.resources.wear_overdue
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearSectionStatus
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource

/**
 * What the start page and the tiles say about an area's [status], each part a sentence of its
 * own; the caller resolves the strings, in a composable or a tile service.
 */
internal inline fun areaStatusParts(
    status: WearSectionStatus,
    plural: (PluralStringResource, Int) -> String,
    string: (StringResource) -> String,
): List<String> {
    val counts = when (status) {
        WearSectionStatus.Unknown -> return emptyList()
        is WearSectionStatus.ToBuy -> return listOf(
            if (status.count > 0) {
                plural(Res.plurals.start_shopping_list_undone, status.count)
            } else {
                string(Res.string.start_shopping_list_nothing)
            },
        )
        is WearSectionStatus.Planned -> return listOf(
            when {
                status.count == 0 -> string(Res.string.start_meal_plan_nothing)
                status.done == status.count -> string(Res.string.wear_meal_plan_done)
                else -> plural(Res.plurals.wear_meal_plan_left, status.count - status.done)
            },
        )
        is WearSectionStatus.Due -> listOfNotNull(
            countOf(Res.plurals.wear_overdue, status.overdue),
            countOf(Res.plurals.wear_due_today, status.dueToday),
            countOf(Res.plurals.wear_due_soon, status.dueSoon),
        )
        is WearSectionStatus.DueProducts -> listOfNotNull(
            countOf(Res.plurals.wear_expired, status.expired),
            countOf(Res.plurals.wear_overdue, status.overdue),
            countOf(Res.plurals.wear_due_soon, status.dueSoon),
        )
    }
    return counts.map { (text, count) -> plural(text, count) }
        .ifEmpty { listOf(string(Res.string.wear_nothing_due)) }
}

// Inline functions cannot hold local ones; a count of 0 says nothing
internal fun countOf(text: PluralStringResource, count: Int): Pair<PluralStringResource, Int>? =
    if (count > 0) text to count else null

internal val WearSection.title: StringResource
    get() = when (this) {
        WearSection.SHOPPING_LIST -> Res.string.shopping_list_list
        WearSection.CHORES -> Res.string.masterdata_chores
        WearSection.TASKS -> Res.string.tasks_title
        WearSection.DUE_PRODUCTS -> Res.string.stock_entry_due_soon
        WearSection.MEAL_PLAN -> Res.string.meal_plan_title
        WearSection.BATTERIES -> Res.string.masterdata_batteries
    }

internal val WearSection.icon: DrawableResource
    get() = when (this) {
        WearSection.SHOPPING_LIST -> Res.drawable.ic_rounded_shopping_cart
        WearSection.CHORES -> Res.drawable.ic_rounded_cleaning_services
        WearSection.TASKS -> Res.drawable.ic_rounded_checklist
        WearSection.DUE_PRODUCTS -> Res.drawable.ic_rounded_kitchen
        WearSection.MEAL_PLAN -> Res.drawable.ic_rounded_restaurant
        WearSection.BATTERIES -> Res.drawable.ic_rounded_battery_charging_full
    }

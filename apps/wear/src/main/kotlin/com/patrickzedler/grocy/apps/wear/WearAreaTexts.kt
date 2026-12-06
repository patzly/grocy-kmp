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
import com.patrickzedler.grocy.core.resources.product_group_stock
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.start_meal_plan_nothing
import com.patrickzedler.grocy.core.resources.start_shopping_list_nothing
import com.patrickzedler.grocy.core.resources.start_shopping_list_undone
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
 * What the start page and the widgets say about an area's [status], each part a sentence of its
 * own; the caller resolves the strings, in a composable or a widget service.
 */
internal inline fun areaStatusParts(
    status: WearSectionStatus,
    plural: (PluralStringResource, Int) -> String,
    string: (StringResource) -> String,
): List<String> = markedAreaStatusParts(status, plural, string).map { it.text }

/** How urgent a part of an area's status is, which the start page shows in its status color. */
internal enum class StatusMark { OVERDUE, DUE_TODAY, DUE_SOON }

/** A part of an area's status with how urgent it is, null for one that is not. */
internal data class StatusPart(val text: String, val mark: StatusMark? = null)

/** [areaStatusParts] with how urgent each part is, for the start page's colors. */
internal inline fun markedAreaStatusParts(
    status: WearSectionStatus,
    plural: (PluralStringResource, Int) -> String,
    string: (StringResource) -> String,
): List<StatusPart> {
    val counts = when (status) {
        WearSectionStatus.Unknown -> return emptyList()
        is WearSectionStatus.ToBuy -> return listOf(
            StatusPart(
                if (status.count > 0) {
                    plural(Res.plurals.start_shopping_list_undone, status.count)
                } else {
                    string(Res.string.start_shopping_list_nothing)
                },
            ),
        )
        is WearSectionStatus.Planned -> return listOf(
            StatusPart(
                when {
                    status.count == 0 -> string(Res.string.start_meal_plan_nothing)
                    status.done == status.count -> string(Res.string.wear_meal_plan_done)
                    else -> plural(Res.plurals.wear_meal_plan_left, status.count - status.done)
                },
            ),
        )
        // Like the phone's rows: overdue and expired red, due today blue, due soon yellow
        is WearSectionStatus.Due -> listOfNotNull(
            countOf(Res.plurals.wear_overdue, status.overdue, StatusMark.OVERDUE),
            countOf(Res.plurals.wear_due_today, status.dueToday, StatusMark.DUE_TODAY),
            countOf(Res.plurals.wear_due_soon, status.dueSoon, StatusMark.DUE_SOON),
        )
        is WearSectionStatus.DueProducts -> listOfNotNull(
            countOf(Res.plurals.wear_expired, status.expired, StatusMark.OVERDUE),
            countOf(Res.plurals.wear_overdue, status.overdue, StatusMark.OVERDUE),
            countOf(Res.plurals.wear_due_soon, status.dueSoon, StatusMark.DUE_SOON),
        )
    }
    return counts.map { count -> StatusPart(plural(count.text, count.count), count.mark) }
        .ifEmpty { listOf(StatusPart(string(Res.string.wear_nothing_due))) }
}

/** A count of an area's status with its text and how urgent it is. */
internal data class StatusCount(
    val text: PluralStringResource,
    val count: Int,
    val mark: StatusMark,
)

// Inline functions cannot hold local ones; a count of 0 says nothing
internal fun countOf(text: PluralStringResource, count: Int, mark: StatusMark): StatusCount? =
    if (count > 0) StatusCount(text, count, mark) else null

internal val WearSection.title: StringResource
    get() = when (this) {
        WearSection.SHOPPING_LIST -> Res.string.shopping_list_list
        WearSection.CHORES -> Res.string.masterdata_chores
        WearSection.TASKS -> Res.string.tasks_title
        WearSection.DUE_PRODUCTS -> Res.string.product_group_stock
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

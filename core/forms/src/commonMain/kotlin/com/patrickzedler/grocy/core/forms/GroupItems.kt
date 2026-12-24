package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.patrickzedler.grocy.core.design.component.FieldPlacement
import com.patrickzedler.grocy.core.design.component.LocalFieldPlacement
import com.patrickzedler.grocy.core.design.component.RoundedTextFieldDefaults

/**
 * One item of a group: text fields stand on their own ([fieldItem], [connectedFields]), every run
 * of other items ([rowItem]) is segmented like a list.
 */
@Immutable
sealed interface GroupItem {

    /** Keeps the item's state with it when the items before it change, like `key`. */
    val key: Any?

    /** One field, or 2 to 3 connected ones. */
    class Fields internal constructor(
        internal val fields: List<@Composable () -> Unit>,
        override val key: Any? = null,
    ) : GroupItem

    /** A segmented item, e.g. a switch, a choice or a list item. */
    class Row internal constructor(
        internal val content: @Composable (index: Int, count: Int) -> Unit,
        override val key: Any? = null,
    ) : GroupItem
}

/** A text field of a group, e.g. a [TextItem] or a [DropdownItem]. */
fun fieldItem(key: Any? = null, content: @Composable () -> Unit): GroupItem =
    GroupItem.Fields(listOf(content), key)

/** A segmented item of a group: item [index] of [count] in its run of such items. */
fun rowItem(key: Any? = null, content: @Composable (index: Int, count: Int) -> Unit): GroupItem =
    GroupItem.Row(content, key)

/**
 * The [fields] that are not null as connected fields, like Material's: the most 3 that belong
 * together, only the last with a hint and all with errors of one line. One left is a field of
 * its own, none is nothing.
 */
fun connectedFields(vararg fields: GroupItem?): GroupItem? {
    val visible = fields.filterNotNull().flatMap { item ->
        require(item is GroupItem.Fields) { "Only fields connect" }
        item.fields
    }
    require(visible.size <= MAX_CONNECTED_FIELDS) { "At most $MAX_CONNECTED_FIELDS fields connect" }
    return if (visible.isEmpty()) null else GroupItem.Fields(visible)
}

/**
 * Renders the [items] that are not null as one group: fields on their own with room for their
 * supporting text, rows segmented by their runs.
 */
@Composable
fun GroupItems(vararg items: GroupItem?) {
    val visible = items.filterNotNull()
    val slots = groupSlots(
        visible.map { item ->
            when (item) {
                is GroupItem.Fields -> item.fields.size
                is GroupItem.Row -> 0
            }
        },
    )
    visible.forEachIndexed { index, item ->
        val slot = slots[index]
        if (slot.spaceBefore) Spacer(Modifier.height(RoundedTextFieldDefaults.RowToFieldSpacing))
        key(item.key ?: index) {
            when (item) {
                is GroupItem.Row -> item.content(slot.rowIndex, slot.rowCount)
                is GroupItem.Fields -> item.fields.forEachIndexed { field, content ->
                    CompositionLocalProvider(LocalFieldPlacement provides slot.placements[field]) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * Where an item of a group stands: a row is item [rowIndex] of [rowCount] in its run, fields
 * have their [placements]; [spaceBefore] parts fields from the rows before them.
 */
internal data class GroupSlot(
    val rowIndex: Int = 0,
    val rowCount: Int = 0,
    val placements: List<FieldPlacement> = emptyList(),
    val spaceBefore: Boolean = false,
)

/**
 * The slots of a group's items, given by their number of fields; 0 is a row. A field reserves
 * its supporting line when anything follows it, connected ones only below the last.
 */
internal fun groupSlots(fieldCounts: List<Int>): List<GroupSlot> =
    fieldCounts.mapIndexed { index, fields ->
        if (fields == 0) {
            var start = index
            while (start > 0 && fieldCounts[start - 1] == 0) start--
            var end = index
            while (end < fieldCounts.lastIndex && fieldCounts[end + 1] == 0) end++
            GroupSlot(rowIndex = index - start, rowCount = end - start + 1)
        } else {
            val isLast = index == fieldCounts.lastIndex
            GroupSlot(
                placements = List(fields) { field ->
                    FieldPlacement(
                        index = field,
                        count = fields,
                        reservesSupportingLine = !isLast && field == fields - 1,
                    )
                },
                spaceBefore = index > 0 && fieldCounts[index - 1] == 0,
            )
        }
    }

/** What a field shows below it: an error replaces the hint, like Material's supporting text. */
internal fun supportingTextOf(error: String?, hint: String?): String? = error ?: hint

internal const val MAX_CONNECTED_FIELDS = 3

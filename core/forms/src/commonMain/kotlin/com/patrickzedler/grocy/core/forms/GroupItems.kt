package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.FieldPlacement
import com.patrickzedler.grocy.core.design.component.LocalFieldPlacement
import com.patrickzedler.grocy.core.design.component.SegmentedContainer

/**
 * One segment of a group: text fields in a container ([fieldItem], [connectedFields], [fieldRow])
 * or another item ([rowItem]).
 */
@Immutable
sealed interface GroupItem {

    /** Keeps the item's state with it when the items before it change, like `key`. */
    val key: Any?

    /** One field, 2 to 3 connected ones, or 2 side by side when they fit ([row]). */
    class Fields internal constructor(
        internal val fields: List<@Composable () -> Unit>,
        override val key: Any? = null,
        internal val row: FieldRow? = null,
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

/** A segmented item of a group, e.g. a switch: item [index] of [count] in the group. */
fun rowItem(key: Any? = null, content: @Composable (index: Int, count: Int) -> Unit): GroupItem =
    GroupItem.Row(content, key)

/**
 * The [fields] that are not null as connected fields in one item, like Material's: the most 3
 * that belong together, only the last with a hint and all with errors of one line. One left is a
 * field of its own, none is nothing.
 */
fun connectedFields(vararg fields: GroupItem?): GroupItem? {
    val visible = fields.filterNotNull().flatMap { item ->
        require(item is GroupItem.Fields) { "Only fields connect" }
        item.fields
    }
    require(visible.size <= MAX_CONNECTED_FIELDS) { "At most $MAX_CONNECTED_FIELDS fields connect" }
    return if (visible.isEmpty()) null else GroupItem.Fields(visible)
}

/** How two fields of a [fieldRow] stand: side by side from [minFieldWidth] each, else stacked. */
@Immutable
internal data class FieldRow(val minFieldWidth: Dp, val connected: Boolean)

object FieldRowDefaults {

    /** The space between two fields side by side. */
    val Gap = 16.dp

    /** The space between connected fields, the gap of Material's segmented list items. */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val ConnectedGap: Dp = ListItemDefaults.SegmentedGap

    /**
     * The least width of fields with short values and at most one action besides the error's
     * icon, e.g. names or a sort number: side by side in the items of phone screens.
     */
    val MinFieldWidth = 140.dp

    /**
     * The least width of fields with a stepper, more actions or long values, e.g. an amount, a
     * date with its buttons or the name of a store: side by side only in wide windows.
     */
    val WideMinFieldWidth = 220.dp
}

/**
 * The fields [start] and [end] side by side when each gets [minFieldWidth] (growing with the
 * font size), else one below the other, [connected] or each on its own. One left is a field of
 * its own, none is nothing.
 */
fun fieldRow(
    start: GroupItem?,
    end: GroupItem?,
    minFieldWidth: Dp = FieldRowDefaults.MinFieldWidth,
    connected: Boolean = false,
): GroupItem? {
    val visible = listOfNotNull(start, end).map { item ->
        require(item is GroupItem.Fields && item.fields.size == 1) {
            "Only single fields stand in a row"
        }
        item
    }
    return when (visible.size) {
        0 -> null
        1 -> visible.single()
        else -> GroupItem.Fields(
            fields = visible.map { it.fields.single() },
            key = visible.first().key,
            row = FieldRow(minFieldWidth, connected),
        )
    }
}

/**
 * Renders the [items] that are not null as one segmented group: each item is one of its segments,
 * fields in a container of their own, connected ones and rows of fields sharing one.
 */
@Composable
fun GroupItems(vararg items: GroupItem?) {
    val visible = items.filterNotNull()
    visible.forEachIndexed { index, item ->
        key(item.key ?: index) {
            when (item) {
                is GroupItem.Row -> item.content(index, visible.size)
                is GroupItem.Fields -> SegmentedContainer(index = index, count = visible.size) {
                    val row = item.row
                    if (row == null) {
                        Connected(item.fields)
                    } else {
                        FieldRowLayout(item.fields, row)
                    }
                }
            }
        }
    }
}

/** Connected [fields] one below the other, Material's segmented gap between them. */
@Composable
private fun Connected(fields: List<@Composable () -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(FieldRowDefaults.ConnectedGap)) {
        Placed(fields, connectedPlacements(fields.size))
    }
}

@Composable
private fun Placed(fields: List<@Composable () -> Unit>, placements: List<FieldPlacement>) {
    fields.forEachIndexed { field, content ->
        CompositionLocalProvider(LocalFieldPlacement provides placements[field]) { content() }
    }
}

@Composable
private fun FieldRowLayout(fields: List<@Composable () -> Unit>, row: FieldRow) {
    // The width inside the item, without its padding
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sideBySide = fitsSideBySide(maxWidth, row.minFieldWidth, LocalDensity.current.fontScale)
        when {
            sideBySide -> Row(horizontalArrangement = Arrangement.spacedBy(FieldRowDefaults.Gap)) {
                fields.forEach { content ->
                    Box(Modifier.weight(1f)) {
                        Placed(listOf(content), listOf(FieldPlacement.Single))
                    }
                }
            }
            row.connected -> Connected(fields)
            else -> Column(verticalArrangement = Arrangement.spacedBy(FieldRowDefaults.Gap)) {
                Placed(fields, List(fields.size) { FieldPlacement.Single })
            }
        }
    }
}

/** Whether two fields side by side in [width] get [minFieldWidth] each at the [fontScale]. */
internal fun fitsSideBySide(width: Dp, minFieldWidth: Dp, fontScale: Float): Boolean =
    (width - FieldRowDefaults.Gap) / 2 >= minFieldWidth * fontScale

/** The placements of [count] fields of one item: connected, one of them is on its own. */
internal fun connectedPlacements(count: Int): List<FieldPlacement> =
    List(count) { FieldPlacement(index = it, count = count) }

/** What a field shows below it: an error replaces the hint, like Material's supporting text. */
internal fun supportingTextOf(error: String?, hint: String?): String? = error ?: hint

internal const val MAX_CONNECTED_FIELDS = 3

package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.FieldConnection
import com.patrickzedler.grocy.core.design.component.FormFieldStyle
import com.patrickzedler.grocy.core.design.component.FormTextFieldDefaults
import com.patrickzedler.grocy.core.design.component.LocalFieldConnection
import com.patrickzedler.grocy.core.design.component.LocalFormFieldStyle
import com.patrickzedler.grocy.core.design.component.OuterCorners
import com.patrickzedler.grocy.core.design.component.LocalGroupSpacingFollows
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults

/**
 * One part of a group: text fields standing on their own ([fieldItem], [fieldRow]), connected
 * ([connectedFields]) or a segmented item ([rowItem]).
 */
@Immutable
sealed interface GroupItem {

    /** Keeps the item's state with it when the items before it change, like `key`. */
    val key: Any?

    /** One field, a few one below the other, or 2 side by side when they fit ([row]). */
    class Fields internal constructor(
        internal val fields: List<@Composable () -> Unit>,
        override val key: Any? = null,
        internal val row: FieldRow? = null,
    ) : GroupItem

    /**
     * Up to 3 fields that belong together, connected on a page ([connectedFields]): their
     * [parts] are single fields or [fieldRow]s.
     */
    class Connected internal constructor(
        internal val parts: List<Fields>,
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

/**
 * A segmented item of a group, e.g. a switch: item [index] of [count] items that follow each
 * other without a field between them.
 */
fun rowItem(key: Any? = null, content: @Composable (index: Int, count: Int) -> Unit): GroupItem =
    GroupItem.Row(content, key)

/** The [fields] one below the other as one item, e.g. the two inputs of one userfield. */
internal fun stackedFields(vararg fields: GroupItem): GroupItem =
    GroupItem.Fields(
        fields.flatMap { item ->
            require(item is GroupItem.Fields) { "Only fields stack" }
            item.fields
        },
    )

/**
 * The fields of [items] that are not null connected, at most 3: Material's filled fields 2 dp
 * apart, side by side too, with the outer corners of the group rounded. Only the last line keeps
 * a hint line, so the others show no hint; an error below one of them takes the room it needs.
 * In dialogs, which connect no fields, they stand on their own. One field or row left stands
 * alone.
 */
fun connectedFields(vararg items: GroupItem?, key: Any? = null): GroupItem? {
    val parts = items.filterNotNull().map { item ->
        require(item is GroupItem.Fields) { "Only fields connect" }
        item
    }
    require(parts.sumOf { it.fields.size } <= MAX_CONNECTED_FIELDS) {
        "At most $MAX_CONNECTED_FIELDS fields connect"
    }
    return when {
        parts.isEmpty() -> null
        // A row alone stays a row of fields on their own
        parts.size == 1 -> parts.single()
        else -> GroupItem.Connected(parts, key ?: parts.first().key)
    }
}

private const val MAX_CONNECTED_FIELDS = 3

/** How two fields of a [fieldRow] stand: side by side from [minFieldWidth] each, else stacked. */
@Immutable
internal data class FieldRow(val minFieldWidth: Dp)

object FieldRowDefaults {

    /** The space between two fields side by side. */
    val Gap = 16.dp

    /**
     * The least width of fields with short values and at most one action besides the error's
     * icon, e.g. names or a sort number: side by side on phone screens. Fields stand on their
     * own, without the padding of an item, so they are as wide as the 140 dp they had in one
     * while side by side in the same windows.
     */
    val MinFieldWidth = 156.dp

    /**
     * The least width of fields with a stepper, more actions or long values, e.g. an amount, a
     * date with its buttons or the name of a store: side by side only in wide windows, the same
     * ones as with the 220 dp they had in an item.
     */
    val WideMinFieldWidth = 236.dp
}

/**
 * The fields [start] and [end] side by side when each gets [minFieldWidth] (growing with the
 * font size), else one below the other. One left is a field of its own, none is nothing.
 */
fun fieldRow(
    start: GroupItem?,
    end: GroupItem?,
    minFieldWidth: Dp = FieldRowDefaults.MinFieldWidth,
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
            row = FieldRow(minFieldWidth),
        )
    }
}

/**
 * Renders the [items] that are not null as one group: fields on their own keeping the room of a
 * hint below them ([FormTextFieldDefaults.Spacing]), connected fields, and the segmented items
 * that follow each other as one segmented run. Ending in a field in a list, the
 * group leaves out its spacing to the next one ([endOverlap]): the field's hint line is it.
 */
@Composable
fun GroupItems(vararg items: GroupItem?) {
    val visible = items.filterNotNull()
    val places = segmentPlaces(visible.map { it is GroupItem.Row })
    val overlap = endOverlap(
        lastIsField = visible.lastOrNull().let { it != null && it !is GroupItem.Row },
        spacingFollows = LocalGroupSpacingFollows.current,
    )
    val connects = LocalFormFieldStyle.current == FormFieldStyle.Filled
    Column(Modifier.fillMaxWidth().overlapEnd(overlap)) {
        visible.forEachIndexed { index, item ->
            key(item.key ?: index) {
                val gap = gapBefore(
                    previousIsRow = visible.getOrNull(index - 1)?.let { it is GroupItem.Row },
                    isRow = item is GroupItem.Row,
                )
                if (gap > 0.dp) Spacer(Modifier.height(gap))
                when (item) {
                    is GroupItem.Row -> {
                        val place = places[index] ?: SegmentPlace(0, 1)
                        item.content(place.index, place.count)
                    }
                    is GroupItem.Fields -> FieldsLayout(item)
                    is GroupItem.Connected -> if (connects) {
                        ConnectedFieldsLayout(item.parts)
                    } else {
                        item.parts.forEach { FieldsLayout(it) }
                    }
                }
            }
        }
    }
}

/**
 * How far the next group may come up into the end of one ending in a field ([lastIsField]):
 * the group spacing, so the field's hint line alone keeps Material's spacing to it. A hint that
 * appears stays in that line, a longer one makes the group taller. Only where the spacing
 * follows ([spacingFollows]), elsewhere, e.g. at a dialog's end, the line would be cut off.
 */
internal fun endOverlap(lastIsField: Boolean, spacingFollows: Boolean): Dp =
    if (lastIsField && spacingFollows) SegmentedListDefaults.GroupSpacing else 0.dp

/** Measures as [overlap] shorter, so what follows comes up by it. */
private fun Modifier.overlapEnd(overlap: Dp): Modifier {
    if (overlap == 0.dp) return this
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val height = (placeable.height - overlap.roundToPx()).coerceAtLeast(0)
        layout(placeable.width, height) { placeable.place(0, 0) }
    }
}

/** Where a segmented item stands: [index] of the [count] items that follow each other. */
internal data class SegmentPlace(val index: Int, val count: Int)

/**
 * The places of the items that [isRow], each run of them one segmented group; null for fields.
 */
internal fun segmentPlaces(isRow: List<Boolean>): List<SegmentPlace?> {
    val places = MutableList<SegmentPlace?>(isRow.size) { null }
    var start = 0
    while (start < isRow.size) {
        if (!isRow[start]) {
            start++
            continue
        }
        var end = start
        while (end < isRow.size && isRow[end]) end++
        for (index in start until end) places[index] = SegmentPlace(index - start, end - start)
        start = end
    }
    return places
}

/**
 * The space above an item after the one before it ([previousIsRow], null for the first): none
 * after a field, whose reserved hint line is Material's spacing, the segmented gap between two
 * items and [FormTextFieldDefaults.SpacingAbove] between an item and a field.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun gapBefore(previousIsRow: Boolean?, isRow: Boolean): Dp = when {
    previousIsRow == null || !previousIsRow -> 0.dp
    isRow -> ListItemDefaults.SegmentedGap
    else -> FormTextFieldDefaults.SpacingAbove
}

@Composable
private fun FieldsLayout(item: GroupItem.Fields) {
    val row = item.row
    if (row == null) {
        item.fields.forEach { it() }
    } else {
        FieldRowLayout(item.fields, row)
    }
}

/**
 * The [parts] connected: a row's fields side by side in one line when they fit like on their
 * own, else every field a line of its own; each field gets its place ([LocalFieldConnection]).
 */
@Composable
private fun ConnectedFieldsLayout(parts: List<GroupItem.Fields>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val lines = parts.flatMap { part ->
            val row = part.row
            if (row != null && fitsSideBySide(maxWidth, row.minFieldWidth, fontScale)) {
                listOf(part.fields)
            } else {
                part.fields.map { listOf(it) }
            }
        }
        val gap = Arrangement.spacedBy(FormTextFieldDefaults.ConnectedGap)
        Column {
            lines.forEachIndexed { lineIndex, line ->
                Row(horizontalArrangement = gap) {
                    line.forEachIndexed { cellIndex, field ->
                        val connection = FieldConnection(
                            corners = outerCorners(lineIndex, lines.size, cellIndex, line.size),
                            isLast = lineIndex == lines.lastIndex,
                        )
                        Box(Modifier.weight(1f)) {
                            CompositionLocalProvider(LocalFieldConnection provides connection) {
                                field()
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Which corners of the field [cell] of [cells] in line [line] of [lines] are the connected
 * group's outer ones.
 */
internal fun outerCorners(line: Int, lines: Int, cell: Int, cells: Int): OuterCorners {
    val top = line == 0
    val bottom = line == lines - 1
    val start = cell == 0
    val end = cell == cells - 1
    return OuterCorners(
        topStart = top && start,
        topEnd = top && end,
        bottomEnd = bottom && end,
        bottomStart = bottom && start,
    )
}

@Composable
private fun FieldRowLayout(fields: List<@Composable () -> Unit>, row: FieldRow) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sideBySide = fitsSideBySide(maxWidth, row.minFieldWidth, LocalDensity.current.fontScale)
        if (sideBySide) {
            Row(horizontalArrangement = Arrangement.spacedBy(FieldRowDefaults.Gap)) {
                fields.forEach { content ->
                    Box(Modifier.weight(1f)) { content() }
                }
            }
        } else {
            // Each keeps the room of its hint, Material's spacing between fields
            Column { fields.forEach { it() } }
        }
    }
}

/**
 * Whether two fields side by side in [width] get [minFieldWidth] each at the [fontScale]. Connected
 * fields decide the same, so they go side by side in the same windows, each 7 dp wider.
 */
internal fun fitsSideBySide(width: Dp, minFieldWidth: Dp, fontScale: Float): Boolean =
    (width - FieldRowDefaults.Gap) / 2 >= minFieldWidth * fontScale

/** What a field shows below it: an error replaces the hint, like Material's supporting text. */
internal fun supportingTextOf(error: String?, hint: String?): String? = error ?: hint

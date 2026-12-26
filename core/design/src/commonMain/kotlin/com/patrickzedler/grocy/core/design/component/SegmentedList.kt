package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Building blocks for the segmented list layout every screen and dialog uses. */
object SegmentedListDefaults {

    /** Distance between two groups. */
    val GroupSpacing = 16.dp

    // First, the padding below is made from it
    private val ContainerPaddingSize = 16.dp

    /** Padding inside a [SegmentedContainer]. */
    val ContainerPadding = PaddingValues(ContainerPaddingSize)

    /** Colors of segmented list items: Material's default surface on surfaceContainer. */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun colors(): ListItemColors = ListItemDefaults.segmentedColors()

    /** Container color of segmented items, the same as in [colors]. */
    val containerColor: Color
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.surface

    /** Shape of the item at [index] of [count] items in one group. */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun shape(index: Int, count: Int): Shape =
        ListItemDefaults.segmentedShapes(index = index, count = count).shape

    /**
     * Shape of content, e.g. a picture, inside the item at [index] of [count] with [padding]
     * ([ContainerPadding] of a [SegmentedContainer]): concentric with each of the item's
     * corners ([ConcentricShape]); a null side is no edge of the item.
     */
    @Composable
    fun contentShape(
        index: Int,
        count: Int,
        start: Dp? = ContainerPaddingSize,
        top: Dp? = ContainerPaddingSize,
        end: Dp? = ContainerPaddingSize,
        bottom: Dp? = ContainerPaddingSize,
    ): Shape = ConcentricShape(
        // Material builds the segmented shapes from rounded corners
        outer = shape(index, count) as CornerBasedShape,
        start = start,
        top = top,
        end = end,
        bottom = bottom,
    )
}

/**
 * A group of segmented items with an optional [title] above it, as one item of an
 * [InsetLazyColumn]. Below it always follows [SegmentedListDefaults.GroupSpacing] or more
 * ([LocalGroupSpacingFollows]).
 */
fun LazyListScope.segmentedGroup(
    key: Any? = null,
    title: StringResource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    insetItem(key = key) {
        CompositionLocalProvider(LocalGroupSpacingFollows provides true) {
            SegmentedGroup(title = title?.let { stringResource(it) }, content = content)
        }
    }
}

/**
 * Whether at least [SegmentedListDefaults.GroupSpacing] follows the group, so its end may lie in
 * it without being cut off: a group ending in a field leaves that spacing to the field's hint line.
 */
val LocalGroupSpacingFollows = staticCompositionLocalOf { false }

/** Items of one group with the segmented gap between them, optionally below a [title]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SegmentedGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        if (title != null) {
            GroupTitle(text = title)
        }
        content()
    }
}

/** Title of a group, placed directly on the screen background like text fields. */
@Composable
fun GroupTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleSmall,
) {
    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier
            .padding(bottom = 8.dp)
            .semantics { heading() },
    )
}

/**
 * A non-clickable segmented item for content that is no list item, e.g. buttons or a camera
 * preview, never text fields, which stand on their own. Use `SegmentedListItem` for clickable
 * rows.
 */
@Composable
fun SegmentedContainer(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = SegmentedListDefaults.ContainerPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = SegmentedListDefaults.shape(index = index, count = count),
        color = SegmentedListDefaults.containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * A dialog's explanation as an item of its own above its content: as the subtitle, a long text
 * would leave the content little room to scroll.
 */
@Composable
fun SegmentedHint(text: String, modifier: Modifier = Modifier) {
    SegmentedContainer(index = 0, count = 1, modifier = modifier) {
        SegmentedTexts(supporting = text)
    }
}

/**
 * Headline and supporting text of a [SegmentedContainer], styled like the texts of a list item,
 * e.g. above a button group or below a scanner; a [required] headline, e.g. above chips, gets
 * the asterisk of required fields ([FieldLabel]).
 */
@Composable
fun SegmentedTexts(
    modifier: Modifier = Modifier,
    headline: String? = null,
    supporting: String? = null,
    required: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (headline != null) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                LocalTextStyle provides MaterialTheme.typography.bodyLarge,
            ) {
                // A headline wraps, unlike a field's label
                FieldLabel(text = headline, required = required, maxLines = Int.MAX_VALUE)
            }
        }
        if (supporting != null) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.PlaceholderState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.material3.placeholder
import androidx.wear.compose.material3.placeholderShimmer
import androidx.wear.compose.material3.rememberPlaceholderState
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.settings_server_version_loading
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The main button of a detail page, off until the page's data is there. */
internal class SkeletonEdge(val icon: DrawableResource, val text: StringResource)

/**
 * A detail page until its data is there, instead of a spinner: [title] as the list showed it
 * (shimmering while unknown, e.g. opened from a widget), shimmering facts and the main [edge]
 * button switched off, so the page does not jump when the data arrives.
 */
@Composable
internal fun DetailSkeleton(title: String?, edge: SkeletonEdge?) {
    val listState = rememberTransformingLazyColumnState()
    if (edge == null) {
        ScreenScaffold(scrollState = listState) { SkeletonContent(title, listState, it) }
    } else {
        ScreenScaffold(
            scrollState = listState,
            edgeButton = {
                EdgeButton(onClick = {}, enabled = false) {
                    Icon(painter = painterResource(edge.icon), contentDescription = null)
                    Text(stringResource(edge.text))
                }
            },
        ) { SkeletonContent(title, listState, it) }
    }
}

@Composable
private fun SkeletonContent(
    title: String?,
    listState: TransformingLazyColumnState,
    contentPadding: PaddingValues,
) {
    val spec = rememberTransformationSpec()
    val placeholder = rememberPlaceholderState(isVisible = true)
    val loading = stringResource(Res.string.settings_server_version_loading)
    TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
        item(key = "title") {
            ListHeader(
                modifier = Modifier
                    .transformedHeight(this, spec)
                    .semantics { heading() },
            ) {
                if (title != null) {
                    Text(title, maxLines = 3, textAlign = TextAlign.Center)
                } else {
                    Bar(placeholder, Modifier.width(TITLE_WIDTH.dp))
                }
            }
        }
        item(key = "facts") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .semantics {
                        contentDescription = loading
                        liveRegion = LiveRegionMode.Polite
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FACT_WIDTHS.forEach { Bar(placeholder, Modifier.fillMaxWidth(it)) }
            }
        }
    }
}

/** A line of text not there yet. */
@Composable
private fun Bar(state: PlaceholderState, modifier: Modifier) {
    Box(
        modifier
            .height(BAR_HEIGHT.dp)
            .placeholderShimmer(state)
            .placeholder(state),
    )
}

private const val TITLE_WIDTH = 96
private const val BAR_HEIGHT = 16

// Lines of different length look like text
private val FACT_WIDTHS = listOf(0.7f, 0.5f, 0.6f)

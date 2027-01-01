package com.patrickzedler.grocy.core.ui.dialog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.dialogListScrollbar
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.help_address
import com.patrickzedler.grocy.core.resources.help_address_answer
import com.patrickzedler.grocy.core.resources.help_api_key
import com.patrickzedler.grocy.core.resources.help_api_key_answer
import com.patrickzedler.grocy.core.resources.help_connection
import com.patrickzedler.grocy.core.resources.help_connection_answer
import com.patrickzedler.grocy.core.resources.help_demo
import com.patrickzedler.grocy.core.resources.help_demo_answer
import com.patrickzedler.grocy.core.resources.help_features
import com.patrickzedler.grocy.core.resources.help_features_answer
import com.patrickzedler.grocy.core.resources.help_grocy
import com.patrickzedler.grocy.core.resources.help_grocy_answer
import com.patrickzedler.grocy.core.resources.help_hosting
import com.patrickzedler.grocy.core.resources.help_hosting_answer
import com.patrickzedler.grocy.core.resources.help_household
import com.patrickzedler.grocy.core.resources.help_household_answer
import com.patrickzedler.grocy.core.resources.help_offline
import com.patrickzedler.grocy.core.resources.help_offline_answer
import com.patrickzedler.grocy.core.resources.help_problems
import com.patrickzedler.grocy.core.resources.help_problems_answer
import com.patrickzedler.grocy.core.resources.help_scanning
import com.patrickzedler.grocy.core.resources.help_scanning_answer
import com.patrickzedler.grocy.core.resources.help_sessions
import com.patrickzedler.grocy.core.resources.help_sessions_answer
import com.patrickzedler.grocy.core.resources.title_help
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal class HelpItem(
    val question: StringResource,
    val answer: StringResource,
)

/** From the first steps (what Grocy is, hosting, logging in) to everyday questions. */
internal val HelpItems = listOf(
    HelpItem(Res.string.help_grocy, Res.string.help_grocy_answer),
    HelpItem(Res.string.help_hosting, Res.string.help_hosting_answer),
    HelpItem(Res.string.help_demo, Res.string.help_demo_answer),
    HelpItem(Res.string.help_address, Res.string.help_address_answer),
    HelpItem(Res.string.help_api_key, Res.string.help_api_key_answer),
    HelpItem(Res.string.help_connection, Res.string.help_connection_answer),
    HelpItem(Res.string.help_offline, Res.string.help_offline_answer),
    HelpItem(Res.string.help_features, Res.string.help_features_answer),
    HelpItem(Res.string.help_scanning, Res.string.help_scanning_answer),
    HelpItem(Res.string.help_household, Res.string.help_household_answer),
    HelpItem(Res.string.help_sessions, Res.string.help_sessions_answer),
    HelpItem(Res.string.help_problems, Res.string.help_problems_answer),
)

/** Where the help tells how to get a Grocy server. */
internal val HostingHelpIndex = HelpItems.indexOfFirst { it.question == Res.string.help_hosting }

/** The help, scrolled to how to get a Grocy server with its answer open. */
@Composable
fun HostingHelpDialog(onDismissRequest: () -> Unit, modifier: Modifier = Modifier) {
    HelpDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        openIndex = HostingHelpIndex,
    )
}

/** @param openIndex the item to scroll to and show with its answer, null for none. */
@Composable
internal fun HelpDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    openIndex: Int? = null,
) {
    val haptic = LocalHapticFeedback.current

    ScrollableAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        HelpDialogContent(
            openIndex = openIndex,
            onItemClick = { haptic.confirm() },
            onCloseClick = {
                haptic.confirm()
                onDismissRequest()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HelpDialogContent(
    modifier: Modifier = Modifier,
    openIndex: Int? = null,
    onItemClick: () -> Unit = {},
    onCloseClick: () -> Unit = {},
) {
    var expandedIndices by rememberSaveable { mutableStateOf(setOfNotNull(openIndex)) }

    ScrollableAlertDialogContent(
        modifier = modifier,
        title = { Text(stringResource(Res.string.title_help)) },
        confirmButton = {
            TextButton(
                onClick = onCloseClick,
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.action_close))
            }
        },
        isScrollableControlledByContent = true,
    ) {
        val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
        val colors = SegmentedListDefaults.colors()

        val listState = rememberLazyListState(openIndex ?: 0)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .dialogListScrollbar(listState),
            state = listState,
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            itemsIndexed(
                items = HelpItems,
                key = { _, item -> item.question.key },
            ) { index, item ->
                val expanded = index in expandedIndices
                SegmentedListItem(
                    onClick = {
                        onItemClick()
                        expandedIndices = if (expanded) {
                            expandedIndices - index
                        } else {
                            expandedIndices + index
                        }
                    },
                    shapes = ListItemDefaults.segmentedShapes(
                        index = index,
                        count = HelpItems.size,
                    ),
                    colors = colors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickCursor(),
                    contentPadding = PaddingValues(16.dp),
                    supportingContent = {
                        AnimatedVisibility(
                            visible = expanded,
                            enter = expandVertically(
                                animationSpec = spatialSpec,
                                expandFrom = Alignment.Top,
                            ),
                            exit = shrinkVertically(
                                animationSpec = spatialSpec,
                                shrinkTowards = Alignment.Top,
                            ),
                        ) {
                            Text(
                                text = stringResource(item.answer),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    },
                    content = { Text(stringResource(item.question)) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun HelpDialogPreview() {
    GrocyTheme {
        HelpDialogContent()
    }
}

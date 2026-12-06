package com.patrickzedler.grocy.core.design.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_sync
import com.patrickzedler.grocy.core.resources.ic_rounded_sync_problem
import com.patrickzedler.grocy.core.resources.sync_not_sent
import com.patrickzedler.grocy.core.resources.sync_sending
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The state of a change the server has not taken yet ([sync]) after a title, faded in and out:
 * e.g. a shopping list item checked off or a task completed offline.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SyncIndicator(sync: SyncState?, iconSize: Dp = SyncIndicatorIconSize) {
    Crossfade(
        targetState = shownSync(sync),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    ) { shown ->
        shown?.let { SyncIcon(it, iconSize) }
    }
}

/** The icon's size after a list item's title, like the cart icon in the stock overview. */
val SyncIndicatorIconSize = 18.dp

/**
 * [sync] as it shows: sending only once it takes a moment, so a change the server takes right
 * away does not flash an icon; a failure shows at once.
 */
@Composable
private fun shownSync(sync: SyncState?): SyncState? {
    var shown by remember { mutableStateOf(sync.takeIf { it == SyncState.FAILED }) }
    LaunchedEffect(sync) {
        if (sync == SyncState.SENDING && shown == null) delay(SendingIconDelay)
        shown = sync
    }
    return shown
}

/** Being sent in the muted color, failed in the error color, read as text like the chips. */
@Composable
private fun SyncIcon(sync: SyncState, size: Dp) {
    val (icon, tint, label) = when (sync) {
        SyncState.SENDING -> Triple(
            Res.drawable.ic_rounded_sync,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Res.string.sync_sending,
        )
        SyncState.FAILED -> Triple(
            Res.drawable.ic_rounded_sync_problem,
            MaterialTheme.colorScheme.error,
            Res.string.sync_not_sent,
        )
    }
    val description = stringResource(label)
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .padding(start = SyncIconGap)
            .size(size)
            // A description would replace the item's name for screen readers
            .clearAndSetSemantics { text = AnnotatedString(description) },
    )
}

private val SyncIconGap = 6.dp

private val SendingIconDelay = 500.milliseconds

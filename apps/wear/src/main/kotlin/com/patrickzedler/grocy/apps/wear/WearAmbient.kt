package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.AmbientTickEffect
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.patrickzedler.grocy.core.wear.WearAmbientStep
import com.patrickzedler.grocy.core.wear.WearShoppingItem
import com.patrickzedler.grocy.core.wear.burnInOffset

/**
 * Keeps the app on screen with the wrist down while [content] is shown: the watch then shows
 * [ambient], white text on black, moved every minute where the display needs burn-in protection.
 * [content] stays composed meanwhile, so its scroll position and page are there on waking up.
 */
@Composable
internal fun AmbientAware(
    ambient: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val manager = rememberAmbientModeManager()
    val mode = manager.currentAmbientMode
    val isAmbient = mode is AmbientMode.Ambient
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = if (isAmbient) {
                Modifier.alpha(0f).clearAndSetSemantics {}
            } else {
                Modifier
            },
        ) {
            content()
        }
        if (mode is AmbientMode.Ambient) {
            var minute by remember { mutableIntStateOf(0) }
            manager.AmbientTickEffect { minute++ }
            val (x, y) = if (mode.isBurnInProtectionRequired) burnInOffset(minute) else 0 to 0
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .offset { IntOffset(x.dp.roundToPx(), y.dp.roundToPx()) }
                    .padding(horizontal = AmbientHorizontalPadding, vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                ambient()
            }
        }
    }
}

/** The cooking step with the wrist down: its number and its text, nothing else. */
@Composable
internal fun AmbientStep(step: WearAmbientStep, number: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = number,
            modifier = Modifier.semantics { heading() },
            color = AmbientSecondary,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            text = step.text,
            color = Color.White,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** What is still to buy with the wrist down: the list's name and as many items as fit. */
@Composable
internal fun AmbientShoppingList(name: String, items: List<WearShoppingItem>, empty: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (name.isNotEmpty()) {
            Text(
                text = name,
                modifier = Modifier.semantics { heading() },
                color = AmbientSecondary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (items.isEmpty()) {
            Text(text = empty, color = Color.White, textAlign = TextAlign.Center)
        }
        items.take(MAX_AMBIENT_ITEMS).forEach { item ->
            Text(
                text = item.title,
                color = Color.White,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Light grey, no color: ambient screens are mostly black with white and grey text
private val AmbientSecondary = Color(0xFFBDBDBD)

// Keeps the lines inside the round screen
private val AmbientHorizontalPadding = 28.dp

// As many as a small round screen shows below the name
private const val MAX_AMBIENT_ITEMS = 5

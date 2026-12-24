package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * The detail pane beside a list before an item is chosen: [text] with [icon] directly on the
 * pane's surfaceContainer surface, the icon in one of Material 3 Expressive's shapes like the
 * empty states of Google's apps.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DetailPlaceholder(
    icon: Painter,
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            // The surface of a detail pane, where the app bar of details would be above it
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = TopAppBarDefaults.TopAppBarExpandedHeight)
            .paneMargin(ScreenPane.Detail)
            .paneSurface()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Directly on the pane's surface: it is no item, nothing to tap
        Column(
            modifier = Modifier.widthIn(max = PlaceholderMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Decorative like the icon in it, nothing to tap
            Box(
                modifier = Modifier
                    .size(ShapeSize)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(IconSize),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val PlaceholderMaxWidth = 360.dp
private val IconSize = 48.dp

// Room around the icon, so the shape's waves show
private val ShapeSize = 96.dp

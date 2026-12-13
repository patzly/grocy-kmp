package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.patrickzedler.grocy.core.design.component.AppBarIconButton
import com.patrickzedler.grocy.core.design.component.fullScreenDialogProperties
import com.patrickzedler.grocy.core.design.component.rememberZoomState
import com.patrickzedler.grocy.core.design.component.zoomable
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The width in pixels to download a picture at for a viewer [windowWidth] pixels wide: the
 * window's, at most [MAX_VIEWER_PICTURE_WIDTH]; null where the [storedWidth] one is as sharp.
 */
internal fun viewerPictureWidth(windowWidth: Int, storedWidth: Int): Int? =
    windowWidth.coerceAtMost(MAX_VIEWER_PICTURE_WIDTH).takeIf { it > storedWidth }

/**
 * A picture over the whole window, uncropped like Grocy's own picture view, to zoom with two
 * fingers, the mouse wheel with Ctrl, a double tap or Ctrl+Plus; Esc, back or the close button
 * close it. It shows [preview], the picture of [storedWidth] pixels the screen already shows,
 * and replaces it by a sharper one from [load] where the window is wider; that one is only kept
 * while the viewer is open. [description] tells screen readers what the picture shows.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PictureViewerDialog(
    description: String,
    preview: ImageBitmap?,
    storedWidth: Int,
    load: suspend (maxWidth: Int) -> ByteArray?,
    onDismissRequest: () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = fullScreenDialogProperties()) {
        val zoom = rememberZoomState()
        val focusRequester = remember { FocusRequester() }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentAlignment = Alignment.Center,
        ) {
            val width = viewerPictureWidth(constraints.maxWidth, storedWidth)
            // Not kept in the app's picture cache, a picture this large would push out many
            val sharper = if (width != null) {
                rememberPicture(key = width, cacheKey = null) { load(width) }
            } else {
                null
            }
            val shown = sharper ?: preview
            if (shown == null) {
                LoadingIndicator()
            } else {
                Image(
                    bitmap = shown,
                    contentDescription = description,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .zoomable(zoom, panWithOneFinger = true)
                        .focusRequester(focusRequester)
                        .focusable()
                        .graphicsLayer {
                            scaleX = zoom.zoom
                            scaleY = zoom.zoom
                            translationX = zoom.offset.x
                            translationY = zoom.offset.y
                        },
                )
            }
            AppBarIconButton(
                painter = painterResource(Res.drawable.ic_rounded_close),
                contentDescription = stringResource(Res.string.action_close),
                onClick = onDismissRequest,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(8.dp),
            )
        }
        // The keys zoom at once, without Tab first
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
}

/** Wide enough for a 4K screen's picture viewer, still a picture Grocy scales quickly. */
internal const val MAX_VIEWER_PICTURE_WIDTH = 2400

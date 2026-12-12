package com.patrickzedler.grocy.core.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.pdf_page
import java.io.File
import java.io.IOException
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun PdfDocumentView(
    bytes: ByteArray,
    isCovered: Boolean,
    onFailed: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val currentOnFailed by rememberUpdatedState(onFailed)
    val document by produceState<PdfPages?>(null, bytes) {
        val opened = withContext(Dispatchers.IO) { PdfPages.open(context, bytes) }
        if (opened == null) currentOnFailed()
        value = opened
        awaitDispose { opened?.close() }
    }
    val pages = document ?: return
    val zoom = rememberSaveable(saver = PdfZoomState.Saver) { PdfZoomState() }
    var viewSize by remember { mutableStateOf(Size.Zero) }

    BoxWithConstraints(
        modifier = modifier
            // Two fingers zoom and move; one is left to the list, which scrolls the pages
            // A new window size keeps the zoomed pages in it
            .onSizeChanged {
                viewSize = it.toSize()
                zoom.coerceOffset(viewSize)
            }
            // A mouse zooms with Ctrl and the wheel and, zoomed in, moves the pages by dragging,
            // before the list scrolls or drags them
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        when {
                            event.type == PointerEventType.Scroll &&
                                event.keyboardModifiers.isCtrlPressed -> {
                                zoom.wheel(change.scrollDelta.y, size.toSize())
                                change.consume()
                            }
                            event.type == PointerEventType.Move &&
                                change.type == PointerType.Mouse &&
                                event.buttons.isPrimaryPressed &&
                                zoom.zoom > 1f -> {
                                zoom.transform(
                                    factor = 1f,
                                    pan = change.position - change.previousPosition,
                                    size = size.toSize(),
                                )
                                change.consume()
                            }
                        }
                    }
                }
            }
            .pointerHoverIcon(if (zoom.zoom > 1f) GrabIcon else PointerIcon.Default)
            // Ctrl+Plus, Ctrl+Minus and Ctrl+0 like a browser, once Tab reached the pages
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) {
                    return@onKeyEvent false
                }
                when (event.key) {
                    Key.Plus, Key.Equals, Key.NumPadAdd -> zoom.step(zoomIn = true, viewSize)
                    Key.Minus, Key.NumPadSubtract -> zoom.step(zoomIn = false, viewSize)
                    Key.Zero, Key.NumPad0 -> zoom.reset()
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusable()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            zoom.transform(
                                factor = event.calculateZoom(),
                                pan = event.calculatePan(),
                                size = size.toSize(),
                            )
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        val width = with(LocalDensity.current) { maxWidth.roundToPx() }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.graphicsLayer {
                scaleX = zoom.zoom
                scaleY = zoom.zoom
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            },
        ) {
            items(pages.count) { index ->
                val page by produceState<ImageBitmap?>(null, pages, index, width) {
                    value = pages.render(index, width)
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(pages.aspectRatio(index))
                        .background(Color.White),
                ) {
                    page?.let {
                        Image(
                            bitmap = it,
                            contentDescription = stringResource(
                                Res.string.pdf_page,
                                index + 1,
                                pages.count,
                            ),
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

// Android's open hand over pages that can be moved
private val GrabIcon = PointerIcon(android.view.PointerIcon.TYPE_GRAB)

/** An open PDF; the renderer only takes one page at a time. */
private class PdfPages private constructor(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) {
    private val mutex = Mutex()
    private val ratios = List(renderer.pageCount) { index ->
        renderer.openPage(index).use { it.width.toFloat() / it.height.coerceAtLeast(1) }
    }

    val count: Int
        get() = ratios.size

    fun aspectRatio(index: Int): Float = ratios[index]

    /** Page [index] sharper than [width] pixels, so it stays readable when zoomed. */
    suspend fun render(index: Int, width: Int): ImageBitmap? = mutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                renderer.openPage(index).use { page ->
                    val pixels = min(width * RENDER_SCALE, MAX_RENDER_WIDTH).coerceAtLeast(1)
                    val height = (pixels / ratios[index]).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(pixels, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap.asImageBitmap()
                }
            } catch (_: IllegalStateException) {
                // Closed while the page was on its way, the screen is gone
                null
            }
        }
    }

    fun close() {
        // Waits for a page on its way: the renderer crashes when it closes meanwhile
        mutex.tryLock()
        renderer.close()
        descriptor.close()
    }

    companion object {
        /** Null when it is no PDF this device can read. */
        fun open(context: Context, bytes: ByteArray): PdfPages? {
            // The renderer needs a seekable file; gone from the disk once opened
            val file = File.createTempFile("document", ".pdf", context.cacheDir)
            return try {
                file.writeBytes(bytes)
                val descriptor =
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    PdfPages(descriptor, PdfRenderer(descriptor))
                } catch (e: IOException) {
                    descriptor.close()
                    throw e
                } catch (e: SecurityException) {
                    descriptor.close()
                    throw e
                }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            } finally {
                file.delete()
            }
        }
    }
}

private const val RENDER_SCALE = 2
private const val MAX_RENDER_WIDTH = 2400

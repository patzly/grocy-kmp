package com.patrickzedler.grocy.core.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.currentWindowFold
import com.patrickzedler.grocy.core.design.component.hingeSplit
import com.patrickzedler.grocy.core.design.component.rememberZoomState
import com.patrickzedler.grocy.core.design.component.zoomable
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
    val zoom = rememberZoomState()
    val fold = currentWindowFold()
    var left by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .onGloballyPositioned { left = it.positionInWindow().x }
            // Two fingers, Ctrl and the wheel or the keys zoom; one finger scrolls the pages
            .zoomable(zoom)
            .focusable(),
    ) {
        val density = LocalDensity.current
        val width = with(density) { maxWidth.roundToPx() }
        val gap = with(density) { PageGap.toPx() }
        // A fold through the pages in book posture: two pages, each in its half
        val halves = fold.verticalHinge?.let {
            hingeSplit(left, width.toFloat(), it.left, it.right, gap)
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(PageGap),
            modifier = Modifier.graphicsLayer {
                scaleX = zoom.zoom
                scaleY = zoom.zoom
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            },
        ) {
            if (halves == null) {
                items(pages.count) { index ->
                    PdfPage(pages, index, width, Modifier.fillMaxWidth())
                }
            } else {
                val (start, end) = halves
                items(pagePairs(pages.count)) { (first, second) ->
                    // Pages of a document read from the left like a printed book
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val startWidth = with(density) { start.toDp() }
                            val endWidth = with(density) { end.toDp() }
                            PdfPage(pages, first, start.toInt(), Modifier.width(startWidth))
                            if (second != null) {
                                PdfPage(pages, second, end.toInt(), Modifier.width(endWidth))
                            } else {
                                Spacer(Modifier.width(endWidth))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Page [index] of [pages] rendered [width] pixels wide on white, its number for readers. */
@Composable
private fun PdfPage(pages: PdfPages, index: Int, width: Int, modifier: Modifier) {
    val page by produceState<ImageBitmap?>(null, pages, index, width) {
        value = pages.render(index, width)
    }
    Box(
        modifier
            .aspectRatio(pages.aspectRatio(index))
            .background(Color.White),
    ) {
        page?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(Res.string.pdf_page, index + 1, pages.count),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val PageGap = 8.dp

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

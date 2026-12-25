package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The PDF [bytes] in [modifier], which needs a bounded height: it scrolls on its own. Android
 * renders its pages, pinching zooms, a foldable in book posture shows two pages side by side
 * like a book where the fold divides the view; browsers show them with their own viewer.
 * [onFailed] tells that this device cannot show it, e.g. a damaged file or a mobile browser
 * without a viewer.
 *
 * @param isCovered something of the app lies above it right now: a browser's viewer lies above
 *   all of Compose, so menus, dialogs and snackbars would be behind it; it hides meanwhile.
 */
@Composable
expect fun PdfDocumentView(
    bytes: ByteArray,
    isCovered: Boolean,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
)

/**
 * The pages of a document of [count] pages side by side like an open book: 1 and 2, 3 and 4,
 * the last one alone when the count is odd. Indices from 0.
 */
internal fun pagePairs(count: Int): List<Pair<Int, Int?>> =
    (0 until count step 2).map { it to (it + 1).takeIf { next -> next < count } }

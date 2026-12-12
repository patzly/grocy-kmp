package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/**
 * Prints like Grocy's pages do with the browser: the system's print dialog, which also saves as
 * PDF. Android uses its `PrintManager`, browsers their print dialog.
 */
@Stable
interface DocumentPrinter {
    /** Prints the page [html] (built and escaped by the app, it never runs scripts). */
    fun printHtml(title: String, html: String)

    /** Prints a PDF as it is, e.g. a manual. */
    fun printPdf(title: String, bytes: ByteArray)
}

@Composable
expect fun rememberDocumentPrinter(): DocumentPrinter

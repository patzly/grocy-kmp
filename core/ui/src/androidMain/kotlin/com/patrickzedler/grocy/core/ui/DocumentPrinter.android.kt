package com.patrickzedler.grocy.core.ui

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.FileOutputStream
import java.io.IOException

@Composable
actual fun rememberDocumentPrinter(): DocumentPrinter {
    val context = LocalContext.current
    return remember(context) { AndroidDocumentPrinter(context) }
}

// The print dialog needs the activity's context
private class AndroidDocumentPrinter(private val context: Context) : DocumentPrinter {
    // Lives until the next print, the job still lays out and writes from it
    private var webView: WebView? = null

    override fun printHtml(title: String, html: String) {
        val view = WebView(context)
        view.settings.javaScriptEnabled = false
        view.settings.allowFileAccess = false
        view.settings.allowContentAccess = false
        view.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                printManager()?.print(
                    title,
                    view.createPrintDocumentAdapter(title),
                    PrintAttributes.Builder().build(),
                )
            }
        }
        view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        webView = view
    }

    override fun printPdf(title: String, bytes: ByteArray) {
        printManager()?.print(title, PdfPrintAdapter(title, bytes), null)
    }

    private fun printManager(): PrintManager? =
        context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
}

/** Hands a finished PDF to the printer as it is, every page. */
private class PdfPrintAdapter(
    private val title: String,
    private val bytes: ByteArray,
) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(printFileNameOf(title))
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .build()
        // The PDF does not change with the paper, so the system lays it out only once
        callback.onLayoutFinished(info, oldAttributes == null)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback,
    ) {
        try {
            FileOutputStream(destination.fileDescriptor).use { it.write(bytes) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        }
    }
}

@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.io.encoding.Base64
import org.w3c.dom.HTMLElement

@Composable
actual fun rememberDocumentPrinter(): DocumentPrinter = remember { BrowserDocumentPrinter }

private object BrowserDocumentPrinter : DocumentPrinter {
    override fun printHtml(title: String, html: String) {
        printWhenLoaded(newPrintFrame(null)) { setFrameDocument(it, html) }
    }

    override fun printPdf(title: String, bytes: ByteArray) {
        // Revoked with the frame at the next print
        val url = pdfUrlOf(Base64.encode(bytes))
        printWhenLoaded(newPrintFrame(url)) { setFrameSource(it, url) }
    }

    private fun printWhenLoaded(frame: HTMLElement, load: (HTMLElement) -> Unit) {
        printOnLoad(frame)
        load(frame)
    }
}

/**
 * A hidden frame of the app's origin that runs no scripts, so the app can print it while its
 * document runs nothing; the frame of the previous print goes, with its PDF's URL.
 */
@JsFun(
    """(url) => {
        const old = document.getElementById('grocy-print-frame');
        if (old) {
            if (old.dataset.url) URL.revokeObjectURL(old.dataset.url);
            old.remove();
        }
        const frame = document.createElement('iframe');
        frame.id = 'grocy-print-frame';
        frame.setAttribute('sandbox', 'allow-same-origin allow-modals');
        frame.setAttribute('aria-hidden', 'true');
        frame.style.position = 'fixed';
        frame.style.width = '0';
        frame.style.height = '0';
        frame.style.border = '0';
        frame.style.visibility = 'hidden';
        if (url) frame.dataset.url = url;
        document.body.appendChild(frame);
        return frame;
    }""",
)
private external fun newPrintFrame(url: String?): HTMLElement

@JsFun(
    """(frame) => frame.addEventListener('load', () => {
        try { frame.contentWindow.print(); } catch (e) {}
    }, { once: true })""",
)
private external fun printOnLoad(frame: HTMLElement)

@JsFun("(frame, html) => { frame.srcdoc = html; }")
private external fun setFrameDocument(frame: HTMLElement, html: String)

@JsFun("(frame, url) => { frame.src = url; }")
private external fun setFrameSource(frame: HTMLElement, url: String)

@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlin.io.encoding.Base64

@Composable
actual fun rememberFileOpener(): FileOpener {
    val opener = remember { BrowserFileOpener() }
    DisposableEffect(opener) { onDispose(opener::release) }
    return opener
}

/** Opens PDFs as blob of their type in a new tab; nothing else, which could run as a page. */
private class BrowserFileOpener : FileOpener {

    override val opensEveryFile = false

    private var url: String? = null

    override fun open(file: SavedFile, isPdf: Boolean): Boolean {
        if (!isPdf) return false
        release()
        val opened = pdfUrlOf(Base64.encode(file.bytes))
        url = opened
        openInNewTab(opened)
        return true
    }

    // The tab keeps its copy of the document once loaded, the next file frees this one
    fun release() {
        url?.let(::revokeUrl)
        url = null
    }
}

@JsFun("(url) => { window.open(url, '_blank', 'noopener'); }")
private external fun openInNewTab(url: String)

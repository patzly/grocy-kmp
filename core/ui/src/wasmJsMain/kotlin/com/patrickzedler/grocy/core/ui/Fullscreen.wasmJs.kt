@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberFullscreenController(): FullscreenController = remember { BrowserFullscreen }

private object BrowserFullscreen : FullscreenController {
    override fun enter() = requestFullscreen()

    override fun exit() = exitFullscreen()
}

// Refused outside a click or by the page's permissions, then the page just stays as it is
@JsFun(
    """() => {
        const page = document.documentElement;
        if (!document.fullscreenElement && page.requestFullscreen) {
            page.requestFullscreen().catch(() => {});
        }
    }""",
)
private external fun requestFullscreen()

@JsFun("() => { if (document.fullscreenElement) document.exitFullscreen().catch(() => {}); }")
private external fun exitFullscreen()

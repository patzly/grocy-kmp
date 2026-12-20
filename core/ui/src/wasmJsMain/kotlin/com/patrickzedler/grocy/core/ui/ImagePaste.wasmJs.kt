@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue

@Composable
actual fun rememberImagePaste(onPicked: (PickedImage) -> Unit): ImagePaste {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val paste = remember {
        object : ImagePaste {
            override val canPaste = canReadClipboard()

            override var problem by mutableStateOf<PasteProblem?>(null)
                private set

            override fun paste() = readClipboardImage(
                onImage = ::onImage,
                onNone = { problem = PasteProblem.NO_PICTURE },
                onBlocked = { problem = PasteProblem.BLOCKED },
            )

            fun onImage(file: JsAny) {
                problem = null
                prepareImage(file) { currentOnPicked(it) }
            }
        }
    }
    // The browser's own paste command works without the clipboard API, also over plain HTTP
    DisposableEffect(paste) {
        val listener = addPasteListener(paste::onImage)
        onDispose { removePasteListener(listener) }
    }
    return paste
}

/** Missing without HTTPS and in older browsers. */
@JsFun("() => !!(navigator.clipboard && navigator.clipboard.read)")
private external fun canReadClipboard(): Boolean

@JsFun(
    """(onImage, onNone, onBlocked) => {
        navigator.clipboard.read()
            .then((items) => {
                for (const item of items) {
                    const type = item.types.find((type) => type.startsWith('image/'));
                    if (type) return item.getType(type);
                }
                return null;
            })
            .then((blob) => { if (blob) onImage(blob); else onNone(); })
            .catch((error) => {
                if (error && error.name === 'NotAllowedError') onBlocked(); else onNone();
            });
    }""",
)
private external fun readClipboardImage(
    onImage: (file: JsAny) -> Unit,
    onNone: () -> Unit,
    onBlocked: () -> Unit,
)

@JsFun(
    """(onImage) => {
        const listener = (event) => {
            const files = Array.from((event.clipboardData && event.clipboardData.files) || []);
            const file = files.find((file) => file.type.startsWith('image/'));
            if (file) { event.preventDefault(); onImage(file); }
        };
        window.addEventListener('paste', listener, true);
        return listener;
    }""",
)
private external fun addPasteListener(onImage: (file: JsAny) -> Unit): JsAny

@JsFun("(listener) => window.removeEventListener('paste', listener, true)")
private external fun removePasteListener(listener: JsAny)

package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlin.io.encoding.Base64

@OptIn(ExperimentalWasmJsInterop::class)
@Composable
actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember {
        { pickImageFile(capture = false) { file -> prepareImage(file) { currentOnPicked(it) } } }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
@Composable
actual fun rememberCameraCapture(onPicked: (PickedImage) -> Unit): CameraCapture? {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val hasCamera = remember { hasCoarsePointer() }
    if (!hasCamera) return null
    return remember {
        object : CameraCapture {
            // The browser asks for nothing: the camera app of the system takes the picture
            override val isDenied = false

            override fun capture() =
                pickImageFile(capture = true) { file -> prepareImage(file) { currentOnPicked(it) } }

            override fun openSettings() = Unit
        }
    }
}

/** Phones and tablets, whose browsers open the camera for a file input with `capture`. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.matchMedia('(pointer: coarse)').matches")
private external fun hasCoarsePointer(): Boolean

/**
 * Turns the picture upright (browsers apply its EXIF orientation when decoding), scales it down
 * and encodes it again without its metadata; GIFs and pictures the browser cannot decode stay as
 * they are.
 */
@OptIn(ExperimentalWasmJsInterop::class)
internal fun prepareImage(file: JsAny, onPrepared: (PickedImage) -> Unit) {
    // Pictures of the clipboard have none
    val name = fileName(file).ifBlank { DEFAULT_PICTURE_NAME }
    val original = {
        readFileBase64(file) { base64 -> onPrepared(PickedImage(Base64.decode(base64), name)) }
    }
    if (fileType(file) == "image/gif") {
        original()
        return
    }
    decodeImage(file) { bitmap, width, height ->
        if (bitmap == null || width <= 0 || height <= 0) {
            original()
        } else {
            val target = scaledSize(width, height)
            val quality = PICTURE_QUALITY / 100.0
            encodeImage(bitmap, target.width, target.height, quality) { png, base64 ->
                if (base64 == null) {
                    original()
                } else {
                    val fileName = preparedFileName(name, if (png) "png" else "jpg")
                    onPrepared(PickedImage(Base64.decode(base64), fileName))
                }
            }
        }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(capture, callback) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = 'image/*';
        if (capture) input.capture = 'environment';
        input.onchange = () => {
            const file = input.files && input.files[0];
            if (file) callback(file);
        };
        input.click();
    }""",
)
private external fun pickImageFile(capture: Boolean, callback: (file: JsAny) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(file) => file.name || ''")
internal external fun fileName(file: JsAny): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(file) => file.type || ''")
private external fun fileType(file: JsAny): String

/** The file arrives as base64 text: one string crosses into Wasm faster than single bytes. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(file, callback) => {
        const reader = new FileReader();
        reader.onload = () => {
            const url = reader.result;
            callback(url.substring(url.indexOf(',') + 1));
        };
        reader.readAsDataURL(file);
    }""",
)
internal external fun readFileBase64(file: JsAny, callback: (base64: String) -> Unit)

/** createImageBitmap applies the EXIF orientation, so width and height are those upright. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(file, callback) => {
        createImageBitmap(file, { imageOrientation: 'from-image' })
            .then((bitmap) => callback(bitmap, bitmap.width, bitmap.height))
            .catch(() => callback(null, 0, 0));
    }""",
)
private external fun decodeImage(
    file: JsAny,
    callback: (bitmap: JsAny?, width: Int, height: Int) -> Unit,
)

/** PNG only when a pixel is transparent, which JPEG would turn black. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(bitmap, width, height, quality, callback) => {
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        const context = canvas.getContext('2d');
        context.imageSmoothingQuality = 'high';
        context.drawImage(bitmap, 0, 0, width, height);
        bitmap.close();
        const pixels = context.getImageData(0, 0, width, height).data;
        let transparent = false;
        for (let i = 3; i < pixels.length; i += 4) {
            if (pixels[i] < 255) { transparent = true; break; }
        }
        canvas.toBlob((blob) => {
            if (!blob) { callback(transparent, null); return; }
            const reader = new FileReader();
            reader.onload = () => {
                const url = reader.result;
                callback(transparent, url.substring(url.indexOf(',') + 1));
            };
            reader.onerror = () => callback(transparent, null);
            reader.readAsDataURL(blob);
        }, transparent ? 'image/png' : 'image/jpeg', quality);
    }""",
)
private external fun encodeImage(
    bitmap: JsAny,
    width: Int,
    height: Int,
    quality: Double,
    callback: (png: Boolean, base64: String?) -> Unit,
)

@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.viewinterop.HtmlElementView
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import kotlin.coroutines.cancellation.CancellationException
import kotlin.js.JsArray
import kotlin.js.Promise
import kotlinx.coroutines.await
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLVideoElement

/** Pause between two analyzed frames; decoding in Wasm is slower than on Android. */
private const val FRAME_INTERVAL_MILLIS = 120L

private external interface CameraStartResult : JsAny {
    val stream: JsAny?
    val error: String?
}

private external interface CameraDevice : JsAny {
    val deviceId: String
    val label: String
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun <T> CameraPreview(
    analyzer: FrameAnalyzer<T>,
    isAnalyzing: Boolean,
    torchEnabled: Boolean,
    selection: CameraSelection,
    shape: Shape,
    onResult: (T) -> Unit,
    onStateChange: (CameraState) -> Unit,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val currentIsAnalyzing by rememberUpdatedState(isAnalyzing)
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnStateChange by rememberUpdatedState(onStateChange)
    val scope = rememberCoroutineScope()
    val video = remember { createVideoElement() }
    val canvas = remember { createCanvasElement() }
    val preferred = LocalScannerBehavior.current.camera
    // Raised when the camera shown was unplugged, so another one starts
    var unplugged by remember { mutableIntStateOf(0) }

    // The video lies above the Compose canvas, so it is rounded with CSS instead of a clip
    HtmlElementView(
        factory = { video },
        modifier = modifier.onSizeChanged { size ->
            val outline = shape.createOutline(size.toSize(), layoutDirection, density)
            setBorderRadius(video, outline.toCssBorderRadius(density.density))
        },
    )

    // Cameras plugged in or out while the scanner is open change the list at once
    DisposableEffect(selection) {
        val listener = addDeviceChangeListener {
            scope.launch {
                selection.cameras = listedCameras()
                val shown = selection.current
                if (shown != null && selection.cameras.none { it.id == shown.id }) {
                    selection.chosenId = null
                    unplugged++
                }
            }
        }
        onDispose { removeDeviceChangeListener(listener) }
    }

    LaunchedEffect(analyzer, selection.chosenId, preferred, unplugged) {
        // Without the permission browsers list no ids, then the direction decides
        val known = listedCameras()
        val deviceId = known.firstOrNull { it.id == selection.chosenId }?.id
            ?: known.firstOrNull { it.lens == CameraLens.EXTERNAL }?.id
                ?.takeIf { preferred == CameraLens.EXTERNAL }
        val facingMode = if (preferred == CameraLens.FRONT) "user" else "environment"
        val result = startCamera(video, facingMode, deviceId.orEmpty()).await<CameraStartResult>()
        val stream = result.stream
        if (stream == null) {
            currentOnStateChange(CameraState.Failed(cameraFailureOf(result.error)))
            return@LaunchedEffect
        }
        val cameras = listedCameras()
        val started = trackDeviceId(stream)
        val current = CameraOption(
            id = started,
            lens = browserCameraLens(cameraFacingMode(stream), trackLabel(stream)),
        )
        selection.cameras = cameras.map { if (it.id == started) current else it }
            .let(::orderedCameras)
            .let { if (current in it) it else listOf(current) + it }
        selection.current = current
        // The front camera shows like a mirror, its frames stay as they are for decoding. The
        // browser may have taken another camera, so the one it started decides.
        setMirrored(video, isMirrored(cameraFacingMode(stream), current.lens))
        try {
            // Browsers offer no torch API except on some Android devices
            currentOnStateChange(CameraState.Running(hasTorch = false))
            while (true) {
                delay(FRAME_INTERVAL_MILLIS)
                if (!currentIsAnalyzing) continue
                val imageData = grabFrame(video, canvas) ?: continue
                currentOnResult(analyzer.analyze(CameraFrame(imageData)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            currentOnStateChange(CameraState.Failed(CameraFailure.Error))
        } finally {
            stopCamera(video, stream)
        }
    }
}

private fun cameraFailureOf(errorName: String?): CameraFailure = when (errorName) {
    "NotAllowedError" -> CameraFailure.PermissionDenied
    "NotFoundError", "OverconstrainedError" -> CameraFailure.NoCamera
    "NotSupportedError", "SecurityError" -> CameraFailure.Unsupported
    else -> CameraFailure.Error
}

private fun createVideoElement(): HTMLVideoElement = js(
    """(() => {
        const video = document.createElement('video');
        video.muted = true;
        video.autoplay = true;
        video.playsInline = true;
        video.setAttribute('playsinline', '');
        video.setAttribute('aria-hidden', 'true');
        video.style.width = '100%';
        video.style.height = '100%';
        video.style.objectFit = 'cover';
        video.style.display = 'block';
        return video;
    })()""",
)

private fun createCanvasElement(): HTMLCanvasElement = js("document.createElement('canvas')")

/** The cameras the browser lists, empty ids and labels while the page may not use them. */
private suspend fun listedCameras(): List<CameraOption> {
    val devices = listCameras().await<JsArray<CameraDevice>>()
    return orderedCameras(
        (0 until devices.length).mapNotNull { devices[it] }
            .filter { it.deviceId.isNotEmpty() }
            .map { CameraOption(it.deviceId, browserCameraLens("", it.label)) },
    )
}

private fun listCameras(): Promise<JsArray<CameraDevice>> = js(
    """(() => {
        if (!navigator.mediaDevices || !navigator.mediaDevices.enumerateDevices) {
            return Promise.resolve([]);
        }
        return navigator.mediaDevices.enumerateDevices()
            .then((devices) => devices.filter((device) => device.kind === 'videoinput'))
            .catch(() => []);
    })()""",
)

private fun addDeviceChangeListener(onChange: () -> Unit): JsAny = js(
    """(() => {
        const listener = () => onChange();
        if (navigator.mediaDevices) {
            navigator.mediaDevices.addEventListener('devicechange', listener);
        }
        return listener;
    })()""",
)

private fun removeDeviceChangeListener(listener: JsAny) {
    js(
        """if (navigator.mediaDevices) {
            navigator.mediaDevices.removeEventListener('devicechange', listener);
        }""",
    )
}

/** The id of [stream]'s camera, empty where the browser reports none. */
private fun trackDeviceId(stream: JsAny): String = js(
    """(() => {
        const track = stream.getVideoTracks()[0];
        const settings = track && track.getSettings ? track.getSettings() : {};
        return settings.deviceId || '';
    })()""",
)

private fun trackLabel(stream: JsAny): String = js(
    """(() => {
        const track = stream.getVideoTracks()[0];
        return (track && track.label) || '';
    })()""",
)

/** The `facingMode` the browser reports for [stream]'s camera, empty where it reports none. */
private fun cameraFacingMode(stream: JsAny): String = js(
    """(() => {
        const track = stream.getVideoTracks()[0];
        const settings = track && track.getSettings ? track.getSettings() : {};
        return settings.facingMode || '';
    })()""",
)

private fun setMirrored(video: HTMLVideoElement, mirrored: Boolean) {
    js("video.style.transform = mirrored ? 'scaleX(-1)' : ''")
}

private fun setBorderRadius(video: HTMLVideoElement, radius: String) {
    js("video.style.borderRadius = radius")
}

/**
 * Resolves to { stream } or { error } with the name of the DOMException. Starts the camera of
 * [deviceId] where it is not empty, otherwise [facingMode] is only preferred, so a device
 * without that camera takes its other one.
 */
private fun startCamera(
    video: HTMLVideoElement,
    facingMode: String,
    deviceId: String,
): Promise<CameraStartResult> = js(
    """(() => {
        if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
            return Promise.resolve({ stream: null, error: 'NotSupportedError' });
        }
        return navigator.mediaDevices.getUserMedia({
            audio: false,
            video: {
                ...(deviceId
                    ? { deviceId: { exact: deviceId } }
                    : { facingMode: { ideal: facingMode } }),
                width: { ideal: 1280 },
                height: { ideal: 720 }
            }
        }).then((stream) => {
            video.srcObject = stream;
            return video.play().then(() => ({ stream: stream, error: null }));
        }).catch((error) => ({ stream: null, error: (error && error.name) || 'Error' }));
    })()""",
)

/** The current video frame as ImageData, or null while the video has no frame yet. */
private fun grabFrame(video: HTMLVideoElement, canvas: HTMLCanvasElement): JsAny? = js(
    """(() => {
        const width = video.videoWidth;
        const height = video.videoHeight;
        if (video.readyState < 2 || width === 0 || height === 0) return null;
        if (canvas.width !== width) canvas.width = width;
        if (canvas.height !== height) canvas.height = height;
        const context = canvas.getContext('2d', { willReadFrequently: true });
        context.drawImage(video, 0, 0, width, height);
        return context.getImageData(0, 0, width, height);
    })()""",
)

private fun stopCamera(video: HTMLVideoElement, stream: JsAny) {
    js("stream.getTracks().forEach((track) => track.stop()); video.srcObject = null;")
}

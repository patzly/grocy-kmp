package com.patrickzedler.grocy.core.scanner

import android.hardware.display.DisplayManager
import android.util.Size
import android.view.Surface
import android.view.View
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraIdentifier
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraPresenceListener
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState as CameraXState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import java.util.concurrent.Executors
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext

/** Enough detail for small barcodes and printed dates, small enough for several frames a second. */
private val ANALYSIS_SIZE = Size(1280, 720)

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
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsAnalyzing by rememberUpdatedState(isAnalyzing)
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnStateChange by rememberUpdatedState(onStateChange)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    val preferred = LocalScannerBehavior.current.camera
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(context) {
        provider = try {
            // The list comes with the provider, so its first camera is not taken for none
            ProcessCameraProvider.awaitInstance(context).also {
                selection.cameras = it.cameraOptions()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            currentOnStateChange(CameraState.Failed(CameraFailure.Error))
            null
        }
    }
    // Cameras plugged in or out while the scanner is open change the list at once
    DisposableEffect(provider) {
        val cameraProvider = provider ?: return@DisposableEffect onDispose {}
        selection.cameras = cameraProvider.cameraOptions()
        val listener = object : CameraPresenceListener {
            override fun onCamerasAdded(cameraIdentifiers: Set<CameraIdentifier>) {
                selection.cameras = cameraProvider.cameraOptions()
            }

            override fun onCamerasRemoved(cameraIdentifiers: Set<CameraIdentifier>) {
                selection.cameras = cameraProvider.cameraOptions()
            }
        }
        cameraProvider.addCameraPresenceListener(ContextCompat.getMainExecutor(context), listener)
        onDispose { cameraProvider.removeCameraPresenceListener(listener) }
    }
    // An unplugged camera gives way to the next one of the settings' order
    val chosen = provider?.let { chooseCamera(selection.cameras, selection.chosenId, preferred) }

    LaunchedEffect(lifecycleOwner, analyzer, provider, chosen) {
        val cameraProvider = provider ?: return@LaunchedEffect
        val selector = chosen?.let { option ->
            cameraProvider.availableCameraInfos.firstOrNull { it.id == option.id }?.cameraSelector
        }
        if (selector == null) {
            currentOnStateChange(CameraState.Failed(CameraFailure.NoCamera))
            return@LaunchedEffect
        }
        selection.current = chosen

        // The display the scanner is on, later turns follow through the display listener
        val initialRotation = view.display?.rotation ?: Surface.ROTATION_0
        val preview = Preview.Builder().setTargetRotation(initialRotation).build().apply {
            setSurfaceProvider { surfaceRequest = it }
        }
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            ANALYSIS_SIZE,
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        ),
                    )
                    .build(),
            )
            // The camera waits for the current frame to close, so frames never pile up
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setTargetRotation(initialRotation)
            .build()
        val frames = Channel<ImageProxy>(capacity = 1, onUndeliveredElement = { it.close() })
        val executor = Executors.newSingleThreadExecutor()
        analysis.setAnalyzer(executor) { image ->
            if (frames.trySend(image).isFailure) image.close()
        }

        val rotation = CameraRotation(
            initial = initialRotation,
            targets = listOf(
                RotationTarget(preview::setTargetRotation),
                RotationTarget(analysis::setTargetRotation),
            ),
        )
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val displayListener = DisplayRotationListener(view, rotation)
        displayManager.registerDisplayListener(displayListener, null)
        var cameraStates: LiveData<CameraXState>? = null
        var cameraStateObserver: Observer<CameraXState>? = null

        try {
            val boundCamera =
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            camera = boundCamera
            val hasTorch = boundCamera.cameraInfo.hasFlashUnit()
            currentOnStateChange(CameraState.Running(hasTorch))
            // Another app taking the camera, and getting it back, show in the scanner
            val observer = Observer<CameraXState> { state ->
                cameraStateOf(state.type.status, state.error?.kind, hasTorch)
                    ?.let(currentOnStateChange)
            }
            cameraStates = boundCamera.cameraInfo.cameraState
            cameraStateObserver = observer
            boundCamera.cameraInfo.cameraState.observe(lifecycleOwner, observer)
            withContext(Dispatchers.Default) {
                for (image in frames) {
                    try {
                        if (currentIsAnalyzing) {
                            val result = analyzer.analyze(CameraFrame(image))
                            withContext(Dispatchers.Main) { currentOnResult(result) }
                        }
                    } finally {
                        image.close()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            currentOnStateChange(CameraState.Failed(CameraFailure.Error))
        } finally {
            cameraStateObserver?.let { cameraStates?.removeObserver(it) }
            displayManager.unregisterDisplayListener(displayListener)
            analysis.clearAnalyzer()
            cameraProvider.unbind(preview, analysis)
            frames.close()
            executor.shutdown()
            camera = null
            surfaceRequest = null
        }
    }

    LaunchedEffect(camera, torchEnabled) {
        camera?.cameraControl?.enableTorch(torchEnabled)
    }

    // The viewfinder mirrors the front camera itself, as the surface request tells it
    surfaceRequest?.let {
        CameraXViewfinder(
            surfaceRequest = it,
            // A TextureView, which follows the rounded clip of the scanner unlike a SurfaceView
            implementationMode = ImplementationMode.EMBEDDED,
            modifier = modifier,
        )
    }
}

// Every camera CameraX lists has an identifier; the empty one matches no choice
private val CameraInfo.id: String
    get() = cameraIdentifier?.internalId.orEmpty()

// External cameras may report no direction, they are plugged in all the same
private fun ProcessCameraProvider.cameraOptions(): List<CameraOption> = orderedCameras(
    availableCameraInfos.map { info ->
        val lens = when (info.lensFacing) {
            CameraSelector.LENS_FACING_BACK -> CameraLens.BACK
            CameraSelector.LENS_FACING_FRONT -> CameraLens.FRONT
            else -> CameraLens.EXTERNAL
        }
        CameraOption(info.id, lens)
    },
)

// Turning by 180° keeps the activity, only the display tells about it
private class DisplayRotationListener(
    private val view: View,
    private val rotation: CameraRotation,
) : DisplayManager.DisplayListener {
    override fun onDisplayChanged(displayId: Int) {
        val display = view.display ?: return
        if (display.displayId == displayId) rotation.update(display.rotation)
    }

    override fun onDisplayAdded(displayId: Int) = Unit

    override fun onDisplayRemoved(displayId: Int) = Unit
}

private val CameraXState.Type.status: CameraStatus
    get() = when (this) {
        CameraXState.Type.PENDING_OPEN -> CameraStatus.PendingOpen
        CameraXState.Type.OPENING -> CameraStatus.Opening
        CameraXState.Type.OPEN -> CameraStatus.Open
        CameraXState.Type.CLOSING -> CameraStatus.Closing
        CameraXState.Type.CLOSED -> CameraStatus.Closed
    }

private val CameraXState.StateError.kind: CameraErrorKind
    get() = when (code) {
        CameraXState.ERROR_CAMERA_IN_USE -> CameraErrorKind.InUse
        CameraXState.ERROR_MAX_CAMERAS_IN_USE -> CameraErrorKind.MaxCamerasInUse
        CameraXState.ERROR_OTHER_RECOVERABLE_ERROR -> CameraErrorKind.OtherRecoverable
        CameraXState.ERROR_STREAM_CONFIG -> CameraErrorKind.StreamConfig
        CameraXState.ERROR_CAMERA_DISABLED -> CameraErrorKind.Disabled
        CameraXState.ERROR_DO_NOT_DISTURB_MODE_ENABLED -> CameraErrorKind.DoNotDisturb
        else -> CameraErrorKind.Fatal
    }

package com.leicamod.camera.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.RggbChannelVector
import android.util.Rational
import android.view.Surface
import android.view.View
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.DisplayOrientedMeteringPointFactory
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.LifecycleOwner
import com.leicamod.camera.data.model.AspectRatioMode
import com.leicamod.camera.data.model.CameraFormatters
import com.leicamod.camera.data.model.CameraHardwareCapabilities
import com.leicamod.camera.data.model.FlashMode
import com.leicamod.camera.data.model.LiveCameraSessionData
import com.leicamod.camera.data.model.ProCameraSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

data class CapturedPhotoPayload(
    val bitmap: Bitmap,
    val tempExifFile: File,
    val sessionData: LiveCameraSessionData
)

class LeicaCameraController(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var boundCamera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var previewUseCase: Preview? = null
    private var currentCapabilities = CameraHardwareCapabilities()
    private var lastLiveSession = LiveCameraSessionData()
    private var lastTelemetryDispatchMs = 0L

    @OptIn(ExperimentalCamera2Interop::class)
    suspend fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        isFrontCamera: Boolean,
        aspectRatio: AspectRatioMode,
        flashMode: FlashMode,
        initialZoomRatio: Float,
        onCapabilitiesReady: (CameraHardwareCapabilities) -> Unit,
        onLiveTelemetry: (LiveCameraSessionData) -> Unit,
        onError: (String) -> Unit
    ) {
        val provider = getCameraProvider()
        cameraProvider = provider

        val selector = if (isFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        val targetAspect = when (aspectRatio) {
            AspectRatioMode.RATIO_16_9, AspectRatioMode.FULL -> AspectRatio.RATIO_16_9
            AspectRatioMode.RATIO_4_3 -> AspectRatio.RATIO_4_3
        }

        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(
                AspectRatioStrategy(targetAspect, AspectRatioStrategy.FALLBACK_RULE_AUTO)
            )
            .build()

        val previewBuilder = Preview.Builder()
            .setResolutionSelector(resolutionSelector)

        val captureCallback = object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(
                session: CameraCaptureSession,
                request: CaptureRequest,
                result: TotalCaptureResult
            ) {
                val now = System.currentTimeMillis()
                if (now - lastTelemetryDispatchMs < 180L) return
                lastTelemetryDispatchMs = now

                val iso = result.get(CaptureResult.SENSOR_SENSITIVITY) ?: lastLiveSession.iso
                val shutterNs = result.get(CaptureResult.SENSOR_EXPOSURE_TIME) ?: lastLiveSession.shutterNs
                val aperture = result.get(CaptureResult.LENS_APERTURE) ?: currentCapabilities.defaultAperture
                val focalPhysical = result.get(CaptureResult.LENS_FOCAL_LENGTH) ?: currentCapabilities.baseFocalLengthMm
                val evIndex = result.get(CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION) ?: 0
                val evStops = evIndex * currentCapabilities.evStep
                val zoomRatio = boundCamera?.cameraInfo?.zoomState?.value?.zoomRatio ?: initialZoomRatio
                val equivMm = CameraFormatters.compute35mmEquivalent(
                    physicalFocalMm = focalPhysical,
                    sensorWidthMm = currentCapabilities.sensorWidthMm,
                    zoomRatio = zoomRatio
                )

                val updated = LiveCameraSessionData(
                    focalMm35Equiv = equivMm,
                    physicalFocalMm = focalPhysical,
                    aperture = aperture,
                    shutterNs = shutterNs,
                    iso = iso,
                    evStops = evStops,
                    zoomRatio = zoomRatio,
                    captureTimestampMs = now
                )
                lastLiveSession = updated
                onLiveTelemetry(updated)
            }
        }

        Camera2Interop.Extender(previewBuilder).setSessionCaptureCallback(captureCallback)

        val preview = previewBuilder.build().apply {
            setSurfaceProvider(surfaceProvider)
        }

        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setResolutionSelector(resolutionSelector)
            .setFlashMode(mapFlashMode(flashMode))
            .build()

        try {
            provider.unbindAll()
            val camera = provider.bindToLifecycle(
                lifecycleOwner,
                selector,
                preview,
                capture
            )
            boundCamera = camera
            previewUseCase = preview
            imageCapture = capture

            val inspected = CameraHardwareSpecs.inspect(camera.cameraInfo)
            currentCapabilities = inspected
            onCapabilitiesReady(inspected)

            setZoomRatio(initialZoomRatio)
            setTorch(flashMode == FlashMode.TORCH)
        } catch (t: Throwable) {
            onError("Không khởi tạo được camera: ${t.localizedMessage ?: "Lỗi thiết bị"}")
        }
    }

    fun updateFlash(flashMode: FlashMode) {
        imageCapture?.flashMode = mapFlashMode(flashMode)
        setTorch(flashMode == FlashMode.TORCH)
    }

    fun updateTargetRotation(rotation: Int) {
        imageCapture?.targetRotation = rotation
    }

    fun setZoomRatio(requestedZoom: Float) {
        val camera = boundCamera ?: return
        val zoomState = camera.cameraInfo.zoomState.value
        val min = zoomState?.minZoomRatio ?: 1f
        val max = zoomState?.maxZoomRatio ?: 4f
        camera.cameraControl.setZoomRatio(requestedZoom.coerceIn(min, max))
    }

    fun setTorch(enabled: Boolean) {
        val camera = boundCamera ?: return
        if (camera.cameraInfo.hasFlashUnit()) {
            camera.cameraControl.enableTorch(enabled)
        }
    }

    fun tapToFocus(view: View, x: Float, y: Float) {
        val camera = boundCamera ?: return
        val w = view.width.coerceAtLeast(1).toFloat()
        val h = view.height.coerceAtLeast(1).toFloat()
        val display = view.display
        val factory = if (display != null) {
            DisplayOrientedMeteringPointFactory(display, camera.cameraInfo, w, h)
        } else {
            SurfaceOrientedMeteringPointFactory(w, h)
        }
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        )
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        camera.cameraControl.startFocusAndMetering(action)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applyProSettings(pro: ProCameraSettings) {
        val camera = boundCamera ?: return
        val c2Control = Camera2CameraControl.from(camera.cameraControl)
        val builder = CaptureRequestOptions.Builder()

        val hasManualExposure = pro.isoOverride != null || pro.shutterNsOverride != null
        if (hasManualExposure) {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_MODE,
                CaptureRequest.CONTROL_AE_MODE_OFF
            )
            val iso = (pro.isoOverride ?: lastLiveSession.iso)
                .coerceIn(currentCapabilities.isoMin, currentCapabilities.isoMax)
            val shutterNs = (pro.shutterNsOverride ?: lastLiveSession.shutterNs)
                .coerceIn(currentCapabilities.exposureMinNs, currentCapabilities.exposureMaxNs)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, shutterNs)
            builder.setCaptureRequestOption(
                CaptureRequest.SENSOR_FRAME_DURATION,
                shutterNs.coerceAtLeast(33_333_333L)
            )
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_MODE,
                CaptureRequest.CONTROL_AE_MODE_ON
            )
            val evIndex = (pro.evStops / currentCapabilities.evStep).roundToInt()
                .coerceIn(currentCapabilities.evMinIndex, currentCapabilities.evMaxIndex)
            camera.cameraControl.setExposureCompensationIndex(evIndex)
        }

        if (pro.wbKelvin != null) {
            val (rGain, gGain, bGain) = CameraFormatters.kelvinToRggbGains(pro.wbKelvin)
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AWB_MODE,
                CaptureRequest.CONTROL_AWB_MODE_OFF
            )
            builder.setCaptureRequestOption(
                CaptureRequest.COLOR_CORRECTION_MODE,
                CaptureRequest.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX
            )
            builder.setCaptureRequestOption(
                CaptureRequest.COLOR_CORRECTION_GAINS,
                RggbChannelVector(rGain, gGain, gGain, bGain)
            )
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AWB_MODE,
                CaptureRequest.CONTROL_AWB_MODE_AUTO
            )
        }

        if (pro.focusNormalized != null) {
            val focusDist = pro.focusNormalized.coerceIn(0f, 1f) * currentCapabilities.minFocusDistance
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CaptureRequest.CONTROL_AF_MODE_OFF
            )
            builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, focusDist)
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            )
        }

        c2Control.setCaptureRequestOptions(builder.build())
    }

    suspend fun capturePhoto(
        aspectRatio: AspectRatioMode,
        isFrontCamera: Boolean,
        proSettings: ProCameraSettings
    ): Result<CapturedPhotoPayload> = runCatching {
        val capture = imageCapture ?: error("Camera chưa sẵn sàng để chụp")
        val tempFile = File(context.cacheDir, "capture_${System.currentTimeMillis()}.jpg")

        val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
        awaitImageCapture(capture, outputOptions)

        withContext(Dispatchers.Default) {
            val rawBitmap = decodeUprightBitmap(tempFile, mirrorHorizontal = isFrontCamera)
            val croppedBitmap = cropToAspectRatioIfNeeded(rawBitmap, aspectRatio)
            if (croppedBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }
            val captureTimestamp = System.currentTimeMillis()
            val finalSession = lastLiveSession.copy(
                iso = proSettings.isoOverride ?: lastLiveSession.iso,
                shutterNs = proSettings.shutterNsOverride ?: lastLiveSession.shutterNs,
                evStops = if (proSettings.isoOverride == null && proSettings.shutterNsOverride == null) {
                    proSettings.evStops
                } else {
                    lastLiveSession.evStops
                },
                captureTimestampMs = captureTimestamp
            )
            CapturedPhotoPayload(
                bitmap = croppedBitmap,
                tempExifFile = tempFile,
                sessionData = finalSession
            )
        }
    }

    private suspend fun awaitImageCapture(
        capture: ImageCapture,
        outputOptions: ImageCapture.OutputFileOptions
    ) = suspendCancellableCoroutine<Unit> { cont ->
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onError(exception: ImageCaptureException) {
                    if (cont.isActive) cont.resumeWithException(exception)
                }
            }
        )
    }

    private suspend fun getCameraProvider(): ProcessCameraProvider =
        suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener(
                {
                    runCatching { future.get() }
                        .onSuccess { if (cont.isActive) cont.resume(it) }
                        .onFailure { if (cont.isActive) cont.resumeWithException(it) }
                },
                ContextCompat.getMainExecutor(context)
            )
        }

    private fun mapFlashMode(flashMode: FlashMode): Int = when (flashMode) {
        FlashMode.OFF, FlashMode.TORCH -> ImageCapture.FLASH_MODE_OFF
        FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashMode.ON -> ImageCapture.FLASH_MODE_ON
    }

    private fun decodeUprightBitmap(file: File, mirrorHorizontal: Boolean): Bitmap {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
            ?: error("Không giải mã được dữ liệu ảnh")
        val exif = runCatching { ExifInterface(file.absolutePath) }.getOrNull()
        val rotation = exif?.rotationDegrees ?: 0
        if (rotation == 0 && !mirrorHorizontal) return decoded

        val matrix = Matrix().apply {
            if (rotation != 0) postRotate(rotation.toFloat())
            if (mirrorHorizontal) postScale(-1f, 1f)
        }
        val transformed = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (transformed !== decoded) decoded.recycle()
        return transformed
    }

    private fun cropToAspectRatioIfNeeded(source: Bitmap, aspectRatio: AspectRatioMode): Bitmap {
        if (aspectRatio == AspectRatioMode.FULL) return source
        val isPortrait = source.height >= source.width
        val targetRatio = when (aspectRatio) {
            AspectRatioMode.RATIO_4_3 -> if (isPortrait) 3f / 4f else 4f / 3f
            AspectRatioMode.RATIO_16_9 -> if (isPortrait) 9f / 16f else 16f / 9f
            AspectRatioMode.FULL -> return source
        }
        val currentRatio = source.width.toFloat() / source.height.toFloat()
        if (kotlin.math.abs(currentRatio - targetRatio) < 0.02f) return source

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = source.height
            cropW = (cropH * targetRatio).roundToInt().coerceAtMost(source.width)
        } else {
            cropW = source.width
            cropH = (cropW / targetRatio).roundToInt().coerceAtMost(source.height)
        }
        val startX = ((source.width - cropW) / 2).coerceAtLeast(0)
        val startY = ((source.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, startX, startY, cropW, cropH)
    }

    fun release() {
        cameraProvider?.unbindAll()
        boundCamera = null
    }
}

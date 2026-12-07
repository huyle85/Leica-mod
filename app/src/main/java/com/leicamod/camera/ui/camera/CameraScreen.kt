package com.leicamod.camera.ui.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leicamod.camera.camera.LeicaCameraController
import com.leicamod.camera.camera.MediaStoreSaver
import com.leicamod.camera.camera.ShutterFeedbackPlayer
import com.leicamod.camera.camera.rememberOrientationMonitor
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.data.model.LeicaFrameStyle
import com.leicamod.camera.data.model.LutCatalog
import com.leicamod.camera.data.model.ProCameraSettings
import com.leicamod.camera.data.repository.LeicaPreferences
import com.leicamod.camera.exif.ExifMetadataExtractor
import com.leicamod.camera.frame.LeicaFrameRenderer
import com.leicamod.camera.lut.BitmapLutProcessor
import com.leicamod.camera.lut.GlLutCameraView
import com.leicamod.camera.ui.components.BottomShutterDeck
import com.leicamod.camera.ui.components.LeicaSettingsSheet
import com.leicamod.camera.ui.components.LutControlsBar
import com.leicamod.camera.ui.components.LutUltraIcon
import com.leicamod.camera.ui.components.ModeSelectorBar
import com.leicamod.camera.ui.components.PhotoPreviewDialog
import com.leicamod.camera.ui.components.ProControlsBar
import com.leicamod.camera.ui.components.TopControlBar
import com.leicamod.camera.ui.components.ViewfinderFrame
import com.leicamod.camera.ui.components.ZoomLensSelector
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CameraScreen(
    viewModel: CameraViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val orientation = rememberOrientationMonitor()
    val preferences = remember { LeicaPreferences(context) }
    val shutterFeedback = remember { ShutterFeedbackPlayer(context) }
    var shutterFlashTick by remember { mutableIntStateOf(0) }

    var hasCameraPermission by remember {
        mutableStateOf(hasCameraPermissionGranted(context))
    }
    var hasAskedPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAskedPermission = true
        hasCameraPermission = granted || hasCameraPermissionGranted(context)
    }

    LaunchedEffect(Unit) {
        viewModel.updateLeicaFrameSettings(preferences.loadFrameSettings())
        viewModel.setShutterSoundEnabled(preferences.loadShutterSoundEnabled())
        val grantedNow = hasCameraPermissionGranted(context)
        hasCameraPermission = grantedNow
        if (!grantedNow) {
            hasAskedPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
        viewModel.updateLatestGalleryUri(MediaStoreSaver.findLatestPhotoUri(context))
    }

    val cameraController = remember { LeicaCameraController(context) }
    val glCameraView = remember { GlLutCameraView(context) }

    val activeColorState = state.colorAdjustment

    LaunchedEffect(activeColorState) {
        glCameraView.updateColorState(activeColorState)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    val grantedNow = hasCameraPermissionGranted(context)
                    if (grantedNow != hasCameraPermission) {
                        hasCameraPermission = grantedNow
                    }
                    if (event == Lifecycle.Event.ON_RESUME) {
                        glCameraView.onResume()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> glCameraView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cameraController.release()
            glCameraView.releaseResources()
            shutterFeedback.release()
        }
    }

    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(1600)
            focusTapOffset = null
        }
    }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2200)
            viewModel.dismissBanner()
        }
    }

    LaunchedEffect(hasCameraPermission, state.isFrontCamera, state.aspectRatio) {
        if (!hasCameraPermission) return@LaunchedEffect
        cameraController.bindCamera(
            lifecycleOwner = lifecycleOwner,
            surfaceProvider = glCameraView.surfaceProvider,
            isFrontCamera = state.isFrontCamera,
            aspectRatio = state.aspectRatio,
            flashMode = state.flashMode,
            initialZoomRatio = state.activeLens.zoomRatio,
            onCapabilitiesReady = viewModel::onCapabilitiesReady,
            onLiveTelemetry = viewModel::onLiveTelemetry,
            onError = viewModel::showTransientMessage
        )
    }

    LaunchedEffect(state.flashMode) {
        if (hasCameraPermission) cameraController.updateFlash(state.flashMode)
    }

    LaunchedEffect(state.activeLens) {
        if (hasCameraPermission) cameraController.setZoomRatio(state.activeLens.zoomRatio)
    }

    LaunchedEffect(orientation.targetRotation) {
        if (hasCameraPermission) cameraController.updateTargetRotation(orientation.targetRotation)
    }

    LaunchedEffect(state.mode, state.proSettings) {
        if (!hasCameraPermission) return@LaunchedEffect
        if (state.mode == CameraMode.PRO) {
            cameraController.applyProSettings(state.proSettings)
        } else {
            cameraController.applyProSettings(ProCameraSettings())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UltraColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopControlBar(
            aspectRatio = state.aspectRatio,
            flashMode = state.flashMode,
            showGridAndLevel = state.showGridAndLevel,
            shutterSoundEnabled = state.shutterSoundEnabled,
            isQuickDrawerOpen = state.isQuickDrawerOpen,
            leicaFrameEnabled = state.leicaFrameSettings.enabled,
            leicaFrameStyle = state.leicaFrameSettings.style,
            onCycleAspectRatio = viewModel::cycleAspectRatio,
            onCycleFlash = viewModel::cycleFlashMode,
            onToggleQuickDrawer = viewModel::toggleQuickDrawer,
            onToggleGrid = viewModel::toggleGridAndLevel,
            onToggleShutterSound = {
                val next = !state.shutterSoundEnabled
                preferences.saveShutterSoundEnabled(next)
                viewModel.setShutterSoundEnabled(next)
            },
            onToggleLeicaFrame = {
                val updated = state.leicaFrameSettings.copy(enabled = !state.leicaFrameSettings.enabled)
                preferences.saveFrameSettings(updated)
                viewModel.updateLeicaFrameSettings(updated)
                viewModel.showTransientMessage(
                    if (updated.enabled) "Khung ảnh Leica: Bật" else "Khung ảnh Leica: Tắt"
                )
            },
            onCycleLeicaStyle = {
                val nextStyle = if (state.leicaFrameSettings.style == LeicaFrameStyle.LIGHT) {
                    LeicaFrameStyle.DARK
                } else {
                    LeicaFrameStyle.LIGHT
                }
                val updated = state.leicaFrameSettings.copy(style = nextStyle)
                preferences.saveFrameSettings(updated)
                viewModel.updateLeicaFrameSettings(updated)
            },
            onOpenSettings = { viewModel.toggleSettings(true) }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            ViewfinderFrame(
                aspectRatio = state.aspectRatio,
                showGridAndLevel = state.showGridAndLevel,
                showTelemetryOverlay = state.mode == CameraMode.PRO || state.colorAdjustment.hasColorChanges,
                telemetry = state.telemetryPreview,
                activeLutBadge = if (state.colorAdjustment.hasColorChanges) {
                    if (state.colorAdjustment.lutId != LutCatalog.ORIGINAL.id) {
                        "${state.colorAdjustment.lutName} ${(state.colorAdjustment.lutIntensity * 100).toInt()}%"
                    } else {
                        "LUT Fine-Tune"
                    }
                } else null,
                rollDegrees = orientation.rollDegrees,
                focusTapOffset = focusTapOffset,
                shutterFlashTick = shutterFlashTick,
                bottomOverlayContent = {
                    if (hasCameraPermission) {
                        // Bottom-left floating 3-ring LUT icon inside viewfinder (Xiaomi Ultra Pro style)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 14.dp, bottom = 12.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.isLutPanelOpen) Color(0x881A1A20)
                                    else Color(0x52000000)
                                )
                                .clickable(onClick = viewModel::toggleLutPanel),
                            contentAlignment = Alignment.Center
                        ) {
                            LutUltraIcon(
                                isPanelOpen = state.isLutPanelOpen,
                                hasActiveLut = state.colorAdjustment.hasColorChanges,
                                size = 18.dp
                            )
                        }

                        // Bottom-center floating zoom stops inside viewfinder
                        ZoomLensSelector(
                            options = state.availableLenses,
                            selectedLens = state.activeLens,
                            onSelectLens = viewModel::selectLens,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        factory = { glCameraView },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    focusTapOffset = offset
                                    cameraController.tapToFocus(glCameraView, offset.x, offset.y)
                                }
                            }
                    )
                } else {
                    CameraPermissionPrompt(
                        onRequestPermission = {
                            val grantedNow = hasCameraPermissionGranted(context)
                            if (grantedNow) {
                                hasCameraPermission = true
                            } else {
                                val activity = context.findActivity()
                                val canShowDialog = activity == null ||
                                    !hasAskedPermission ||
                                    ActivityCompat.shouldShowRequestPermissionRationale(
                                        activity,
                                        Manifest.permission.CAMERA
                                    )
                                if (canShowDialog) {
                                    hasAskedPermission = true
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            }
                        },
                        onOpenAppSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    )
                }
            }

            state.statusBanner?.let { banner ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(UltraColors.PillTranslucent)
                        .border(0.6.dp, UltraColors.Hairline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                        color = UltraColors.TextPrimary
                    )
                }
            }
        }

        if (state.isLutPanelOpen) {
            LutControlsBar(
                colorState = state.colorAdjustment,
                onSelectLut = viewModel::selectLutPreset,
                onToggleFineTune = viewModel::toggleLutFineTunePanel,
                onSelectTuneParam = viewModel::selectLutTuneParam,
                onUpdateTuneValue = viewModel::updateLutTuneValue,
                onResetFineTune = viewModel::resetLutFineTune
            )
        }

        if (state.mode == CameraMode.PRO) {
            ProControlsBar(
                proSettings = state.proSettings,
                capabilities = state.capabilities,
                liveIso = state.liveSession.iso,
                liveShutterNs = state.liveSession.shutterNs,
                onSelectParam = viewModel::selectProParam,
                onUpdateEv = viewModel::updateProEv,
                onUpdateIso = viewModel::updateProIso,
                onUpdateShutter = viewModel::updateProShutter,
                onUpdateWb = viewModel::updateProWb,
                onUpdateFocus = viewModel::updateProFocus,
                onResetParam = viewModel::resetProParam,
                onResetAll = viewModel::resetAllProParams
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(UltraColors.PureBlack),
            verticalArrangement = Arrangement.Bottom
        ) {
            ModeSelectorBar(
                selectedMode = state.mode,
                onSelectMode = viewModel::selectMode
            )

            BottomShutterDeck(
                isCapturing = state.isCapturing,
                lastSavedPhotoUri = state.lastSavedPhotoUri,
                onShutterClick = {
                    if (!hasCameraPermission) {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                        return@BottomShutterDeck
                    }
                    if (state.isCapturing) return@BottomShutterDeck
                    hostView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    if (state.shutterSoundEnabled) {
                        shutterFeedback.playShutterSound()
                    }
                    shutterFlashTick += 1
                    viewModel.setCapturing(true)
                    val activePro = if (state.mode == CameraMode.PRO) state.proSettings else ProCameraSettings()
                    val frameSettings = state.leicaFrameSettings
                    val activeMode = state.mode
                    val captureColorState = state.colorAdjustment

                    scope.launch {
                        cameraController.capturePhoto(
                            aspectRatio = state.aspectRatio,
                            isFrontCamera = state.isFrontCamera,
                            proSettings = activePro
                        ).onSuccess { payload ->
                            val exifMeta = withContext(Dispatchers.IO) {
                                ExifMetadataExtractor.extract(
                                    exifFilePath = payload.tempExifFile.absolutePath,
                                    session = payload.sessionData,
                                    capabilities = state.capabilities,
                                    proSettings = activePro
                                )
                            }

                            val gradedBitmap = BitmapLutProcessor.apply(
                                context = context,
                                source = payload.bitmap,
                                state = captureColorState
                            )
                            if (gradedBitmap !== payload.bitmap) {
                                payload.bitmap.recycle()
                            }

                            if (frameSettings.enabled && frameSettings.saveOriginalCopy) {
                                MediaStoreSaver.saveBitmapToGallery(
                                    context = context,
                                    bitmap = gradedBitmap,
                                    filePrefix = "LEICA_CLEAN",
                                    sourceExifPath = payload.tempExifFile.absolutePath,
                                    enrichedMetadata = exifMeta
                                )
                            }

                            val finalBitmap = if (frameSettings.enabled) {
                                withContext(Dispatchers.Default) {
                                    LeicaFrameRenderer.render(
                                        context = context,
                                        source = gradedBitmap,
                                        metadata = exifMeta,
                                        settings = frameSettings,
                                        mode = activeMode,
                                        colorState = captureColorState
                                    )
                                }
                            } else {
                                gradedBitmap
                            }

                            val saved = MediaStoreSaver.saveBitmapToGallery(
                                context = context,
                                bitmap = finalBitmap,
                                filePrefix = if (frameSettings.enabled) "LEICA" else "IMG",
                                sourceExifPath = payload.tempExifFile.absolutePath,
                                enrichedMetadata = exifMeta
                            )

                            if (finalBitmap !== gradedBitmap) {
                                finalBitmap.recycle()
                            }
                            gradedBitmap.recycle()
                            payload.tempExifFile.delete()

                            saved.onSuccess { res ->
                                val statusMsg = if (frameSettings.enabled) {
                                    "Đã lưu ảnh khung Leica (${exifMeta.focalDisplay} · ${exifMeta.shutterDisplay})"
                                } else {
                                    "Đã lưu ảnh: ${res.displayName}"
                                }
                                viewModel.onPhotoSaved(res.uri, statusMsg)
                            }.onFailure { err ->
                                viewModel.showTransientMessage("Lỗi lưu ảnh: ${err.localizedMessage}")
                            }
                        }.onFailure { err ->
                            viewModel.showTransientMessage("Lỗi chụp ảnh: ${err.localizedMessage}")
                        }
                    }
                },
                onGalleryClick = {
                    if (state.lastSavedPhotoUri != null) {
                        viewModel.setGalleryPreviewOpen(true)
                    } else {
                        viewModel.showTransientMessage("Chưa có ảnh nào trong thư viện")
                    }
                },
                onFlipCameraClick = viewModel::flipCamera
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (state.isSettingsOpen) {
        LeicaSettingsSheet(
            settings = state.leicaFrameSettings,
            telemetry = state.telemetryPreview,
            activeLutName = if (state.colorAdjustment.lutId != LutCatalog.ORIGINAL.id) {
                state.colorAdjustment.lutName
            } else {
                "LEICA AUTHENTIC"
            },
            onUpdateSettings = { updated ->
                preferences.saveFrameSettings(updated)
                viewModel.updateLeicaFrameSettings(updated)
            },
            onDismiss = { viewModel.toggleSettings(false) }
        )
    }

    if (state.isGalleryPreviewOpen && state.lastSavedPhotoUri != null) {
        PhotoPreviewDialog(
            photoUri = state.lastSavedPhotoUri!!,
            onDismiss = { viewModel.setGalleryPreviewOpen(false) }
        )
    }
}

@Composable
private fun CameraPermissionPrompt(
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UltraColors.DeepObsidian)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Cần quyền truy cập Camera",
            style = MaterialTheme.typography.titleMedium,
            color = UltraColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "LeicaMod cần quyền máy ảnh để hiển thị khung ngắm trực tiếp, điều chỉnh Pro và gắn khung Leica EXIF.",
            style = MaterialTheme.typography.bodyMedium,
            color = UltraColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(UltraColors.LeicaRed)
                .clickable(onClick = onRequestPermission)
                .padding(horizontal = 22.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Cấp quyền Camera",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = UltraColors.TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Mở Cài đặt ứng dụng",
            style = MaterialTheme.typography.labelSmall,
            color = UltraColors.TextMuted,
            modifier = Modifier.clickable(onClick = onOpenAppSettings).padding(6.dp)
        )
    }
}

private fun hasCameraPermissionGranted(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

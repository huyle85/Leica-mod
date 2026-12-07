package com.leicamod.camera.ui.camera

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.leicamod.camera.camera.CameraHardwareSpecs
import com.leicamod.camera.data.model.CameraFormatters
import com.leicamod.camera.data.model.CameraHardwareCapabilities
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.data.model.CameraTelemetryPreview
import com.leicamod.camera.data.model.CameraUiState
import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.ColorTuneParam
import com.leicamod.camera.data.model.FocalLensOption
import com.leicamod.camera.data.model.LeicaFrameSettings
import com.leicamod.camera.data.model.LiveCameraSessionData
import com.leicamod.camera.data.model.LutPreset
import com.leicamod.camera.data.model.ProParamType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun selectMode(mode: CameraMode) {
        _uiState.update { state ->
            state.copy(
                mode = mode,
                proSettings = if (mode != CameraMode.PRO) {
                    state.proSettings.copy(activeParam = null)
                } else {
                    state.proSettings
                },
                statusBanner = null
            )
        }
    }

    fun cycleAspectRatio() {
        _uiState.update { it.copy(aspectRatio = it.aspectRatio.next()) }
    }

    fun cycleFlashMode() {
        _uiState.update { it.copy(flashMode = it.flashMode.next()) }
    }

    fun toggleGridAndLevel() {
        _uiState.update { it.copy(showGridAndLevel = !it.showGridAndLevel) }
    }

    fun toggleQuickDrawer() {
        _uiState.update { it.copy(isQuickDrawerOpen = !it.isQuickDrawerOpen) }
    }

    fun setShutterSoundEnabled(enabled: Boolean) {
        _uiState.update { it.copy(shutterSoundEnabled = enabled) }
    }

    fun selectLens(lens: FocalLensOption) {
        _uiState.update { state ->
            val equiv = CameraFormatters.compute35mmEquivalent(
                physicalFocalMm = state.capabilities.baseFocalLengthMm,
                sensorWidthMm = state.capabilities.sensorWidthMm,
                zoomRatio = lens.zoomRatio
            )
            state.copy(
                activeLens = lens,
                telemetryPreview = state.telemetryPreview.copy(focalMm = equiv)
            )
        }
    }

    fun onCapabilitiesReady(capabilities: CameraHardwareCapabilities) {
        _uiState.update { state ->
            val lenses = CameraHardwareSpecs.availableLensOptions(capabilities, state.isFrontCamera)
            val safeLens = if (state.activeLens in lenses) state.activeLens else FocalLensOption.MAIN_1X
            state.copy(
                capabilities = capabilities,
                availableLenses = lenses,
                activeLens = safeLens
            )
        }
    }

    fun onLiveTelemetry(session: LiveCameraSessionData) {
        _uiState.update { state ->
            val pro = state.proSettings
            val displayIso = if (state.mode == CameraMode.PRO && pro.isoOverride != null) {
                pro.isoOverride
            } else {
                session.iso
            }
            val displayShutter = if (state.mode == CameraMode.PRO && pro.shutterNsOverride != null) {
                pro.shutterNsOverride
            } else {
                session.shutterNs
            }
            val displayEv = if (state.mode == CameraMode.PRO) pro.evStops else session.evStops
            state.copy(
                liveSession = session,
                telemetryPreview = CameraTelemetryPreview(
                    focalMm = session.focalMm35Equiv,
                    aperture = CameraFormatters.formatAperture(session.aperture),
                    shutter = CameraFormatters.formatShutter(displayShutter),
                    iso = displayIso,
                    evDisplay = CameraFormatters.formatEv(displayEv)
                )
            )
        }
    }

    fun selectProParam(param: ProParamType?) {
        _uiState.update { state ->
            state.copy(
                proSettings = state.proSettings.copy(activeParam = param),
                isLutPanelOpen = if (param != null) false else state.isLutPanelOpen
            )
        }
    }

    fun toggleLutPanel() {
        _uiState.update { state ->
            val nextOpen = !state.isLutPanelOpen
            state.copy(
                isLutPanelOpen = nextOpen,
                isQuickDrawerOpen = false,
                proSettings = if (nextOpen) state.proSettings.copy(activeParam = null) else state.proSettings
            )
        }
    }

    fun updateProEv(evStops: Float) {
        _uiState.update { state ->
            state.copy(
                proSettings = state.proSettings.copy(
                    evStops = evStops,
                    isoOverride = null,
                    shutterNsOverride = null
                )
            )
        }
    }

    fun updateProIso(iso: Int?) {
        _uiState.update { it.copy(proSettings = it.proSettings.copy(isoOverride = iso)) }
    }

    fun updateProShutter(shutterNs: Long?) {
        _uiState.update { state ->
            val cappedHint = if (shutterNs != null && shutterNs > state.capabilities.exposureMaxNs) {
                "Đã chọn ${CameraFormatters.formatShutter(shutterNs)} (HAL máy giới hạn ${CameraFormatters.formatShutter(state.capabilities.exposureMaxNs)})"
            } else {
                null
            }
            state.copy(
                proSettings = state.proSettings.copy(shutterNsOverride = shutterNs),
                statusBanner = cappedHint ?: state.statusBanner
            )
        }
    }

    fun updateProWb(kelvin: Int?) {
        _uiState.update { it.copy(proSettings = it.proSettings.copy(wbKelvin = kelvin)) }
    }

    fun updateProFocus(focusNormalized: Float?) {
        _uiState.update { it.copy(proSettings = it.proSettings.copy(focusNormalized = focusNormalized)) }
    }

    fun resetProParam(param: ProParamType) {
        _uiState.update { it.copy(proSettings = it.proSettings.resetParam(param)) }
    }

    fun resetAllProParams() {
        _uiState.update { state ->
            state.copy(
                proSettings = state.proSettings.copy(
                    evStops = 0f,
                    isoOverride = null,
                    shutterNsOverride = null,
                    wbKelvin = null,
                    focusNormalized = null
                )
            )
        }
    }

    fun selectLutPreset(preset: LutPreset) {
        _uiState.update { state ->
            state.copy(
                colorAdjustment = state.colorAdjustment.copy(
                    lutId = preset.id,
                    lutName = preset.name
                )
            )
        }
    }

    fun toggleLutFineTunePanel() {
        _uiState.update { state ->
            state.copy(
                colorAdjustment = state.colorAdjustment.copy(
                    showFineTunePanel = !state.colorAdjustment.showFineTunePanel
                )
            )
        }
    }

    fun selectLutTuneParam(param: ColorTuneParam) {
        _uiState.update { state ->
            state.copy(
                colorAdjustment = state.colorAdjustment.copy(
                    activeTuneParam = param,
                    showFineTunePanel = true
                )
            )
        }
    }

    fun updateLutTuneValue(param: ColorTuneParam, value: Float) {
        _uiState.update { state ->
            val current = state.colorAdjustment
            val updated = when (param) {
                ColorTuneParam.INTENSITY -> current.copy(lutIntensity = value.coerceIn(0f, 1f))
                ColorTuneParam.EXPOSURE -> current.copy(exposure = value.coerceIn(-1f, 1f))
                ColorTuneParam.CONTRAST -> current.copy(contrast = value.coerceIn(-1f, 1f))
                ColorTuneParam.HIGHLIGHTS -> current.copy(highlights = value.coerceIn(-1f, 1f))
                ColorTuneParam.SHADOWS -> current.copy(shadows = value.coerceIn(-1f, 1f))
                ColorTuneParam.WARMTH -> current.copy(warmth = value.coerceIn(-1f, 1f))
                ColorTuneParam.SATURATION -> current.copy(saturation = value.coerceIn(-1f, 1f))
            }
            state.copy(colorAdjustment = updated)
        }
    }

    fun resetLutFineTune() {
        _uiState.update { state ->
            state.copy(colorAdjustment = state.colorAdjustment.resetFineTune())
        }
    }

    fun setCapturing(capturing: Boolean) {
        _uiState.update { it.copy(isCapturing = capturing) }
    }

    fun onPhotoSaved(uri: Uri, message: String) {
        _uiState.update {
            it.copy(
                isCapturing = false,
                lastSavedPhotoUri = uri,
                statusBanner = message
            )
        }
    }

    fun updateLatestGalleryUri(uri: Uri?) {
        if (uri != null) {
            _uiState.update { it.copy(lastSavedPhotoUri = uri) }
        }
    }

    fun setGalleryPreviewOpen(open: Boolean) {
        _uiState.update { it.copy(isGalleryPreviewOpen = open) }
    }

    fun toggleLeicaFrame() {
        _uiState.update { state ->
            val nextEnabled = !state.leicaFrameSettings.enabled
            state.copy(
                leicaFrameSettings = state.leicaFrameSettings.copy(enabled = nextEnabled),
                statusBanner = if (nextEnabled) "Khung ảnh Leica: Bật" else "Khung ảnh Leica: Tắt"
            )
        }
    }

    fun updateLeicaFrameSettings(settings: LeicaFrameSettings) {
        _uiState.update { it.copy(leicaFrameSettings = settings) }
    }

    fun toggleSettings(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun flipCamera() {
        _uiState.update { state ->
            state.copy(
                isFrontCamera = !state.isFrontCamera,
                activeLens = FocalLensOption.MAIN_1X
            )
        }
    }

    fun showTransientMessage(message: String) {
        _uiState.update { it.copy(statusBanner = message, isCapturing = false) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}

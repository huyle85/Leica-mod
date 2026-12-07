package com.leicamod.camera.ui.camera

import androidx.lifecycle.ViewModel
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.data.model.CameraUiState
import com.leicamod.camera.data.model.FocalLensOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun selectMode(mode: CameraMode) {
        _uiState.update { it.copy(mode = mode, statusBanner = null) }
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

    fun selectLens(lens: FocalLensOption) {
        _uiState.update { state ->
            state.copy(
                activeLens = lens,
                telemetryPreview = state.telemetryPreview.copy(focalMm = lens.equivMm)
            )
        }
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

    fun toggleSettings(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun flipCamera() {
        _uiState.update { state ->
            state.copy(isFrontCamera = !state.isFrontCamera)
        }
    }

    fun showTransientMessage(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}

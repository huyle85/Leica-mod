package com.leicamod.camera

import com.leicamod.camera.data.model.AspectRatioMode
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.data.model.FlashMode
import com.leicamod.camera.data.model.FocalLensOption
import com.leicamod.camera.ui.camera.CameraViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraUiStateTest {

    @Test
    fun modeAndLensSwitchingUpdatesTelemetryFocalLength() {
        val viewModel = CameraViewModel()
        assertEquals(CameraMode.PHOTO, viewModel.uiState.value.mode)
        assertEquals(24, viewModel.uiState.value.telemetryPreview.focalMm)

        viewModel.selectMode(CameraMode.PRO)
        viewModel.selectLens(FocalLensOption.TELE_5X)

        assertEquals(CameraMode.PRO, viewModel.uiState.value.mode)
        assertEquals(FocalLensOption.TELE_5X, viewModel.uiState.value.activeLens)
        assertEquals(120, viewModel.uiState.value.telemetryPreview.focalMm)

        viewModel.selectLens(FocalLensOption.TELE_10X)
        assertEquals(240, viewModel.uiState.value.telemetryPreview.focalMm)
    }

    @Test
    fun aspectRatioAndFlashCycleCorrectly() {
        val viewModel = CameraViewModel()
        assertEquals(AspectRatioMode.RATIO_4_3, viewModel.uiState.value.aspectRatio)
        viewModel.cycleAspectRatio()
        assertEquals(AspectRatioMode.RATIO_16_9, viewModel.uiState.value.aspectRatio)
        viewModel.cycleAspectRatio()
        assertEquals(AspectRatioMode.FULL, viewModel.uiState.value.aspectRatio)

        assertEquals(FlashMode.OFF, viewModel.uiState.value.flashMode)
        viewModel.cycleFlashMode()
        assertEquals(FlashMode.AUTO, viewModel.uiState.value.flashMode)
    }

    @Test
    fun toggleLeicaFrameUpdatesEnabledState() {
        val viewModel = CameraViewModel()
        assertTrue(viewModel.uiState.value.leicaFrameSettings.enabled)
        viewModel.toggleLeicaFrame()
        assertFalse(viewModel.uiState.value.leicaFrameSettings.enabled)
    }

    @Test
    fun lutPanelWorksAcrossBothPhotoAndProModes() {
        val viewModel = CameraViewModel()
        assertEquals(CameraMode.PHOTO, viewModel.uiState.value.mode)
        viewModel.toggleLutPanel()
        assertTrue(viewModel.uiState.value.isLutPanelOpen)

        viewModel.selectMode(CameraMode.PRO)
        assertEquals(CameraMode.PRO, viewModel.uiState.value.mode)
        assertTrue(viewModel.uiState.value.isLutPanelOpen)
    }
}

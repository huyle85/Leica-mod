package com.leicamod.camera.data.model

import android.net.Uri

enum class CameraMode(val label: String) {
    PHOTO("Ảnh"),
    PRO("Chuyên nghiệp")
}

enum class AspectRatioMode(val label: String, val widthRatio: Float, val heightRatio: Float) {
    RATIO_4_3("4:3", 3f, 4f),
    RATIO_16_9("16:9", 9f, 16f),
    FULL("FULL", 0f, 0f);

    fun next(): AspectRatioMode {
        val entries = entries
        return entries[(ordinal + 1) % entries.size]
    }
}

enum class FlashMode(val label: String) {
    OFF("Tắt"),
    AUTO("Tự động"),
    ON("Bật"),
    TORCH("Đèn pin");

    fun next(): FlashMode {
        val entries = entries
        return entries[(ordinal + 1) % entries.size]
    }
}

enum class FocalLensOption(
    val idleLabel: String,
    val zoomLabel: String,
    val zoomRatio: Float,
    val equivMm: Int
) {
    ULTRA_WIDE("0.6", "0.6x", 0.6f, 14),
    MAIN_1X("1", "1x", 1.0f, 24),
    TELE_2X("2", "2x", 2.0f, 48),
    TELE_3X("3", "3x", 3.0f, 72),
    TELE_5X("5", "5x", 5.0f, 120),
    TELE_10X("10", "10x", 10.0f, 240)
}

enum class LeicaFrameStyle(val label: String) {
    LIGHT("Viền Trắng"),
    DARK("Viền Đen")
}

data class LeicaFrameSettings(
    val enabled: Boolean = true,
    val style: LeicaFrameStyle = LeicaFrameStyle.LIGHT,
    val saveOriginalCopy: Boolean = false,
    val deviceTitle: String = "LEICA MOD · XIAOMI ULTRA VIBE",
    val showLutInSubtitle: Boolean = true,
    val showTimestampInSubtitle: Boolean = true
)

data class CameraTelemetryPreview(
    val focalMm: Int = 24,
    val aperture: String = "f/1.6",
    val shutter: String = "1/125s",
    val iso: Int = 100,
    val evDisplay: String = "+0.0 EV"
)

data class CameraUiState(
    val mode: CameraMode = CameraMode.PHOTO,
    val aspectRatio: AspectRatioMode = AspectRatioMode.RATIO_4_3,
    val flashMode: FlashMode = FlashMode.OFF,
    val showGridAndLevel: Boolean = true,
    val shutterSoundEnabled: Boolean = true,
    val isQuickDrawerOpen: Boolean = false,
    val activeLens: FocalLensOption = FocalLensOption.MAIN_1X,
    val availableLenses: List<FocalLensOption> = FocalLensOption.entries,
    val isFrontCamera: Boolean = false,
    val isCapturing: Boolean = false,
    val capabilities: CameraHardwareCapabilities = CameraHardwareCapabilities(),
    val liveSession: LiveCameraSessionData = LiveCameraSessionData(),
    val proSettings: ProCameraSettings = ProCameraSettings(),
    val colorAdjustment: ColorAdjustmentState = ColorAdjustmentState(),
    val isLutPanelOpen: Boolean = false,
    val leicaFrameSettings: LeicaFrameSettings = LeicaFrameSettings(),
    val telemetryPreview: CameraTelemetryPreview = CameraTelemetryPreview(),
    val lastSavedPhotoUri: Uri? = null,
    val isGalleryPreviewOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val statusBanner: String? = null
)

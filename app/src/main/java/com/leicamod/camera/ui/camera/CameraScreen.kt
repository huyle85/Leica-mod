package com.leicamod.camera.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.data.model.FocalLensOption
import com.leicamod.camera.ui.components.BottomShutterDeck
import com.leicamod.camera.ui.components.ModeSelectorBar
import com.leicamod.camera.ui.components.TopControlBar
import com.leicamod.camera.ui.components.ViewfinderFrame
import com.leicamod.camera.ui.components.ZoomLensSelector
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers
import kotlinx.coroutines.delay

@Composable
fun CameraScreen(
    viewModel: CameraViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2000)
            viewModel.dismissBanner()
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
            leicaFrameEnabled = state.leicaFrameSettings.enabled,
            onCycleAspectRatio = viewModel::cycleAspectRatio,
            onCycleFlash = viewModel::cycleFlashMode,
            onToggleGrid = viewModel::toggleGridAndLevel,
            onToggleLeicaFrame = viewModel::toggleLeicaFrame,
            onOpenSettings = { viewModel.showTransientMessage("Cài đặt khung Leica sẵn sàng ở bước hoàn thiện") }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            ViewfinderFrame(
                aspectRatio = state.aspectRatio,
                showGridAndLevel = state.showGridAndLevel,
                leicaFrameEnabled = state.leicaFrameSettings.enabled,
                telemetry = state.telemetryPreview,
                modifier = Modifier.fillMaxSize()
            )

            // Status toast inside viewfinder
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

            // Focal lens strip anchored cleanly above bottom controls
            ZoomLensSelector(
                options = FocalLensOption.entries,
                selectedLens = state.activeLens,
                onSelectLens = viewModel::selectLens,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }

        // Mode indicator hint strip (Pro / LUT quick slot)
        if (state.mode != CameraMode.PHOTO) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UltraColors.DeepObsidian)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.mode == CameraMode.PRO) {
                        "PRO: EV ${state.telemetryPreview.evDisplay} · ISO ${state.telemetryPreview.iso} · ${state.telemetryPreview.shutter}"
                    } else {
                        "LUT: Original (85%) · Đợi kết nối bộ lọc màu"
                    },
                    style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                    color = UltraColors.LeicaAmber
                )
            }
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
                mode = state.mode,
                leicaFrameEnabled = state.leicaFrameSettings.enabled,
                onShutterClick = {
                    viewModel.showTransientMessage("Đã mô phỏng chụp (${state.mode.label})")
                },
                onGalleryClick = {
                    viewModel.showTransientMessage("Chưa có ảnh trong phiên hiện tại")
                },
                onFlipCameraClick = viewModel::flipCamera
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

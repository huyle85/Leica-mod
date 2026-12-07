package com.leicamod.camera.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leicamod.camera.data.model.AspectRatioMode
import com.leicamod.camera.data.model.FlashMode
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers

@Composable
fun TopControlBar(
    aspectRatio: AspectRatioMode,
    flashMode: FlashMode,
    showGridAndLevel: Boolean,
    isLutPanelOpen: Boolean,
    hasActiveLut: Boolean,
    leicaFrameEnabled: Boolean,
    onCycleAspectRatio: () -> Unit,
    onCycleFlash: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleLutPanel: () -> Unit,
    onToggleLeicaFrame: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(UltraColors.PureBlack)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Aspect Ratio minimal text button (4:3 / 16:9 / FULL)
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onCycleAspectRatio)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = aspectRatio.label,
                style = MaterialTheme.typography.labelMedium.withTabularNumbers().copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = UltraColors.TextPrimary
            )
        }

        // Flash toggle
        TopIconButton(onClick = onCycleFlash) {
            FlashUltraIcon(flashMode = flashMode, size = 19.dp)
        }

        // Grid + leveler toggle
        TopIconButton(onClick = onToggleGrid) {
            GridLevelUltraIcon(active = showGridAndLevel, size = 19.dp)
        }

        // Universal LUT / Color Fine-Tune toggle (available in both Photo and Pro)
        TopIconButton(onClick = onToggleLutPanel) {
            LutUltraIcon(
                isPanelOpen = isLutPanelOpen,
                hasActiveLut = hasActiveLut,
                size = 19.dp
            )
        }

        // Ultra-clean Leica badge toggle (no bulky border box)
        val interaction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onToggleLeicaFrame
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(6.dp)) {
                drawCircle(
                    color = if (leicaFrameEnabled) UltraColors.LeicaRed else UltraColors.TextMuted
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "LEICA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.4.sp
                ),
                color = if (leicaFrameEnabled) UltraColors.TextPrimary else UltraColors.TextMuted
            )
        }

        // Settings button
        TopIconButton(onClick = onOpenSettings) {
            SettingsUltraIcon(size = 19.dp)
        }
    }
}

@Composable
private fun TopIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

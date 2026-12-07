package com.leicamod.camera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    leicaFrameEnabled: Boolean,
    onCycleAspectRatio: () -> Unit,
    onCycleFlash: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleLeicaFrame: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(UltraColors.SurfaceTranslucent)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Aspect Ratio pill (4:3 / 16:9 / FULL)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(UltraColors.PillTranslucent)
                .border(0.75.dp, UltraColors.Hairline, RoundedCornerShape(14.dp))
                .clickable(onClick = onCycleAspectRatio)
                .padding(horizontal = 11.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = aspectRatio.label,
                style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                color = UltraColors.TextPrimary
            )
        }

        // Flash toggle
        TopIconButton(
            onClick = onCycleFlash
        ) {
            FlashUltraIcon(flashMode = flashMode)
        }

        // Grid + spirit level toggle
        TopIconButton(
            onClick = onToggleGrid
        ) {
            GridLevelUltraIcon(active = showGridAndLevel)
        }

        // Quick Leica watermark toggle pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (leicaFrameEnabled) UltraColors.LeicaCrimson.copy(alpha = 0.22f)
                    else UltraColors.PillTranslucent
                )
                .border(
                    width = 0.85.dp,
                    color = if (leicaFrameEnabled) UltraColors.LeicaRed else UltraColors.Hairline,
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(onClick = onToggleLeicaFrame)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LeicaFrameBadgeIcon(enabled = leicaFrameEnabled, size = 15.dp)
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "LEICA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp
                ),
                color = if (leicaFrameEnabled) UltraColors.TextPrimary else UltraColors.TextSecondary
            )
        }

        // Settings button
        TopIconButton(
            onClick = onOpenSettings
        ) {
            SettingsUltraIcon()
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
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

package com.leicamod.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leicamod.camera.data.model.AspectRatioMode
import com.leicamod.camera.data.model.FlashMode
import com.leicamod.camera.data.model.LeicaFrameStyle
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers

@Composable
fun TopControlBar(
    aspectRatio: AspectRatioMode,
    flashMode: FlashMode,
    showGridAndLevel: Boolean,
    shutterSoundEnabled: Boolean,
    isQuickDrawerOpen: Boolean,
    leicaFrameEnabled: Boolean,
    leicaFrameStyle: LeicaFrameStyle,
    onCycleAspectRatio: () -> Unit,
    onCycleFlash: () -> Unit,
    onToggleQuickDrawer: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleShutterSound: () -> Unit,
    onToggleLeicaFrame: () -> Unit,
    onCycleLeicaStyle: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(UltraColors.PureBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Flash
            TopIconButton(onClick = onCycleFlash) {
                FlashUltraIcon(flashMode = flashMode, size = 19.dp)
            }

            // 2. Aspect Ratio bare text (4:3 / 16:9 / FULL)
            val ratioInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .clickable(
                        interactionSource = ratioInteraction,
                        indication = null,
                        onClick = onCycleAspectRatio
                    )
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

            // 3. Center Xiaomi Ultra Chevron Circle (v)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1A1F))
                    .clickable(onClick = onToggleQuickDrawer),
                contentAlignment = Alignment.Center
            ) {
                ChevronDrawerIcon(expanded = isQuickDrawerOpen, size = 14.dp)
            }

            // 4. Settings Gear
            TopIconButton(onClick = onOpenSettings) {
                SettingsUltraIcon(size = 19.dp)
            }

            // 5. Iconic Xiaomi Leica Frame Stamp Badge
            TopIconButton(onClick = onToggleLeicaFrame) {
                LeicaStampUltraIcon(enabled = leicaFrameEnabled, size = 21.dp)
            }
        }

        AnimatedVisibility(
            visible = isQuickDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D0D10))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickDrawerChip(
                    label = "Lưới",
                    active = showGridAndLevel,
                    onClick = onToggleGrid
                )
                QuickDrawerChip(
                    label = if (shutterSoundEnabled) "Âm chụp: Bật" else "Âm chụp: Tắt",
                    active = shutterSoundEnabled,
                    onClick = onToggleShutterSound
                )
                QuickDrawerChip(
                    label = if (leicaFrameStyle == LeicaFrameStyle.LIGHT) "Khung: Trắng" else "Khung: Đen",
                    active = leicaFrameEnabled,
                    onClick = onCycleLeicaStyle
                )
            }
        }
    }
}

@Composable
private fun QuickDrawerChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Color(0xFF202026) else Color(0xFF141418))
            .border(
                0.7.dp,
                if (active) UltraColors.LeicaAmber.copy(alpha = 0.75f) else UltraColors.Hairline,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (active) UltraColors.LeicaAmber else UltraColors.TextSecondary
        )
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

package com.leicamod.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leicamod.camera.data.model.AspectRatioMode
import com.leicamod.camera.data.model.CameraTelemetryPreview
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ViewfinderFrame(
    aspectRatio: AspectRatioMode,
    showGridAndLevel: Boolean,
    leicaFrameEnabled: Boolean,
    telemetry: CameraTelemetryPreview,
    rollDegrees: Float = 0f,
    focusTapOffset: Offset? = null,
    modifier: Modifier = Modifier,
    previewContent: @Composable BoxScope.() -> Unit = { ViewfinderPlaceholderContent() }
) {
    val ratioModifier = when (aspectRatio) {
        AspectRatioMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(3f / 4f)
        AspectRatioMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(9f / 16f)
        AspectRatioMode.FULL -> Modifier.fillMaxSize()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = ratioModifier
                .animateContentSize()
                .clip(RoundedCornerShape(if (aspectRatio == AspectRatioMode.FULL) 0.dp else 4.dp))
                .background(UltraColors.DeepObsidian)
        ) {
            previewContent()

            if (showGridAndLevel) {
                RuleOfThirdsAndLevelOverlay(
                    rollDegrees = rollDegrees,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Focus reticle when user taps viewfinder
            AnimatedVisibility(
                visible = focusTapOffset != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                focusTapOffset?.let { pos ->
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pos.x - 32.dp.toPx()).roundToInt(),
                                    (pos.y - 32.dp.toPx()).roundToInt()
                                )
                            }
                            .size(64.dp)
                            .border(1.5.dp, UltraColors.LeicaAmber, RoundedCornerShape(4.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(6.dp)
                                .background(UltraColors.LeicaRed, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            // Telemetry badge matching Xiaomi Leica HUD
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(UltraColors.SurfaceTranslucent)
                    .border(0.5.dp, UltraColors.Hairline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leicaFrameEnabled) {
                    Canvas(modifier = Modifier.size(6.dp)) {
                        drawCircle(
                            color = UltraColors.LeicaRed,
                            radius = 3.dp.toPx()
                        )
                    }
                }
                Text(
                    text = "${telemetry.focalMm}mm  ${telemetry.aperture}  ${telemetry.shutter}  ISO ${telemetry.iso}",
                    style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(
                        fontSize = 10.5.sp
                    ),
                    color = UltraColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ViewfinderPlaceholderContent() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E0E12),
                        Color(0xFF15151B),
                        Color(0xFF0A0A0D)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "LEICA OPTICS · VARIO-SUMMILUX",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = UltraColors.TextMuted
            )
            Text(
                text = "Đang khởi tạo luồng Camera...",
                style = MaterialTheme.typography.bodyMedium,
                color = UltraColors.TextSecondary
            )
        }
    }
}

@Composable
private fun RuleOfThirdsAndLevelOverlay(
    rollDegrees: Float,
    modifier: Modifier = Modifier
) {
    val animatedAngle by animateFloatAsState(
        targetValue = rollDegrees.coerceIn(-45f, 45f),
        label = "horizonAngle"
    )
    val isLevel = abs(animatedAngle) < 1.2f

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val lineColor = Color.White.copy(alpha = 0.18f)
            val stroke = 0.75.dp.toPx()

            drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
            drawLine(lineColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), stroke)
            drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
            drawLine(lineColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), stroke)

            val cx = w / 2f
            val cy = h / 2f
            val refColor = Color.White.copy(alpha = 0.35f)
            drawLine(refColor, Offset(cx - 34.dp.toPx(), cy), Offset(cx - 14.dp.toPx(), cy), 1.dp.toPx())
            drawLine(refColor, Offset(cx + 14.dp.toPx(), cy), Offset(cx + 34.dp.toPx(), cy), 1.dp.toPx())

            val levelColor = if (isLevel) UltraColors.LeicaAmber else Color.White.copy(alpha = 0.8f)
            rotate(degrees = -animatedAngle, pivot = Offset(cx, cy)) {
                drawLine(levelColor, Offset(cx - 24.dp.toPx(), cy), Offset(cx + 24.dp.toPx(), cy), 1.5.dp.toPx())
            }
            drawCircle(
                color = if (isLevel) UltraColors.LeicaAmber else UltraColors.LeicaRed.copy(alpha = 0.8f),
                radius = 2.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

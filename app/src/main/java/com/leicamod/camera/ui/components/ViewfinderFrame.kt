package com.leicamod.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
    showTelemetryOverlay: Boolean,
    telemetry: CameraTelemetryPreview,
    activeLutBadge: String? = null,
    rollDegrees: Float = 0f,
    focusTapOffset: Offset? = null,
    shutterFlashTick: Int = 0,
    bottomOverlayContent: @Composable BoxScope.() -> Unit = {},
    modifier: Modifier = Modifier,
    previewContent: @Composable BoxScope.() -> Unit = { ViewfinderPlaceholderContent() }
) {
    val ratioModifier = when (aspectRatio) {
        AspectRatioMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(3f / 4f)
        AspectRatioMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(9f / 16f)
        AspectRatioMode.FULL -> Modifier.fillMaxSize()
    }

    val shutterAlpha = remember { Animatable(0f) }
    LaunchedEffect(shutterFlashTick) {
        if (shutterFlashTick > 0) {
            shutterAlpha.snapTo(0.88f)
            shutterAlpha.animateTo(0f, animationSpec = tween(durationMillis = 150))
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = ratioModifier
                .animateContentSize()
                .clip(RoundedCornerShape(0.dp))
                .background(UltraColors.DeepObsidian)
        ) {
            previewContent()

            if (shutterAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = shutterAlpha.value))
                        .border(1.5.dp, Color.White.copy(alpha = shutterAlpha.value * 0.65f))
                )
            }

            if (showGridAndLevel) {
                RuleOfThirdsAndLevelOverlay(
                    rollDegrees = rollDegrees,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Minimal tap-to-focus reticle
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
                                    (pos.x - 28.dp.toPx()).roundToInt(),
                                    (pos.y - 28.dp.toPx()).roundToInt()
                                )
                            }
                            .size(56.dp)
                            .border(1.25.dp, UltraColors.LeicaAmber, RoundedCornerShape(2.dp))
                    )
                }
            }

            // Whisper-clean telemetry / active LUT label (no boxed pill clutter)
            if (showTelemetryOverlay) {
                val labelText = buildString {
                    append("${telemetry.focalMm}mm  ${telemetry.aperture}  ${telemetry.shutter}  ISO ${telemetry.iso}")
                    if (!activeLutBadge.isNullOrBlank()) {
                        append("  ·  $activeLutBadge")
                    }
                }
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(
                        fontSize = 10.5.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 1f),
                            blurRadius = 4f
                        )
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            bottomOverlayContent()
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
            val lineColor = Color.White.copy(alpha = 0.13f)
            val stroke = 0.55.dp.toPx()

            drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
            drawLine(lineColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), stroke)
            drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
            drawLine(lineColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), stroke)

            val cx = w / 2f
            val cy = h / 2f
            val refColor = Color.White.copy(alpha = 0.25f)
            drawLine(refColor, Offset(cx - 28.dp.toPx(), cy), Offset(cx - 12.dp.toPx(), cy), 0.9.dp.toPx())
            drawLine(refColor, Offset(cx + 12.dp.toPx(), cy), Offset(cx + 28.dp.toPx(), cy), 0.9.dp.toPx())

            val levelColor = if (isLevel) UltraColors.LeicaAmber.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.65f)
            rotate(degrees = -animatedAngle, pivot = Offset(cx, cy)) {
                drawLine(levelColor, Offset(cx - 18.dp.toPx(), cy), Offset(cx + 18.dp.toPx(), cy), 1.1.dp.toPx())
            }
        }
    }
}

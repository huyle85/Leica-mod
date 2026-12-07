package com.leicamod.camera.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leicamod.camera.data.model.FlashMode
import com.leicamod.camera.ui.theme.UltraColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FlashUltraIcon(
    flashMode: FlashMode,
    modifier: Modifier = Modifier,
    size: Dp = 19.dp
) {
    val tint = when (flashMode) {
        FlashMode.OFF -> UltraColors.TextSecondary
        FlashMode.AUTO -> UltraColors.TextPrimary
        FlashMode.ON -> UltraColors.LeicaAmber
        FlashMode.TORCH -> UltraColors.LeicaRed
    }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.068f

        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.10f)
            lineTo(w * 0.24f, h * 0.55f)
            lineTo(w * 0.50f, h * 0.55f)
            lineTo(w * 0.42f, h * 0.90f)
            lineTo(w * 0.76f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.44f)
            close()
        }
        drawPath(
            path = bolt,
            color = tint,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        if (flashMode == FlashMode.OFF) {
            drawLine(
                color = tint,
                start = Offset(w * 0.18f, h * 0.18f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        } else if (flashMode == FlashMode.AUTO) {
            val ax = w * 0.78f
            val ay = h * 0.84f
            val aw = w * 0.13f
            val ah = h * 0.22f
            drawLine(tint, Offset(ax - aw, ay), Offset(ax, ay - ah), strokeWidth * 0.85f, StrokeCap.Round)
            drawLine(tint, Offset(ax, ay - ah), Offset(ax + aw, ay), strokeWidth * 0.85f, StrokeCap.Round)
            drawLine(tint, Offset(ax - aw * 0.55f, ay - ah * 0.35f), Offset(ax + aw * 0.55f, ay - ah * 0.35f), strokeWidth * 0.85f, StrokeCap.Round)
        } else if (flashMode == FlashMode.TORCH) {
            drawCircle(
                color = UltraColors.LeicaRed,
                radius = w * 0.08f,
                center = Offset(w * 0.82f, h * 0.20f)
            )
        }
    }
}

@Composable
fun ChevronDrawerIcon(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = UltraColors.TextPrimary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.12f
        val path = Path().apply {
            if (expanded) {
                moveTo(w * 0.22f, h * 0.65f)
                lineTo(w * 0.50f, h * 0.35f)
                lineTo(w * 0.78f, h * 0.65f)
            } else {
                moveTo(w * 0.22f, h * 0.38f)
                lineTo(w * 0.50f, h * 0.68f)
                lineTo(w * 0.78f, h * 0.38f)
            }
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun GridLevelUltraIcon(
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 19.dp
) {
    val tint = if (active) UltraColors.TextPrimary else UltraColors.TextSecondary
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.068f
        val pad = w * 0.16f
        val third1 = pad + (w - 2 * pad) * 0.34f
        val third2 = pad + (w - 2 * pad) * 0.66f

        drawLine(tint, Offset(third1, pad), Offset(third1, h - pad), stroke, StrokeCap.Round)
        drawLine(tint, Offset(third2, pad), Offset(third2, h - pad), stroke, StrokeCap.Round)
        drawLine(tint, Offset(pad, third1), Offset(w - pad, third1), stroke, StrokeCap.Round)
        drawLine(tint, Offset(pad, third2), Offset(w - pad, third2), stroke, StrokeCap.Round)

        if (active) {
            drawCircle(
                color = UltraColors.LeicaAmber,
                radius = w * 0.07f,
                center = Offset(w * 0.85f, h * 0.16f)
            )
        }
    }
}

@Composable
fun SettingsUltraIcon(
    modifier: Modifier = Modifier,
    size: Dp = 19.dp,
    tint: Color = UltraColors.TextPrimary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = w * 0.068f

        drawCircle(
            color = tint,
            radius = w * 0.19f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = tint,
            radius = w * 0.33f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke * 0.85f)
        )
        for (i in 0 until 6) {
            val angle = i * PI / 3.0
            val sx = cx + cos(angle).toFloat() * (w * 0.33f)
            val sy = cy + sin(angle).toFloat() * (w * 0.33f)
            val ex = cx + cos(angle).toFloat() * (w * 0.44f)
            val ey = cy + sin(angle).toFloat() * (w * 0.44f)
            drawLine(tint, Offset(sx, sy), Offset(ex, ey), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun FlipCameraUltraIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = UltraColors.TextPrimary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.068f

        drawArc(
            color = tint,
            startAngle = 210f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = 30f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(tint, Offset(w * 0.78f, h * 0.28f), Offset(w * 0.83f, h * 0.16f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.28f), Offset(w * 0.66f, h * 0.26f), stroke, StrokeCap.Round)

        drawLine(tint, Offset(w * 0.22f, h * 0.72f), Offset(w * 0.17f, h * 0.84f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.22f, h * 0.72f), Offset(w * 0.34f, h * 0.74f), stroke, StrokeCap.Round)

        drawCircle(
            color = tint,
            radius = w * 0.075f,
            center = Offset(w * 0.5f, h * 0.5f)
        )
    }
}

@Composable
fun LeicaStampUltraIcon(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 21.dp
) {
    val border = if (enabled) UltraColors.TextPrimary else UltraColors.TextMuted
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.068f
        drawRoundRect(
            color = border,
            topLeft = Offset(w * 0.14f, h * 0.12f),
            size = Size(w * 0.72f, h * 0.76f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = stroke)
        )
        // Bottom white bar representing the Leica watermark plate
        drawRect(
            color = border,
            topLeft = Offset(w * 0.15f, h * 0.66f),
            size = Size(w * 0.70f, h * 0.21f)
        )
        if (enabled) {
            drawCircle(
                color = UltraColors.LeicaRed,
                radius = w * 0.07f,
                center = Offset(w * 0.73f, h * 0.765f)
            )
        }
    }
}

@Composable
fun LutUltraIcon(
    isPanelOpen: Boolean,
    hasActiveLut: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 19.dp
) {
    val tint = when {
        isPanelOpen -> UltraColors.LeicaAmber
        hasActiveLut -> UltraColors.LeicaAmber
        else -> UltraColors.TextPrimary
    }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.068f
        val r = w * 0.21f

        drawCircle(
            color = tint,
            radius = r,
            center = Offset(w * 0.50f, h * 0.34f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = tint,
            radius = r,
            center = Offset(w * 0.36f, h * 0.62f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = tint,
            radius = r,
            center = Offset(w * 0.64f, h * 0.62f),
            style = Stroke(width = stroke)
        )
        if (hasActiveLut || isPanelOpen) {
            drawCircle(
                color = UltraColors.LeicaAmber,
                radius = w * 0.075f,
                center = Offset(w * 0.85f, h * 0.16f)
            )
        }
    }
}

@Composable
fun ResetCircularUltraIcon(
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    val tint = if (active) UltraColors.LeicaAmber else UltraColors.TextSecondary
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        drawArc(
            color = tint,
            startAngle = -55f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Arrowhead at top-left
        drawLine(tint, Offset(w * 0.25f, h * 0.22f), Offset(w * 0.22f, h * 0.42f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.25f, h * 0.22f), Offset(w * 0.44f, h * 0.27f), stroke, StrokeCap.Round)
    }
}

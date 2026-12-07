package com.leicamod.camera.frame

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.leicamod.camera.R
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.LeicaFrameSettings
import com.leicamod.camera.data.model.LeicaFrameStyle
import com.leicamod.camera.data.model.LutCatalog
import com.leicamod.camera.exif.CapturedExifMetadata
import kotlin.math.min
import kotlin.math.roundToInt

data class LeicaFrameSpec(
    val borderMarginPx: Int,
    val footerHeightPx: Int,
    val outputWidthPx: Int,
    val outputHeightPx: Int
)

object LeicaFrameRenderer {

    private const val TABULAR_NUMS = "tnum"

    fun computeLayoutSpec(
        imageWidth: Int,
        imageHeight: Int
    ): LeicaFrameSpec {
        val baseDim = min(imageWidth, imageHeight).coerceAtLeast(320)
        val borderMargin = (baseDim * 0.022f).roundToInt().coerceAtLeast(10)
        val footerHeight = (baseDim * 0.145f).roundToInt().coerceAtLeast(92)
        return LeicaFrameSpec(
            borderMarginPx = borderMargin,
            footerHeightPx = footerHeight,
            outputWidthPx = imageWidth + borderMargin * 2,
            outputHeightPx = imageHeight + borderMargin + footerHeight
        )
    }

    fun buildLeftSubtitle(
        settings: LeicaFrameSettings,
        metadata: CapturedExifMetadata,
        mode: CameraMode,
        colorState: ColorAdjustmentState
    ): String {
        val parts = mutableListOf<String>()
        if (settings.showTimestampInSubtitle) {
            parts += metadata.timestampDisplay
        }
        if (settings.showLutInSubtitle) {
            val styleTag = when {
                colorState.lutId != LutCatalog.ORIGINAL.id && mode == CameraMode.PRO ->
                    "PRO · ${colorState.lutName}"
                colorState.lutId != LutCatalog.ORIGINAL.id -> colorState.lutName
                mode == CameraMode.PRO -> "PRO MANUAL"
                else -> "LEICA AUTHENTIC"
            }
            parts += styleTag
        }
        return parts.joinToString("   ·   ")
    }

    fun render(
        context: Context,
        source: Bitmap,
        metadata: CapturedExifMetadata,
        settings: LeicaFrameSettings,
        mode: CameraMode,
        colorState: ColorAdjustmentState
    ): Bitmap {
        if (!settings.enabled) return source

        val boldTypeface = ResourcesCompat.getFont(context, R.font.inter_bold) ?: Typeface.DEFAULT_BOLD
        val mediumTypeface = ResourcesCompat.getFont(context, R.font.inter_medium) ?: Typeface.DEFAULT
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_leica_logo)
        }.getOrNull()

        return try {
            renderWithTypefaces(
                source = source,
                metadata = metadata,
                settings = settings,
                mode = mode,
                colorState = colorState,
                boldTypeface = boldTypeface,
                mediumTypeface = mediumTypeface,
                logoBitmap = logoBitmap
            )
        } finally {
            logoBitmap?.recycle()
        }
    }

    fun renderWithTypefaces(
        source: Bitmap,
        metadata: CapturedExifMetadata,
        settings: LeicaFrameSettings,
        mode: CameraMode,
        colorState: ColorAdjustmentState,
        boldTypeface: Typeface,
        mediumTypeface: Typeface,
        logoBitmap: Bitmap? = null
    ): Bitmap {
        if (!settings.enabled) return source

        val spec = computeLayoutSpec(source.width, source.height)
        val output = Bitmap.createBitmap(spec.outputWidthPx, spec.outputHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val isLight = settings.style == LeicaFrameStyle.LIGHT
        val frameBgColor = if (isLight) Color.WHITE else Color.rgb(13, 13, 16)
        val primaryTextColor = if (isLight) Color.rgb(17, 17, 20) else Color.rgb(245, 245, 247)
        val secondaryTextColor = if (isLight) Color.rgb(112, 112, 122) else Color.rgb(154, 154, 166)
        val dividerColor = if (isLight) Color.argb(44, 0, 0, 0) else Color.argb(56, 255, 255, 255)
        val photoOutlineColor = if (isLight) Color.argb(26, 0, 0, 0) else Color.argb(38, 255, 255, 255)

        // Frame background
        canvas.drawColor(frameBgColor)

        // Draw photo inside clean matte top/left/right margins
        val photoLeft = spec.borderMarginPx
        val photoTop = spec.borderMarginPx
        val photoDst = Rect(photoLeft, photoTop, photoLeft + source.width, photoTop + source.height)
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(source, null, photoDst, bitmapPaint)

        // Hairline frame around image edge
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (spec.borderMarginPx * 0.08f).coerceAtLeast(1f)
            color = photoOutlineColor
        }
        canvas.drawRect(
            photoLeft.toFloat(),
            photoTop.toFloat(),
            (photoLeft + source.width).toFloat(),
            (photoTop + source.height).toFloat(),
            outlinePaint
        )

        // Footer coordinates
        val footerTop = (photoTop + source.height).toFloat()
        val footerCenterY = footerTop + spec.footerHeightPx * 0.50f
        val horizontalPad = (spec.borderMarginPx * 1.45f).coerceAtLeast(20f)
        val leftX = horizontalPad
        val rightX = spec.outputWidthPx - horizontalPad

        val baseDim = min(source.width, source.height).toFloat()
        var titleSize = (baseDim * 0.0255f).coerceAtLeast(16f)
        var subtitleSize = (baseDim * 0.0175f).coerceAtLeast(11.5f)
        var specsSize = (baseDim * 0.0235f).coerceAtLeast(15f)
        var evLineSize = (baseDim * 0.0170f).coerceAtLeast(11f)

        val leftTitle = settings.deviceTitle.ifBlank { "LEICA MOD · XIAOMI ULTRA VIBE" }
        val leftSubtitle = buildLeftSubtitle(settings, metadata, mode, colorState)
        val rightPrimary = metadata.primarySpecsLine()
        val rightSecondary = "${metadata.evDisplay}   •   LEICA OPTICS"

        val leftTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = primaryTextColor
            typeface = boldTypeface
            textSize = titleSize
            fontFeatureSettings = TABULAR_NUMS
            letterSpacing = 0.04f
        }
        val leftSubPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = secondaryTextColor
            typeface = mediumTypeface
            textSize = subtitleSize
            fontFeatureSettings = TABULAR_NUMS
            letterSpacing = 0.02f
        }
        val rightPrimaryPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = primaryTextColor
            typeface = boldTypeface
            textSize = specsSize
            fontFeatureSettings = TABULAR_NUMS
            textAlign = Paint.Align.RIGHT
        }
        val rightSecondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = secondaryTextColor
            typeface = mediumTypeface
            textSize = evLineSize
            fontFeatureSettings = TABULAR_NUMS
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.03f
        }

        // Ensure left block + badge + right block never overlap even on narrow 16:9 portrait crops
        val redDotRadius = (spec.footerHeightPx * 0.165f).coerceAtLeast(10f)
        val badgeWidth = redDotRadius * 2.8f + (spec.borderMarginPx * 0.9f)
        val availableTextWidth = (rightX - leftX - badgeWidth).coerceAtLeast(100f)
        val maxLeftW = maxOf(
            leftTitlePaint.measureText(leftTitle),
            if (leftSubtitle.isNotEmpty()) leftSubPaint.measureText(leftSubtitle) else 0f
        )
        val maxRightW = maxOf(
            rightPrimaryPaint.measureText(rightPrimary),
            rightSecondaryPaint.measureText(rightSecondary)
        )
        val totalMeasured = maxLeftW + maxRightW
        if (totalMeasured > availableTextWidth) {
            val scale = (availableTextWidth / totalMeasured).coerceIn(0.45f, 1f)
            titleSize *= scale
            subtitleSize *= scale
            specsSize *= scale
            evLineSize *= scale
            leftTitlePaint.textSize = titleSize
            leftSubPaint.textSize = subtitleSize
            rightPrimaryPaint.textSize = specsSize
            rightSecondaryPaint.textSize = evLineSize
        }

        // Draw Left Block
        if (leftSubtitle.isNotEmpty()) {
            val lineGap = titleSize * 0.42f
            canvas.drawText(leftTitle, leftX, footerCenterY - lineGap * 0.45f, leftTitlePaint)
            canvas.drawText(leftSubtitle, leftX, footerCenterY + subtitleSize + lineGap * 0.45f, leftSubPaint)
        } else {
            val bounds = Rect()
            leftTitlePaint.getTextBounds(leftTitle, 0, leftTitle.length, bounds)
            canvas.drawText(leftTitle, leftX, footerCenterY - bounds.exactCenterY(), leftTitlePaint)
        }

        // Draw Right Block
        val rightGap = specsSize * 0.42f
        canvas.drawText(rightPrimary, rightX, footerCenterY - rightGap * 0.45f, rightPrimaryPaint)
        canvas.drawText(rightSecondary, rightX, footerCenterY + evLineSize + rightGap * 0.45f, rightSecondaryPaint)

        // Draw Leica Red Dot & vertical divider directly to the left of the right EXIF block
        val rightMeasuredFinal = maxOf(
            rightPrimaryPaint.measureText(rightPrimary),
            rightSecondaryPaint.measureText(rightSecondary)
        )
        val badgeGap = (spec.borderMarginPx * 0.85f).coerceAtLeast(12f)
        val dividerX = rightX - rightMeasuredFinal - badgeGap
        val dividerHalfH = spec.footerHeightPx * 0.25f

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerColor
            strokeWidth = (spec.borderMarginPx * 0.07f).coerceAtLeast(1.5f)
        }
        canvas.drawLine(
            dividerX,
            footerCenterY - dividerHalfH,
            dividerX,
            footerCenterY + dividerHalfH,
            dividerPaint
        )

        val dotCenterX = dividerX - badgeGap * 0.85f - redDotRadius
        if (logoBitmap != null) {
            val logoDst = RectF(
                dotCenterX - redDotRadius,
                footerCenterY - redDotRadius,
                dotCenterX + redDotRadius,
                footerCenterY + redDotRadius
            )
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(logoBitmap, null, logoDst, logoPaint)
        } else {
            val redDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(229, 57, 53)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(dotCenterX, footerCenterY, redDotRadius, redDotPaint)

            val dotTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = boldTypeface
                textSize = redDotRadius * 0.54f
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.05f
            }
            val dotBounds = Rect()
            dotTextPaint.getTextBounds("LEICA", 0, 5, dotBounds)
            canvas.drawText("LEICA", dotCenterX, footerCenterY - dotBounds.exactCenterY(), dotTextPaint)
        }

        return output
    }
}

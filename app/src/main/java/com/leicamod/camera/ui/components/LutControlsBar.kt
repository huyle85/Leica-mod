package com.leicamod.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.ColorTuneParam
import com.leicamod.camera.data.model.LutCatalog
import com.leicamod.camera.data.model.LutPreset
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers
import kotlin.math.roundToInt

@Composable
fun LutControlsBar(
    colorState: ColorAdjustmentState,
    onSelectLut: (LutPreset) -> Unit,
    onToggleFineTune: () -> Unit,
    onSelectTuneParam: (ColorTuneParam) -> Unit,
    onUpdateTuneValue: (ColorTuneParam, Float) -> Unit,
    onResetFineTune: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(UltraColors.DeepObsidian.copy(alpha = 0.94f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Single active fine-tune slider panel (compact, unobstructed viewfinder)
        AnimatedVisibility(
            visible = colorState.showFineTunePanel,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SingleColorTuneSliderPanel(
                colorState = colorState,
                onSelectParam = onSelectTuneParam,
                onUpdateValue = onUpdateTuneValue,
                onReset = onResetFineTune
            )
        }

        // Preset strip + "Tinh chỉnh" toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LutCatalog.presets.forEach { preset ->
                    val isSelected = preset.id == colorState.lutId
                    LutPresetChip(
                        preset = preset,
                        isSelected = isSelected,
                        intensityPercent = (colorState.lutIntensity * 100f).roundToInt(),
                        onClick = { onSelectLut(preset) }
                    )
                }
            }

            // Fine-tune toggle button
            val tuneActive = colorState.showFineTunePanel || colorState.hasFineTuneAdjustments
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (colorState.showFineTunePanel) UltraColors.LeicaCrimson.copy(alpha = 0.25f)
                        else UltraColors.SurfaceDark
                    )
                    .border(
                        0.85.dp,
                        if (tuneActive) UltraColors.LeicaRed else UltraColors.Hairline,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onToggleFineTune)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tinh chỉnh",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = if (tuneActive) UltraColors.TextPrimary else UltraColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun LutPresetChip(
    preset: LutPreset,
    isSelected: Boolean,
    intensityPercent: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) UltraColors.SurfaceDark else UltraColors.PureBlack)
            .border(
                width = if (isSelected) 1.dp else 0.7.dp,
                color = if (isSelected) UltraColors.LeicaRed else UltraColors.Hairline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(preset.swatchColorHex))
        )
        Text(
            text = preset.name,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isSelected) UltraColors.TextPrimary else UltraColors.TextSecondary
        )
        if (isSelected && preset.id != LutCatalog.ORIGINAL.id) {
            Text(
                text = "${intensityPercent}%",
                style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(fontSize = 10.sp),
                color = UltraColors.LeicaAmber
            )
        }
    }
}

@Composable
private fun SingleColorTuneSliderPanel(
    colorState: ColorAdjustmentState,
    onSelectParam: (ColorTuneParam) -> Unit,
    onUpdateValue: (ColorTuneParam, Float) -> Unit,
    onReset: () -> Unit
) {
    val active = colorState.activeTuneParam
    val currentVal = when (active) {
        ColorTuneParam.INTENSITY -> colorState.lutIntensity
        ColorTuneParam.EXPOSURE -> colorState.exposure
        ColorTuneParam.CONTRAST -> colorState.contrast
        ColorTuneParam.HIGHLIGHTS -> colorState.highlights
        ColorTuneParam.SHADOWS -> colorState.shadows
        ColorTuneParam.WARMTH -> colorState.warmth
        ColorTuneParam.SATURATION -> colorState.saturation
    }
    val valueRange = if (active == ColorTuneParam.INTENSITY) 0f..1f else -1f..1f
    val valueText = if (active == ColorTuneParam.INTENSITY) {
        "${(currentVal * 100f).roundToInt()}%"
    } else {
        val pct = (currentVal * 100f).roundToInt()
        if (pct > 0) "+$pct" else "$pct"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(UltraColors.SurfaceTranslucent)
            .border(0.6.dp, UltraColors.Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = active.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = UltraColors.TextSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                    color = UltraColors.LeicaAmber
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = UltraColors.TextPrimary
                    )
                }
            }
        }

        Slider(
            value = currentVal.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { onUpdateValue(active, it) },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = UltraColors.LeicaRed,
                activeTrackColor = UltraColors.LeicaRed,
                inactiveTrackColor = Color.White.copy(alpha = 0.20f)
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ColorTuneParam.entries.forEach { param ->
                val isParamSelected = param == active
                val isChanged = when (param) {
                    ColorTuneParam.INTENSITY -> kotlin.math.abs(colorState.lutIntensity - 0.85f) > 0.01f
                    ColorTuneParam.EXPOSURE -> kotlin.math.abs(colorState.exposure) > 0.01f
                    ColorTuneParam.CONTRAST -> kotlin.math.abs(colorState.contrast) > 0.01f
                    ColorTuneParam.HIGHLIGHTS -> kotlin.math.abs(colorState.highlights) > 0.01f
                    ColorTuneParam.SHADOWS -> kotlin.math.abs(colorState.shadows) > 0.01f
                    ColorTuneParam.WARMTH -> kotlin.math.abs(colorState.warmth) > 0.01f
                    ColorTuneParam.SATURATION -> kotlin.math.abs(colorState.saturation) > 0.01f
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isParamSelected) UltraColors.LeicaCrimson.copy(alpha = 0.25f) else UltraColors.PureBlack)
                        .border(
                            0.7.dp,
                            when {
                                isParamSelected -> UltraColors.LeicaRed
                                isChanged -> UltraColors.LeicaAmber.copy(alpha = 0.7f)
                                else -> UltraColors.Hairline
                            },
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectParam(param) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = param.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (isParamSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isParamSelected) UltraColors.TextPrimary else UltraColors.TextSecondary
                    )
                }
            }
        }
    }
}

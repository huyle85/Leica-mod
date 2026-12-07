package com.leicamod.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.remember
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
            .background(UltraColors.PureBlack)
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LutCatalog.presets.forEach { preset ->
                    val isSelected = preset.id == colorState.lutId
                    LutPresetMinimalItem(
                        preset = preset,
                        isSelected = isSelected,
                        intensityPercent = (colorState.lutIntensity * 100f).roundToInt(),
                        onClick = { onSelectLut(preset) }
                    )
                }
            }

            val tuneActive = colorState.showFineTunePanel || colorState.hasFineTuneAdjustments
            Text(
                text = "Tinh chỉnh",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                color = if (tuneActive) UltraColors.LeicaRed else UltraColors.TextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (colorState.showFineTunePanel) UltraColors.LeicaCrimson.copy(alpha = 0.22f)
                        else Color(0xFF141418)
                    )
                    .clickable(onClick = onToggleFineTune)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun LutPresetMinimalItem(
    preset: LutPreset,
    isSelected: Boolean,
    intensityPercent: Int,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(preset.swatchColorHex))
            )
            Text(
                text = if (isSelected && preset.id != LutCatalog.ORIGINAL.id) {
                    "${preset.name} ${intensityPercent}%"
                } else {
                    preset.name
                },
                style = MaterialTheme.typography.labelMedium.withTabularNumbers().copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isSelected) UltraColors.TextPrimary else UltraColors.TextMuted
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(1.5.dp)
                .background(
                    if (isSelected) UltraColors.LeicaRed else Color.Transparent,
                    RoundedCornerShape(1.dp)
                )
        )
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
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF101014))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = active.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = UltraColors.TextSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(fontWeight = FontWeight.SemiBold),
                    color = UltraColors.LeicaAmber
                )
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = UltraColors.TextPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Slider(
            value = currentVal.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { onUpdateValue(active, it) },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = UltraColors.TextPrimary,
                activeTrackColor = UltraColors.LeicaRed,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                Text(
                    text = param.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = if (isParamSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        isParamSelected -> UltraColors.LeicaRed
                        isChanged -> UltraColors.LeicaAmber
                        else -> UltraColors.TextMuted
                    },
                    modifier = Modifier
                        .clickable { onSelectParam(param) }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}

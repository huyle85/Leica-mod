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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.leicamod.camera.camera.CameraHardwareSpecs
import com.leicamod.camera.data.model.CameraFormatters
import com.leicamod.camera.data.model.CameraHardwareCapabilities
import com.leicamod.camera.data.model.ProCameraSettings
import com.leicamod.camera.data.model.ProParamType
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers
import kotlin.math.roundToInt

@Composable
fun ProControlsBar(
    proSettings: ProCameraSettings,
    capabilities: CameraHardwareCapabilities,
    liveIso: Int,
    liveShutterNs: Long,
    onSelectParam: (ProParamType?) -> Unit,
    onUpdateEv: (Float) -> Unit,
    onUpdateIso: (Int?) -> Unit,
    onUpdateShutter: (Long?) -> Unit,
    onUpdateWb: (Int?) -> Unit,
    onUpdateFocus: (Float?) -> Unit,
    onResetParam: (ProParamType) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeParam = proSettings.activeParam
    val isoStops = CameraHardwareSpecs.clampIsoStops(capabilities)
    val shutterStops = CameraHardwareSpecs.clampShutterStops(capabilities)
    val evRange = CameraHardwareSpecs.evStopsRange(capabilities)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(UltraColors.PureBlack)
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        AnimatedVisibility(
            visible = activeParam != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            activeParam?.let { param ->
                ProActiveSliderPanel(
                    param = param,
                    proSettings = proSettings,
                    isoStops = isoStops,
                    shutterStops = shutterStops,
                    evRange = evRange,
                    liveIso = liveIso,
                    liveShutterNs = liveShutterNs,
                    onUpdateEv = onUpdateEv,
                    onUpdateIso = onUpdateIso,
                    onUpdateShutter = onUpdateShutter,
                    onUpdateWb = onUpdateWb,
                    onUpdateFocus = onUpdateFocus,
                    onAutoReset = { onResetParam(param) }
                )
            }
        }

        // Exact Xiaomi Ultra Pro Strip: [Reset ↺] [EV] [S Ⓐ] [ISO Ⓐ] [WB Ⓐ] [F]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(enabled = proSettings.isAnyManual, onClick = onResetAll),
                contentAlignment = Alignment.Center
            ) {
                ResetCircularUltraIcon(active = proSettings.isAnyManual, size = 18.dp)
            }

            ProParamType.entries.forEach { param ->
                val isSelected = param == activeParam
                val isAuto = when (param) {
                    ProParamType.EV -> kotlin.math.abs(proSettings.evStops) <= 0.05f
                    ProParamType.ISO -> proSettings.isoOverride == null
                    ProParamType.SHUTTER -> proSettings.shutterNsOverride == null
                    ProParamType.WB -> proSettings.wbKelvin == null
                    ProParamType.FOCUS -> proSettings.focusNormalized == null
                }
                val showAutoBadge = isAuto && (param == ProParamType.SHUTTER || param == ProParamType.ISO || param == ProParamType.WB)
                val valueLabel = when (param) {
                    ProParamType.EV -> {
                        val v = CameraFormatters.formatEv(proSettings.evStops).removeSuffix(" EV")
                        if (v == "+0.0") "0" else v
                    }
                    ProParamType.ISO -> "${proSettings.isoOverride ?: liveIso}"
                    ProParamType.SHUTTER -> CameraFormatters.formatShutter(proSettings.shutterNsOverride ?: liveShutterNs).removeSuffix("s")
                    ProParamType.WB -> proSettings.wbKelvin?.let { "${it}K" } ?: "5200K"
                    ProParamType.FOCUS -> proSettings.focusNormalized?.let {
                        when {
                            it < 0.15f -> "∞"
                            it > 0.85f -> "MACRO"
                            else -> "MF"
                        }
                    } ?: "AF"
                }

                ProParamXiaomiItem(
                    shortLabel = param.shortLabel,
                    valueLabel = valueLabel,
                    showAutoBadge = showAutoBadge,
                    isSelected = isSelected,
                    isManual = !isAuto,
                    onClick = { onSelectParam(if (isSelected) null else param) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProParamXiaomiItem(
    shortLabel: String,
    valueLabel: String,
    showAutoBadge: Boolean,
    isSelected: Boolean,
    isManual: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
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
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (isSelected) UltraColors.LeicaAmber else UltraColors.TextMuted
            )
            if (showAutoBadge) {
                Spacer(modifier = Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "A",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = UltraColors.PureBlack
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valueLabel,
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium.withTabularNumbers().copy(
                fontSize = 11.5.sp,
                fontWeight = if (isManual || isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = when {
                isSelected -> UltraColors.LeicaAmber
                isManual -> UltraColors.LeicaAmber
                else -> UltraColors.TextPrimary
            }
        )
    }
}

@Composable
private fun ProActiveSliderPanel(
    param: ProParamType,
    proSettings: ProCameraSettings,
    isoStops: List<Int>,
    shutterStops: List<Long>,
    evRange: ClosedFloatingPointRange<Float>,
    liveIso: Int,
    liveShutterNs: Long,
    onUpdateEv: (Float) -> Unit,
    onUpdateIso: (Int?) -> Unit,
    onUpdateShutter: (Long?) -> Unit,
    onUpdateWb: (Int?) -> Unit,
    onUpdateFocus: (Float?) -> Unit,
    onAutoReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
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
                text = param.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = UltraColors.TextSecondary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val readOut = when (param) {
                    ProParamType.EV -> CameraFormatters.formatEv(proSettings.evStops)
                    ProParamType.ISO -> "ISO ${proSettings.isoOverride ?: liveIso}"
                    ProParamType.SHUTTER -> CameraFormatters.formatShutter(proSettings.shutterNsOverride ?: liveShutterNs)
                    ProParamType.WB -> proSettings.wbKelvin?.let { "${it}K" } ?: "Auto WB"
                    ProParamType.FOCUS -> proSettings.focusNormalized?.let {
                        String.format(java.util.Locale.US, "MF %.0f%%", it * 100f)
                    } ?: "Auto Focus"
                }
                Text(
                    text = readOut,
                    style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(fontWeight = FontWeight.SemiBold),
                    color = UltraColors.LeicaAmber
                )
                Text(
                    text = "AUTO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = UltraColors.TextPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable(onClick = onAutoReset)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        when (param) {
            ProParamType.EV -> {
                Slider(
                    value = proSettings.evStops.coerceIn(evRange.start, evRange.endInclusive),
                    onValueChange = { raw ->
                        val snapped = (raw * 3f).roundToInt() / 3f
                        onUpdateEv(snapped)
                    },
                    valueRange = evRange,
                    colors = proSliderColors()
                )
            }
            ProParamType.ISO -> {
                val currentIdx = proSettings.isoOverride?.let { target ->
                    isoStops.indices.minByOrNull { kotlin.math.abs(isoStops[it] - target) }
                } ?: isoStops.indices.minByOrNull { kotlin.math.abs(isoStops[it] - liveIso) } ?: 0
                Slider(
                    value = currentIdx.toFloat(),
                    onValueChange = { pos ->
                        val idx = pos.roundToInt().coerceIn(0, isoStops.lastIndex)
                        onUpdateIso(isoStops[idx])
                    },
                    valueRange = 0f..isoStops.lastIndex.coerceAtLeast(1).toFloat(),
                    steps = (isoStops.size - 2).coerceAtLeast(0),
                    colors = proSliderColors()
                )
            }
            ProParamType.SHUTTER -> {
                val currentIdx = proSettings.shutterNsOverride?.let { target ->
                    shutterStops.indices.minByOrNull { kotlin.math.abs(shutterStops[it] - target) }
                } ?: shutterStops.indices.minByOrNull { kotlin.math.abs(shutterStops[it] - liveShutterNs) } ?: 0
                Slider(
                    value = currentIdx.toFloat(),
                    onValueChange = { pos ->
                        val idx = pos.roundToInt().coerceIn(0, shutterStops.lastIndex)
                        onUpdateShutter(shutterStops[idx])
                    },
                    valueRange = 0f..shutterStops.lastIndex.coerceAtLeast(1).toFloat(),
                    steps = (shutterStops.size - 2).coerceAtLeast(0),
                    colors = proSliderColors()
                )
            }
            ProParamType.WB -> {
                val currentKelvin = (proSettings.wbKelvin ?: 5200).toFloat()
                Slider(
                    value = currentKelvin.coerceIn(2600f, 7500f),
                    onValueChange = { k ->
                        val snapped = (k / 100f).roundToInt() * 100
                        onUpdateWb(snapped)
                    },
                    valueRange = 2600f..7500f,
                    colors = proSliderColors()
                )
            }
            ProParamType.FOCUS -> {
                val currentFocus = proSettings.focusNormalized ?: 0.2f
                Slider(
                    value = currentFocus.coerceIn(0f, 1f),
                    onValueChange = { onUpdateFocus(it) },
                    valueRange = 0f..1f,
                    colors = proSliderColors()
                )
            }
        }
    }
}

@Composable
private fun proSliderColors() = SliderDefaults.colors(
    thumbColor = UltraColors.TextPrimary,
    activeTrackColor = UltraColors.LeicaAmber,
    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
    activeTickColor = Color.White.copy(alpha = 0.4f),
    inactiveTickColor = Color.White.copy(alpha = 0.16f)
)

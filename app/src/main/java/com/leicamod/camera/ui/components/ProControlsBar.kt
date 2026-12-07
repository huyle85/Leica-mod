package com.leicamod.camera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
            .background(UltraColors.DeepObsidian.copy(alpha = 0.92f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProParamType.entries.forEach { param ->
                val isSelected = param == activeParam
                val isManual = when (param) {
                    ProParamType.EV -> kotlin.math.abs(proSettings.evStops) > 0.05f
                    ProParamType.ISO -> proSettings.isoOverride != null
                    ProParamType.SHUTTER -> proSettings.shutterNsOverride != null
                    ProParamType.WB -> proSettings.wbKelvin != null
                    ProParamType.FOCUS -> proSettings.focusNormalized != null
                }
                val valueLabel = when (param) {
                    ProParamType.EV -> CameraFormatters.formatEv(proSettings.evStops).removeSuffix(" EV")
                    ProParamType.ISO -> "${proSettings.isoOverride ?: liveIso}"
                    ProParamType.SHUTTER -> CameraFormatters.formatShutter(proSettings.shutterNsOverride ?: liveShutterNs)
                    ProParamType.WB -> proSettings.wbKelvin?.let { "${it}K" } ?: "AUTO"
                    ProParamType.FOCUS -> proSettings.focusNormalized?.let {
                        when {
                            it < 0.15f -> "∞"
                            it > 0.85f -> "MACRO"
                            else -> String.format(java.util.Locale.US, "%.2f", it)
                        }
                    } ?: "AF"
                }

                ProParamChip(
                    shortLabel = param.shortLabel,
                    valueLabel = valueLabel,
                    isSelected = isSelected,
                    isManual = isManual,
                    onClick = { onSelectParam(if (isSelected) null else param) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (proSettings.isAnyManual) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(UltraColors.LeicaCrimson.copy(alpha = 0.25f))
                        .border(0.75.dp, UltraColors.LeicaRed, RoundedCornerShape(10.dp))
                        .clickable(onClick = onResetAll)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RST",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = UltraColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ProParamChip(
    shortLabel: String,
    valueLabel: String,
    isSelected: Boolean,
    isManual: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isSelected -> UltraColors.LeicaRed
        isManual -> UltraColors.LeicaAmber.copy(alpha = 0.7f)
        else -> UltraColors.Hairline
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) UltraColors.SurfaceDark else UltraColors.PureBlack)
            .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (isManual || isSelected) UltraColors.LeicaAmber else UltraColors.TextMuted
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = valueLabel,
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium.withTabularNumbers().copy(
                fontSize = 11.sp,
                fontWeight = if (isManual) FontWeight.Bold else FontWeight.Medium
            ),
            color = UltraColors.TextPrimary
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
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(UltraColors.SurfaceTranslucent)
            .border(0.6.dp, UltraColors.Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = param.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = UltraColors.TextSecondary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                    color = UltraColors.LeicaAmber
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onAutoReset)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "AUTO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = UltraColors.TextPrimary
                    )
                }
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
    thumbColor = UltraColors.LeicaRed,
    activeTrackColor = UltraColors.LeicaRed,
    inactiveTrackColor = Color.White.copy(alpha = 0.2f),
    activeTickColor = Color.White.copy(alpha = 0.6f),
    inactiveTickColor = Color.White.copy(alpha = 0.2f)
)

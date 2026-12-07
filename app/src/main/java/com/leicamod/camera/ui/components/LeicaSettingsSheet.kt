package com.leicamod.camera.ui.components

import android.os.Build
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leicamod.camera.R
import com.leicamod.camera.data.model.CameraTelemetryPreview
import com.leicamod.camera.data.model.LeicaFrameSettings
import com.leicamod.camera.data.model.LeicaFrameStyle
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeicaSettingsSheet(
    settings: LeicaFrameSettings,
    telemetry: CameraTelemetryPreview,
    activeLutName: String,
    onUpdateSettings: (LeicaFrameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val modelPreset = "LEICA MOD · ${Build.MODEL.uppercase()}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = UltraColors.DeepObsidian,
        contentColor = UltraColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_leica_logo),
                        contentDescription = "Leica Logo",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Khung Ảnh Leica & Lưu Ảnh",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = UltraColors.TextPrimary
                    )
                }
                Text(
                    text = "Xong",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = UltraColors.LeicaRed,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Live miniature Leica frame preview
            LeicaFrameMiniPreview(
                settings = settings,
                telemetry = telemetry,
                activeLutName = activeLutName
            )

            // Main Enable/Disable toggle
            SettingToggleRow(
                title = "Tự động gắn khung ảnh Leica",
                subtitle = "Chèn khung tối giản kèm thông số EXIF thực tế khi lưu ảnh",
                checked = settings.enabled,
                onCheckedChange = { onUpdateSettings(settings.copy(enabled = it)) }
            )

            // Frame Style (Light / Dark)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kiểu khung viền Leica",
                    style = MaterialTheme.typography.labelMedium,
                    color = UltraColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LeicaFrameStyle.entries.forEach { style ->
                        val selected = settings.style == style
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) UltraColors.SurfaceDark else UltraColors.PureBlack)
                                .border(
                                    width = if (selected) 1.2.dp else 0.75.dp,
                                    color = if (selected) UltraColors.LeicaRed else UltraColors.Hairline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onUpdateSettings(settings.copy(style = style)) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (style == LeicaFrameStyle.LIGHT) Color.White else Color(0xFF141418))
                                    .border(0.75.dp, UltraColors.TextMuted, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) UltraColors.TextPrimary else UltraColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Save clean original copy toggle
            SettingToggleRow(
                title = "Lưu thêm bản ảnh gốc không khung",
                subtitle = "Giữ song song cả ảnh đã đóng khung Leica và ảnh sạch nguyên bản",
                checked = settings.saveOriginalCopy,
                enabled = settings.enabled,
                onCheckedChange = { onUpdateSettings(settings.copy(saveOriginalCopy = it)) }
            )

            // Subtitle info toggles
            SettingToggleRow(
                title = "Hiển thị thời gian chụp",
                subtitle = "In ngày giờ chụp từ EXIF ở dòng phụ bên trái",
                checked = settings.showTimestampInSubtitle,
                enabled = settings.enabled,
                onCheckedChange = { onUpdateSettings(settings.copy(showTimestampInSubtitle = it)) }
            )

            SettingToggleRow(
                title = "Hiển thị tên LUT / chế độ",
                subtitle = "Gắn tên LUT đang dùng hoặc trạng thái Pro/Leica Authentic",
                checked = settings.showLutInSubtitle,
                enabled = settings.enabled,
                onCheckedChange = { onUpdateSettings(settings.copy(showLutInSubtitle = it)) }
            )

            // Custom watermark title + quick presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Nhãn máy / Mod hiển thị bên trái",
                    style = MaterialTheme.typography.labelMedium,
                    color = UltraColors.TextSecondary
                )
                OutlinedTextField(
                    value = settings.deviceTitle,
                    onValueChange = { text ->
                        onUpdateSettings(settings.copy(deviceTitle = text.take(40)))
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = UltraColors.LeicaRed,
                        unfocusedBorderColor = UltraColors.Hairline,
                        focusedTextColor = UltraColors.TextPrimary,
                        unfocusedTextColor = UltraColors.TextPrimary,
                        cursorColor = UltraColors.LeicaRed
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "LEICA MOD · XIAOMI ULTRA VIBE",
                        modelPreset
                    ).forEach { presetLabel ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(UltraColors.SurfaceDark)
                                .border(0.6.dp, UltraColors.Hairline, RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings(settings.copy(deviceTitle = presetLabel)) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = presetLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = UltraColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(UltraColors.SurfaceDark)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) UltraColors.TextPrimary else UltraColors.TextMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = UltraColors.TextMuted
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = UltraColors.LeicaRed,
                uncheckedThumbColor = UltraColors.TextSecondary,
                uncheckedTrackColor = UltraColors.PureBlack
            )
        )
    }
}

@Composable
private fun LeicaFrameMiniPreview(
    settings: LeicaFrameSettings,
    telemetry: CameraTelemetryPreview,
    activeLutName: String
) {
    val isLight = settings.style == LeicaFrameStyle.LIGHT
    val bg = if (isLight) Color.White else Color(0xFF0D0D10)
    val fg = if (isLight) Color(0xFF111114) else Color(0xFFF5F5F7)
    val muted = if (isLight) Color(0xFF70707A) else Color(0xFF9A9AA6)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(0.75.dp, UltraColors.Hairline, RoundedCornerShape(10.dp))
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(Color(0xFF1C1D22)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (settings.enabled) "XEM TRƯỚC KHUNG LEICA" else "KHUNG LEICA ĐANG TẮT",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = UltraColors.TextSecondary
            )
        }
        if (settings.enabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 4.dp, end = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = settings.deviceTitle.ifBlank { "LEICA MOD · XIAOMI ULTRA VIBE" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = fg
                    )
                    val sub = buildList {
                        if (settings.showTimestampInSubtitle) add("2026.12.07 12:41")
                        if (settings.showLutInSubtitle) add(activeLutName)
                    }.joinToString(" · ")
                    if (sub.isNotEmpty()) {
                        Text(
                            text = sub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(fontSize = 8.5.sp),
                            color = muted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_leica_logo),
                        contentDescription = "Leica Logo",
                        modifier = Modifier.size(20.dp)
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${telemetry.focalMm}mm ${telemetry.aperture} ${telemetry.shutter} ISO ${telemetry.iso}",
                            style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = fg
                        )
                        Text(
                            text = "${telemetry.evDisplay} • LEICA OPTICS",
                            style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(fontSize = 8.sp),
                            color = muted
                        )
                    }
                }
            }
        }
    }
}

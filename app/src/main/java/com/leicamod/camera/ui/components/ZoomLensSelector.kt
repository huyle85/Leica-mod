package com.leicamod.camera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leicamod.camera.data.model.FocalLensOption
import com.leicamod.camera.ui.theme.UltraColors
import com.leicamod.camera.ui.theme.withTabularNumbers

@Composable
fun ZoomLensSelector(
    options: List<FocalLensOption>,
    selectedLens: FocalLensOption,
    onSelectLens: (FocalLensOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(UltraColors.PillTranslucent)
            .border(0.6.dp, UltraColors.Hairline, RoundedCornerShape(22.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { lens ->
            val isSelected = lens == selectedLens
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelectLens(lens) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSelected) "${lens.equivMm}mm" else lens.zoomLabel,
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers().copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) UltraColors.LeicaAmber else UltraColors.TextSecondary
                )
            }
        }
    }
}

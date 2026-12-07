package com.leicamod.camera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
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
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x52000000))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { lens ->
            val isSelected = lens == selectedLens
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(31.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color(0x45000000) else Color.Transparent)
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) { onSelectLens(lens) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSelected) lens.zoomLabel else lens.idleLabel,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.withTabularNumbers().copy(
                        fontSize = if (isSelected) 11.sp else 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    ),
                    color = if (isSelected) UltraColors.LeicaAmber else Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

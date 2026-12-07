package com.leicamod.camera.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.ui.theme.UltraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BottomShutterDeck(
    mode: CameraMode,
    leicaFrameEnabled: Boolean,
    isCapturing: Boolean = false,
    lastSavedPhotoUri: Uri? = null,
    onShutterClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onFlipCameraClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val thumbBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = lastSavedPhotoUri) {
        value = if (lastSavedPhotoUri != null) {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(lastSavedPhotoUri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                        BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else {
            null
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 30.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Gallery thumbnail slot
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(UltraColors.SurfaceDark)
                .border(1.dp, UltraColors.Hairline, RoundedCornerShape(12.dp))
                .clickable(onClick = onGalleryClick),
            contentAlignment = Alignment.Center
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap!!,
                    contentDescription = "Ảnh mới nhất",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "ẢNH",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = UltraColors.TextMuted
                )
            }
        }

        // Xiaomi Ultra Dual-Ring Shutter Button
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val innerScale by animateFloatAsState(
            targetValue = when {
                isCapturing -> 0.80f
                isPressed -> 0.86f
                else -> 1f
            },
            animationSpec = spring(stiffness = 650f),
            label = "shutterScale"
        )

        val ringAccentColor = when {
            mode == CameraMode.PRO || mode == CameraMode.LUT -> UltraColors.LeicaRed
            else -> UltraColors.TextPrimary
        }

        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .border(3.5.dp, ringAccentColor, CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = !isCapturing,
                    onClick = onShutterClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(61.dp)
                    .scale(innerScale)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (leicaFrameEnabled) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(UltraColors.LeicaRed.copy(alpha = 0.85f))
                    )
                }
            }
        }

        // Flip Camera Action Slot
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(UltraColors.PillTranslucent)
                .border(0.75.dp, UltraColors.Hairline, CircleShape)
                .clickable(onClick = onFlipCameraClick),
            contentAlignment = Alignment.Center
        ) {
            FlipCameraUltraIcon(size = 22.dp)
        }
    }
}

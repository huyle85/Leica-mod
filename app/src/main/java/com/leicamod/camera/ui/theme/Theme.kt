package com.leicamod.camera.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LeicaDarkColorScheme = darkColorScheme(
    primary = UltraColors.LeicaRed,
    onPrimary = UltraColors.TextPrimary,
    secondary = UltraColors.LeicaAmber,
    background = UltraColors.PureBlack,
    onBackground = UltraColors.TextPrimary,
    surface = UltraColors.DeepObsidian,
    onSurface = UltraColors.TextPrimary,
    surfaceVariant = UltraColors.SurfaceDark,
    onSurfaceVariant = UltraColors.TextSecondary,
    outline = UltraColors.Hairline
)

@Composable
fun LeicaModTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LeicaDarkColorScheme,
        typography = LeicaTypography,
        content = content
    )
}

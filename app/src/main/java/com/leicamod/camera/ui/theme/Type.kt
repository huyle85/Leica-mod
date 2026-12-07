package com.leicamod.camera.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.leicamod.camera.R

const val TABULAR_NUMERALS = "tnum"

val LeicaFontFamily = FontFamily(
    Font(resId = R.font.inter_regular, weight = FontWeight.Normal),
    Font(resId = R.font.inter_medium, weight = FontWeight.Medium),
    Font(resId = R.font.inter_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.inter_bold, weight = FontWeight.Bold)
)

fun TextStyle.withTabularNumbers(): TextStyle = copy(fontFeatureSettings = TABULAR_NUMERALS)

val LeicaTypography = Typography(
    titleMedium = TextStyle(
        fontFamily = LeicaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = TABULAR_NUMERALS
    ),
    bodyMedium = TextStyle(
        fontFamily = LeicaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = TABULAR_NUMERALS
    ),
    labelMedium = TextStyle(
        fontFamily = LeicaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = TABULAR_NUMERALS
    ),
    labelSmall = TextStyle(
        fontFamily = LeicaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = TABULAR_NUMERALS
    )
)

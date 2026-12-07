package com.leicamod.camera.data.model

enum class ColorTuneParam(val shortLabel: String, val displayName: String) {
    INTENSITY("Cường độ", "Cường độ LUT"),
    EXPOSURE("Sáng", "Độ sáng / EV"),
    CONTRAST("Tương phản", "Tương phản"),
    HIGHLIGHTS("Vùng sáng", "Vùng sáng (Highlights)"),
    SHADOWS("Vùng tối", "Vùng tối (Shadows)"),
    WARMTH("Độ ấm", "Độ ấm (Warmth)"),
    SATURATION("Bão hòa", "Độ bão hòa")
}

data class LutPreset(
    val id: String,
    val name: String,
    val assetPath: String?,
    val swatchColorHex: Long
)

object LutCatalog {
    val ORIGINAL = LutPreset(
        id = "original",
        name = "Original",
        assetPath = null,
        swatchColorHex = 0xFF8C8C94
    )

    val presets: List<LutPreset> = listOf(
        ORIGINAL,
        LutPreset("leica_authentic", "Leica Authentic", "luts/leica_authentic.cube", 0xFFB83A35),
        LutPreset("leica_vivid", "Leica Vivid", "luts/leica_vivid.cube", 0xFFE53935),
        LutPreset("spring_bloom", "Xuân · Spring", "luts/spring_bloom.cube", 0xFF66BB8A),
        LutPreset("summer_sun", "Hè · Summer", "luts/summer_sun.cube", 0xFFF2B63D),
        LutPreset("autumn_gold", "Thu · Autumn", "luts/autumn_gold.cube", 0xFFD96B27),
        LutPreset("winter_chill", "Đông · Winter", "luts/winter_chill.cube", 0xFF5D93C4),
        LutPreset("warm_dusk", "Hoàng hôn", "luts/warm_dusk.cube", 0xFFE08543),
        LutPreset("cyber_teal", "Cyber Teal", "luts/cyber_teal.cube", 0xFF2FA4A9),
        LutPreset("film_classic", "Film Classic", "luts/film_classic.cube", 0xFFA68B6B),
        LutPreset("noir_contrast", "Noir B&W", "luts/noir_contrast.cube", 0xFF2B2B30),
        LutPreset("mono_soft", "Mono Soft", "luts/mono_soft.cube", 0xFF707078)
    )

    fun findById(id: String): LutPreset = presets.firstOrNull { it.id == id } ?: ORIGINAL
}

data class ColorAdjustmentState(
    val lutId: String = LutCatalog.ORIGINAL.id,
    val lutName: String = LutCatalog.ORIGINAL.name,
    val lutIntensity: Float = 0.85f,
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val warmth: Float = 0f,
    val saturation: Float = 0f,
    val showFineTunePanel: Boolean = false,
    val activeTuneParam: ColorTuneParam = ColorTuneParam.INTENSITY
) {
    val hasColorChanges: Boolean
        get() = (lutId != LutCatalog.ORIGINAL.id && lutIntensity > 0.005f) ||
            kotlin.math.abs(exposure) > 0.005f ||
            kotlin.math.abs(contrast) > 0.005f ||
            kotlin.math.abs(highlights) > 0.005f ||
            kotlin.math.abs(shadows) > 0.005f ||
            kotlin.math.abs(warmth) > 0.005f ||
            kotlin.math.abs(saturation) > 0.005f

    val hasFineTuneAdjustments: Boolean
        get() = kotlin.math.abs(exposure) > 0.005f ||
            kotlin.math.abs(contrast) > 0.005f ||
            kotlin.math.abs(highlights) > 0.005f ||
            kotlin.math.abs(shadows) > 0.005f ||
            kotlin.math.abs(warmth) > 0.005f ||
            kotlin.math.abs(saturation) > 0.005f

    fun resetFineTune(): ColorAdjustmentState = copy(
        lutIntensity = 0.85f,
        exposure = 0f,
        contrast = 0f,
        highlights = 0f,
        shadows = 0f,
        warmth = 0f,
        saturation = 0f
    )
}

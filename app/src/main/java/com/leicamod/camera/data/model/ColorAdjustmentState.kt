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
        LutPreset("natural_clean", "Natural Clean", "luts/natural_clean.cube", 0xFF7FA692),
        LutPreset("warm_dusk", "Warm Dusk", "luts/warm_dusk.cube", 0xFFD99252),
        LutPreset("film_mute", "Film Mute", "luts/film_mute.cube", 0xFF9C8E7A),
        LutPreset("mono_soft", "Mono Soft", "luts/mono_soft.cube", 0xFF64646A),
        LutPreset("leica_vivid", "Leica Vivid", "luts/leica_vivid.cube", 0xFFD94B43)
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

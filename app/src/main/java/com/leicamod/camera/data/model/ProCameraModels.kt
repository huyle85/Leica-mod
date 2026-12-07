package com.leicamod.camera.data.model

import kotlin.math.roundToInt

enum class ProParamType(val shortLabel: String, val displayName: String) {
    EV("EV", "Bù sáng (EV)"),
    SHUTTER("S", "Tốc độ màn trập"),
    ISO("ISO", "Độ nhạy ISO"),
    WB("WB", "Cân bằng trắng"),
    FOCUS("F", "Lấy nét (MF)")
}

data class ProCameraSettings(
    val activeParam: ProParamType? = null,
    val evStops: Float = 0f,
    val isoOverride: Int? = null,
    val shutterNsOverride: Long? = null,
    val wbKelvin: Int? = null,
    val focusNormalized: Float? = null
) {
    val isAnyManual: Boolean
        get() = evStops != 0f ||
            isoOverride != null ||
            shutterNsOverride != null ||
            wbKelvin != null ||
            focusNormalized != null

    fun resetParam(param: ProParamType): ProCameraSettings = when (param) {
        ProParamType.EV -> copy(evStops = 0f)
        ProParamType.ISO -> copy(isoOverride = null)
        ProParamType.SHUTTER -> copy(shutterNsOverride = null)
        ProParamType.WB -> copy(wbKelvin = null)
        ProParamType.FOCUS -> copy(focusNormalized = null)
    }
}

data class CameraHardwareCapabilities(
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 4f,
    val baseFocalLengthMm: Float = 4.8f,
    val sensorWidthMm: Float = 7.2f,
    val baseEquivFocalMm: Int = 24,
    val defaultAperture: Float = 1.6f,
    val isoMin: Int = 50,
    val isoMax: Int = 6400,
    val exposureMinNs: Long = 125_000L,      // 1/8000s
    val exposureMaxNs: Long = 1_000_000_000L, // 1s
    val evMinIndex: Int = -6,
    val evMaxIndex: Int = 6,
    val evStep: Float = 1f / 3f,
    val minFocusDistance: Float = 10f
)

data class LiveCameraSessionData(
    val focalMm35Equiv: Int = 24,
    val physicalFocalMm: Float = 4.8f,
    val aperture: Float = 1.6f,
    val shutterNs: Long = 8_000_000L, // 1/125s
    val iso: Int = 100,
    val evStops: Float = 0f,
    val zoomRatio: Float = 1.0f,
    val captureTimestampMs: Long = System.currentTimeMillis()
)

object CameraFormatters {

    val standardIsoStops = listOf(50, 64, 80, 100, 125, 160, 200, 250, 320, 400, 500, 640, 800, 1000, 1250, 1600, 2000, 2500, 3200, 4000, 5000, 6400)

    val standardShutterStopsNs: List<Long> = listOf(
        125_000L,        // 1/8000s
        250_000L,        // 1/4000s
        500_000L,        // 1/2000s
        1_000_000L,      // 1/1000s
        2_000_000L,      // 1/500s
        4_000_000L,      // 1/250s
        8_000_000L,      // 1/125s
        16_666_667L,     // 1/60s
        33_333_333L,     // 1/30s
        66_666_667L,     // 1/15s
        125_000_000L,    // 1/8s
        250_000_000L,    // 1/4s
        500_000_000L,    // 1/2s
        1_000_000_000L,  // 1s
        2_000_000_000L,  // 2s
        4_000_000_000L,  // 4s
        8_000_000_000L,  // 8s
        15_000_000_000L, // 15s
        30_000_000_000L  // 30s
    )

    fun formatShutter(exposureNs: Long): String {
        if (exposureNs <= 0L) return "1/125s"
        val seconds = exposureNs / 1_000_000_000.0
        return if (seconds >= 0.99) {
            if (seconds >= 2.0 || kotlin.math.abs(seconds - seconds.roundToInt()) < 0.05) {
                "${seconds.roundToInt()}s"
            } else {
                String.format(java.util.Locale.US, "%.1fs", seconds)
            }
        } else if (seconds >= 0.35) {
            String.format(java.util.Locale.US, "%.1fs", seconds)
        } else {
            val denom = (1.0 / seconds).roundToInt().coerceAtLeast(1)
            "1/${denom}s"
        }
    }

    fun formatAperture(aperture: Float): String {
        val safe = if (aperture > 0f) aperture else 1.8f
        return if (kotlin.math.abs(safe - safe.roundToInt()) < 0.05f) {
            "f/${safe.roundToInt()}.0"
        } else {
            String.format(java.util.Locale.US, "f/%.1f", safe)
        }
    }

    fun formatEv(evStops: Float): String {
        val rounded = (evStops * 10f).roundToInt() / 10f
        return when {
            rounded > 0.04f -> String.format(java.util.Locale.US, "+%.1f EV", rounded)
            rounded < -0.04f -> String.format(java.util.Locale.US, "%.1f EV", rounded)
            else -> "+0.0 EV"
        }
    }

    fun compute35mmEquivalent(
        physicalFocalMm: Float,
        sensorWidthMm: Float,
        zoomRatio: Float = 1f
    ): Int {
        if (physicalFocalMm <= 0f || sensorWidthMm <= 0f) {
            return (24f * zoomRatio).roundToInt().coerceAtLeast(12)
        }
        val baseEquiv = physicalFocalMm * (36f / sensorWidthMm)
        return (baseEquiv * zoomRatio.coerceAtLeast(0.5f)).roundToInt().coerceIn(10, 500)
    }

    fun kelvinToRggbGains(kelvin: Int): Triple<Float, Float, Float> {
        val k = kelvin.coerceIn(2500, 8000)
        // Normalized around 5200K neutral daylight
        val t = (k - 5200f) / 2800f
        val redGain = (1.75f + t * 0.55f).coerceIn(1.05f, 2.55f)
        val greenGain = 1.0f
        val blueGain = (1.65f - t * 0.55f).coerceIn(1.00f, 2.50f)
        return Triple(redGain, greenGain, blueGain)
    }
}

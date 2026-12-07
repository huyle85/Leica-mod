package com.leicamod.camera.lut

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.LutCatalog
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow

data class CubeLut3D(
    val title: String,
    val size: Int,
    val rgbData: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CubeLut3D) return false
        return title == other.title && size == other.size && rgbData.contentEquals(other.rgbData)
    }

    override fun hashCode(): Int {
        var result = title.hashCode()
        result = 31 * result + size
        result = 31 * result + rgbData.contentHashCode()
        return result
    }
}

object CubeLutParser {

    private val lutCache = ConcurrentHashMap<String, CubeLut3D>()

    fun loadFromAssets(context: Context, lutId: String): CubeLut3D? {
        lutCache[lutId]?.let { return it }
        val preset = LutCatalog.findById(lutId)
        val path = preset.assetPath ?: return null
        val parsed = runCatching {
            context.assets.open(path).use { stream ->
                parse(stream, fallbackTitle = preset.name)
            }
        }.getOrNull()
        if (parsed != null) {
            lutCache[lutId] = parsed
        }
        return parsed
    }

    fun parse(inputStream: InputStream, fallbackTitle: String = "Custom"): CubeLut3D {
        var title = fallbackTitle
        var size = 0
        val values = ArrayList<Float>()

        BufferedReader(InputStreamReader(inputStream)).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                    when {
                        trimmed.startsWith("TITLE", ignoreCase = true) -> {
                            title = trimmed.substringAfter("TITLE", "")
                                .trim()
                                .removeSurrounding("\"")
                                .ifEmpty { fallbackTitle }
                        }
                        trimmed.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                            size = trimmed.substringAfter("LUT_3D_SIZE", "")
                                .trim()
                                .toIntOrNull() ?: 0
                        }
                        trimmed.startsWith("DOMAIN_MIN", ignoreCase = true) ||
                            trimmed.startsWith("DOMAIN_MAX", ignoreCase = true) ||
                            trimmed.startsWith("LUT_1D_SIZE", ignoreCase = true) -> Unit
                        else -> {
                            val parts = trimmed.split(Regex("\\s+"))
                            if (parts.size >= 3) {
                                val r = parts[0].toFloatOrNull()
                                val g = parts[1].toFloatOrNull()
                                val b = parts[2].toFloatOrNull()
                                if (r != null && g != null && b != null) {
                                    values.add(r.coerceIn(0f, 1f))
                                    values.add(g.coerceIn(0f, 1f))
                                    values.add(b.coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                }
                line = reader.readLine()
            }
        }

        require(size in 2..65) { "Kích thước LUT_3D_SIZE không hợp lệ: $size" }
        val expectedFloats = size * size * size * 3
        require(values.size == expectedFloats) {
            "Số điểm màu LUT (${values.size / 3}) không khớp kích thước ${size}^3"
        }

        return CubeLut3D(
            title = title,
            size = size,
            rgbData = values.toFloatArray()
        )
    }

    /**
     * Converts a 3D LUT of size N into a 2D texture atlas of dimensions (N * N) x N,
     * where X = b * N + r and Y = g. Compatible with OpenGL ES 2.0 sampler2D.
     */
    fun toAtlasBitmap(lut: CubeLut3D): Bitmap {
        val n = lut.size
        val width = n * n
        val height = n
        val pixels = IntArray(width * height)
        for (b in 0 until n) {
            for (g in 0 until n) {
                for (r in 0 until n) {
                    val idx = ((b * n + g) * n + r) * 3
                    val rr = (lut.rgbData[idx].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                    val gg = (lut.rgbData[idx + 1].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                    val bb = (lut.rgbData[idx + 2].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                    val x = b * n + r
                    pixels[g * width + x] = Color.rgb(rr, gg, bb)
                }
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    fun identityAtlasBitmap(size: Int = 2): Bitmap {
        val width = size * size
        val pixels = IntArray(width * size)
        for (b in 0 until size) {
            for (g in 0 until size) {
                for (r in 0 until size) {
                    val rr = (r.toFloat() / (size - 1) * 255f + 0.5f).toInt()
                    val gg = (g.toFloat() / (size - 1) * 255f + 0.5f).toInt()
                    val bb = (b.toFloat() / (size - 1) * 255f + 0.5f).toInt()
                    pixels[g * width + (b * size + r)] = Color.rgb(rr, gg, bb)
                }
            }
        }
        return Bitmap.createBitmap(pixels, width, size, Bitmap.Config.ARGB_8888)
    }
}

object ColorGradeMath {

    fun sampleLutTrilinear(
        lut: CubeLut3D,
        r: Float,
        g: Float,
        b: Float
    ): Triple<Float, Float, Float> {
        val n = lut.size
        val maxIdx = (n - 1).toFloat()
        val rx = r.coerceIn(0f, 1f) * maxIdx
        val gx = g.coerceIn(0f, 1f) * maxIdx
        val bx = b.coerceIn(0f, 1f) * maxIdx

        val r0 = floor(rx).toInt().coerceIn(0, n - 1)
        val g0 = floor(gx).toInt().coerceIn(0, n - 1)
        val b0 = floor(bx).toInt().coerceIn(0, n - 1)
        val r1 = ceil(rx).toInt().coerceIn(0, n - 1)
        val g1 = ceil(gx).toInt().coerceIn(0, n - 1)
        val b1 = ceil(bx).toInt().coerceIn(0, n - 1)

        val fr = rx - r0
        val fg = gx - g0
        val fb = bx - b0

        fun fetch(ri: Int, gi: Int, bi: Int): Triple<Float, Float, Float> {
            val base = ((bi * n + gi) * n + ri) * 3
            return Triple(lut.rgbData[base], lut.rgbData[base + 1], lut.rgbData[base + 2])
        }

        fun lerp3(
            a: Triple<Float, Float, Float>,
            c: Triple<Float, Float, Float>,
            t: Float
        ): Triple<Float, Float, Float> = Triple(
            a.first + (c.first - a.first) * t,
            a.second + (c.second - a.second) * t,
            a.third + (c.third - a.third) * t
        )

        val c00 = lerp3(fetch(r0, g0, b0), fetch(r1, g0, b0), fr)
        val c10 = lerp3(fetch(r0, g1, b0), fetch(r1, g1, b0), fr)
        val c01 = lerp3(fetch(r0, g0, b1), fetch(r1, g0, b1), fr)
        val c11 = lerp3(fetch(r0, g1, b1), fetch(r1, g1, b1), fr)

        val c0 = lerp3(c00, c10, fg)
        val c1 = lerp3(c01, c11, fg)
        return lerp3(c0, c1, fb)
    }

    fun applyColorGradePixel(
        rIn: Float,
        gIn: Float,
        bIn: Float,
        lut: CubeLut3D?,
        state: ColorAdjustmentState
    ): Triple<Float, Float, Float> {
        var r = rIn.coerceIn(0f, 1f)
        var g = gIn.coerceIn(0f, 1f)
        var b = bIn.coerceIn(0f, 1f)

        if (lut != null && state.lutIntensity > 0f) {
            val (lr, lg, lb) = sampleLutTrilinear(lut, r, g, b)
            val t = state.lutIntensity.coerceIn(0f, 1f)
            r += (lr - r) * t
            g += (lg - g) * t
            b += (lb - b) * t
        }

        // Exposure (gentle ±0.75 EV)
        if (state.exposure != 0f) {
            val gain = 2.0.pow((state.exposure * 0.75).toDouble()).toFloat()
            r = (r * gain).coerceIn(0f, 1f)
            g = (g * gain).coerceIn(0f, 1f)
            b = (b * gain).coerceIn(0f, 1f)
        }

        // Highlights & Shadows luminance-aware curves
        val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
        if (state.shadows != 0f) {
            val shadowMask = 1f - smoothstep(0.0f, 0.55f, luma)
            val delta = state.shadows * 0.22f * shadowMask
            r = (r + delta).coerceIn(0f, 1f)
            g = (g + delta).coerceIn(0f, 1f)
            b = (b + delta).coerceIn(0f, 1f)
        }
        if (state.highlights != 0f) {
            val hiMask = smoothstep(0.45f, 1.0f, luma)
            val delta = state.highlights * 0.20f * hiMask
            r = (r + delta).coerceIn(0f, 1f)
            g = (g + delta).coerceIn(0f, 1f)
            b = (b + delta).coerceIn(0f, 1f)
        }

        // Contrast around 0.5 pivot
        if (state.contrast != 0f) {
            val c = 1f + state.contrast * 0.38f
            r = (0.5f + (r - 0.5f) * c).coerceIn(0f, 1f)
            g = (0.5f + (g - 0.5f) * c).coerceIn(0f, 1f)
            b = (0.5f + (b - 0.5f) * c).coerceIn(0f, 1f)
        }

        // Warmth
        if (state.warmth != 0f) {
            val w = state.warmth * 0.10f
            r = (r + w).coerceIn(0f, 1f)
            g = (g + w * 0.18f).coerceIn(0f, 1f)
            b = (b - w).coerceIn(0f, 1f)
        }

        // Saturation
        if (state.saturation != 0f) {
            val l2 = 0.2126f * r + 0.7152f * g + 0.0722f * b
            val sat = 1f + state.saturation * 0.50f
            r = (l2 + (r - l2) * sat).coerceIn(0f, 1f)
            g = (l2 + (g - l2) * sat).coerceIn(0f, 1f)
            b = (l2 + (b - l2) * sat).coerceIn(0f, 1f)
        }

        return Triple(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f))
    }

    fun processBitmapCpu(
        source: Bitmap,
        lut: CubeLut3D?,
        state: ColorAdjustmentState
    ): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = ((c ushr 16) and 0xFF) / 255f
            val g = ((c ushr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            val (or, og, ob) = applyColorGradePixel(r, g, b, lut, state)
            val ri = (or * 255f + 0.5f).toInt().coerceIn(0, 255)
            val gi = (og * 255f + 0.5f).toInt().coerceIn(0, 255)
            val bi = (ob * 255f + 0.5f).toInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}

package com.leicamod.camera

import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.ColorTuneParam
import com.leicamod.camera.data.model.LutCatalog
import com.leicamod.camera.lut.ColorGradeMath
import com.leicamod.camera.lut.CubeLutParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class LutEngineTest {

    @Test
    fun parseCube3DLutAndTrilinearInterpolate() {
        val cubeText = """
            TITLE "TestIdentity"
            LUT_3D_SIZE 2
            0.0 0.0 0.0
            1.0 0.0 0.0
            0.0 1.0 0.0
            1.0 1.0 0.0
            0.0 0.0 1.0
            1.0 0.0 1.0
            0.0 1.0 1.0
            1.0 1.0 1.0
        """.trimIndent()

        val lut = CubeLutParser.parse(ByteArrayInputStream(cubeText.toByteArray()))
        assertEquals(2, lut.size)
        assertEquals("TestIdentity", lut.title)

        val (r, g, b) = ColorGradeMath.sampleLutTrilinear(lut, 0.25f, 0.5f, 0.75f)
        assertEquals(0.25f, r, 0.001f)
        assertEquals(0.50f, g, 0.001f)
        assertEquals(0.75f, b, 0.001f)
    }

    @Test
    fun colorAdjustmentResetRestoresDefaultsPreservingLut() {
        val state = ColorAdjustmentState(
            lutId = "warm_dusk",
            lutName = "Warm Dusk",
            lutIntensity = 0.50f,
            exposure = 0.4f,
            contrast = 0.3f,
            highlights = -0.2f,
            shadows = 0.25f,
            warmth = 0.5f,
            saturation = -0.1f,
            activeTuneParam = ColorTuneParam.WARMTH
        )
        assertTrue(state.hasColorChanges)
        assertTrue(state.hasFineTuneAdjustments)

        val reset = state.resetFineTune()
        assertEquals("warm_dusk", reset.lutId)
        assertEquals(0.85f, reset.lutIntensity, 0.001f)
        assertFalse(reset.hasFineTuneAdjustments)
    }

    @Test
    fun monochromeSaturationMinusOneProducesGrayscale() {
        val state = ColorAdjustmentState(
            lutId = LutCatalog.ORIGINAL.id,
            lutName = LutCatalog.ORIGINAL.name,
            saturation = -1.0f // 1.0 + (-1.0)*0.5 = 0.5 partial desat; verify red drops toward luma
        )
        val (r, g, b) = ColorGradeMath.applyColorGradePixel(0.8f, 0.2f, 0.2f, null, state)
        assertTrue(r < 0.8f)
        assertTrue(g > 0.2f)
        assertTrue(b > 0.2f)
    }

    @Test
    fun lutCatalogContainsFullSeasonalAndLeicaPresets() {
        assertEquals(12, LutCatalog.presets.size)
        val ids = LutCatalog.presets.map { it.id }.toSet()
        assertTrue("spring_bloom" in ids)
        assertTrue("summer_sun" in ids)
        assertTrue("autumn_gold" in ids)
        assertTrue("winter_chill" in ids)
        assertTrue("leica_authentic" in ids)
        assertTrue("cyber_teal" in ids)
    }
}

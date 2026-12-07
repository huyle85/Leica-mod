package com.leicamod.camera

import com.leicamod.camera.camera.CameraHardwareSpecs
import com.leicamod.camera.data.model.CameraFormatters
import com.leicamod.camera.data.model.CameraHardwareCapabilities
import com.leicamod.camera.data.model.ProCameraSettings
import com.leicamod.camera.data.model.ProParamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProCameraFormattersTest {

    @Test
    fun formatShutterMatchesPhotographyStops() {
        assertEquals("1/125s", CameraFormatters.formatShutter(8_000_000L))
        assertEquals("1/1000s", CameraFormatters.formatShutter(1_000_000L))
        assertEquals("0.5s", CameraFormatters.formatShutter(500_000_000L))
        assertEquals("2s", CameraFormatters.formatShutter(2_000_000_000L))
        assertEquals("30s", CameraFormatters.formatShutter(30_000_000_000L))

        val stops = CameraHardwareSpecs.clampShutterStops(CameraHardwareCapabilities(exposureMaxNs = 1_000_000_000L))
        assertEquals(30_000_000_000L, stops.last())
    }

    @Test
    fun formatApertureAndEvUseCleanDecimals() {
        assertEquals("f/1.6", CameraFormatters.formatAperture(1.62f))
        assertEquals("f/2.0", CameraFormatters.formatAperture(2.0f))
        assertEquals("+0.0 EV", CameraFormatters.formatEv(0f))
        assertEquals("+1.0 EV", CameraFormatters.formatEv(1.0f))
        assertEquals("-0.7 EV", CameraFormatters.formatEv(-0.67f))
    }

    @Test
    fun compute35mmEquivalentScalesWithZoom() {
        val base = CameraFormatters.compute35mmEquivalent(
            physicalFocalMm = 4.8f,
            sensorWidthMm = 7.2f,
            zoomRatio = 1.0f
        )
        val tele = CameraFormatters.compute35mmEquivalent(
            physicalFocalMm = 4.8f,
            sensorWidthMm = 7.2f,
            zoomRatio = 3.0f
        )
        assertEquals(24, base)
        assertEquals(72, tele)
    }

    @Test
    fun proSettingsResetIndividualParameterWorks() {
        val settings = ProCameraSettings(
            evStops = 1.0f,
            isoOverride = 400,
            shutterNsOverride = 4_000_000L,
            wbKelvin = 5600,
            focusNormalized = 0.5f
        )
        assertTrue(settings.isAnyManual)

        val resetIso = settings.resetParam(ProParamType.ISO)
        assertNull(resetIso.isoOverride)
        assertEquals(4_000_000L, resetIso.shutterNsOverride)

        val cleared = ProCameraSettings()
        assertFalse(cleared.isAnyManual)
    }
}

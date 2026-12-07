package com.leicamod.camera

import com.leicamod.camera.data.model.CameraHardwareCapabilities
import com.leicamod.camera.data.model.CameraMode
import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.LeicaFrameSettings
import com.leicamod.camera.data.model.LiveCameraSessionData
import com.leicamod.camera.data.model.ProCameraSettings
import com.leicamod.camera.exif.ExifMetadataExtractor
import com.leicamod.camera.frame.LeicaFrameRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeicaExifFrameTest {

    @Test
    fun mergeExifAndSessionPrefersRealExifAndScalesZoom() {
        val meta = ExifMetadataExtractor.mergeAndFormat(
            exif35mm = 24,
            exifFocalPhysical = 4.8f,
            exifAperture = 1.6f,
            exifExposureSec = 0.008, // 1/125s
            exifIso = 100,
            exifEv = -0.33,
            exifDateTime = "2026:12:07 12:41:09",
            session = LiveCameraSessionData(zoomRatio = 2.0f),
            capabilities = CameraHardwareCapabilities(),
            proSettings = ProCameraSettings()
        )

        assertEquals(48, meta.focalLengthMm)
        assertEquals("48mm", meta.focalDisplay)
        assertEquals("f/1.6", meta.apertureDisplay)
        assertEquals("1/125s", meta.shutterDisplay)
        assertEquals("ISO 100", meta.isoDisplay)
        assertEquals("-0.3 EV", meta.evDisplay)
        assertEquals("2026.12.07  12:41", meta.timestampDisplay)
        assertEquals("48mm   f/1.6   1/125s   ISO 100", meta.primarySpecsLine())
    }

    @Test
    fun mergeExifUsesProOverridesAndComputes35mmWhenTagMissing() {
        val meta = ExifMetadataExtractor.mergeAndFormat(
            exif35mm = 0,
            exifFocalPhysical = 6.7f,
            exifAperture = 0f,
            exifExposureSec = 0.0,
            exifIso = 0,
            exifEv = Double.NaN,
            exifDateTime = null,
            session = LiveCameraSessionData(
                aperture = 1.8f,
                shutterNs = 4_000_000L,
                iso = 200,
                zoomRatio = 1.0f
            ),
            capabilities = CameraHardwareCapabilities(sensorWidthMm = 10.05f),
            proSettings = ProCameraSettings(
                isoOverride = 800,
                shutterNsOverride = 16_666_667L
            )
        )

        assertEquals(24, meta.focalLengthMm)
        assertEquals("f/1.8", meta.apertureDisplay)
        assertEquals("1/60s", meta.shutterDisplay)
        assertEquals("ISO 800", meta.isoDisplay)
    }

    @Test
    fun frameLayoutSpecHandles4by3And16by9OrientationsProportionally() {
        val portrait43 = LeicaFrameRenderer.computeLayoutSpec(3000, 4000)
        val portrait169 = LeicaFrameRenderer.computeLayoutSpec(2160, 3840)
        val landscape169 = LeicaFrameRenderer.computeLayoutSpec(3840, 2160)

        assertTrue(portrait43.outputWidthPx > 3000)
        assertTrue(portrait43.outputHeightPx > 4000)
        assertTrue(portrait169.footerHeightPx >= 92)
        assertEquals(portrait169.footerHeightPx, landscape169.footerHeightPx)
    }

    @Test
    fun leftSubtitleIncludesTimestampAndActiveLutName() {
        val meta = ExifMetadataExtractor.mergeAndFormat(
            exif35mm = 24,
            exifFocalPhysical = 4.8f,
            exifAperture = 1.6f,
            exifExposureSec = 0.008,
            exifIso = 100,
            exifEv = 0.0,
            exifDateTime = "2026:12:07 12:41:00",
            session = LiveCameraSessionData(),
            capabilities = CameraHardwareCapabilities(),
            proSettings = ProCameraSettings()
        )
        val photoSubtitle = LeicaFrameRenderer.buildLeftSubtitle(
            settings = LeicaFrameSettings(),
            metadata = meta,
            mode = CameraMode.PHOTO,
            colorState = ColorAdjustmentState(lutId = "warm_dusk", lutName = "Warm Dusk")
        )
        assertEquals("2026.12.07  12:41   ·   Warm Dusk", photoSubtitle)

        val proSubtitle = LeicaFrameRenderer.buildLeftSubtitle(
            settings = LeicaFrameSettings(),
            metadata = meta,
            mode = CameraMode.PRO,
            colorState = ColorAdjustmentState(lutId = "warm_dusk", lutName = "Warm Dusk")
        )
        assertEquals("2026.12.07  12:41   ·   PRO · Warm Dusk", proSubtitle)
    }
}

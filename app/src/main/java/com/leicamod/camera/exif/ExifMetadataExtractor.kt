package com.leicamod.camera.exif

import androidx.exifinterface.media.ExifInterface
import com.leicamod.camera.data.model.CameraFormatters
import com.leicamod.camera.data.model.CameraHardwareCapabilities
import com.leicamod.camera.data.model.LiveCameraSessionData
import com.leicamod.camera.data.model.ProCameraSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

data class CapturedExifMetadata(
    val focalLengthMm: Int,
    val focalDisplay: String,
    val apertureDisplay: String,
    val shutterDisplay: String,
    val isoDisplay: String,
    val evDisplay: String,
    val timestampDisplay: String,
    val rawIso: Int,
    val rawExposureSec: Double,
    val rawAperture: Float,
    val rawEvStops: Float
) {
    fun primarySpecsLine(): String = "$focalDisplay   $apertureDisplay   $shutterDisplay   $isoDisplay"
}

object ExifMetadataExtractor {

    fun extract(
        exifFilePath: String?,
        session: LiveCameraSessionData,
        capabilities: CameraHardwareCapabilities,
        proSettings: ProCameraSettings
    ): CapturedExifMetadata {
        val exif = exifFilePath?.let { path ->
            runCatching { ExifInterface(path) }.getOrNull()
        }

        val exif35mm = exif?.getAttributeInt(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0) ?: 0
        val exifFocalPhysical = exif?.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0)?.toFloat() ?: 0f
        val exifAperture = exif?.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0)?.toFloat()
            ?.takeIf { it > 0f }
            ?: exif?.getAttributeDouble(ExifInterface.TAG_APERTURE_VALUE, Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?.let { apex -> 2.0.pow(apex / 2.0).toFloat() }
            ?: 0f
        val exifExposureSec = exif?.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0) ?: 0.0
        val exifIso = exif?.getAttributeInt(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, 0) ?: 0
        val exifEv = exif?.getAttributeDouble(ExifInterface.TAG_EXPOSURE_BIAS_VALUE, Double.NaN) ?: Double.NaN
        val exifDateTime = exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif?.getAttribute(ExifInterface.TAG_DATETIME)

        return mergeAndFormat(
            exif35mm = exif35mm,
            exifFocalPhysical = exifFocalPhysical,
            exifAperture = exifAperture,
            exifExposureSec = exifExposureSec,
            exifIso = exifIso,
            exifEv = exifEv,
            exifDateTime = exifDateTime,
            session = session,
            capabilities = capabilities,
            proSettings = proSettings
        )
    }

    fun mergeAndFormat(
        exif35mm: Int,
        exifFocalPhysical: Float,
        exifAperture: Float,
        exifExposureSec: Double,
        exifIso: Int,
        exifEv: Double,
        exifDateTime: String?,
        session: LiveCameraSessionData,
        capabilities: CameraHardwareCapabilities,
        proSettings: ProCameraSettings
    ): CapturedExifMetadata {
        val focalMm = when {
            exif35mm > 0 && kotlin.math.abs(session.zoomRatio - 1.0f) < 0.08f -> exif35mm
            exif35mm > 0 -> (exif35mm * session.zoomRatio).roundToInt().coerceIn(10, 500)
            exifFocalPhysical > 0f -> CameraFormatters.compute35mmEquivalent(
                physicalFocalMm = exifFocalPhysical,
                sensorWidthMm = capabilities.sensorWidthMm,
                zoomRatio = session.zoomRatio
            )
            else -> session.focalMm35Equiv
        }

        val finalAperture = when {
            exifAperture > 0f -> exifAperture
            session.aperture > 0f -> session.aperture
            else -> capabilities.defaultAperture
        }

        val finalExposureNs = when {
            proSettings.shutterNsOverride != null -> proSettings.shutterNsOverride
            exifExposureSec > 0.0 -> (exifExposureSec * 1_000_000_000.0).toLong()
            else -> session.shutterNs
        }

        val finalIso = when {
            proSettings.isoOverride != null -> proSettings.isoOverride
            exifIso > 0 -> exifIso
            else -> session.iso
        }

        val finalEvStops = when {
            proSettings.isoOverride == null && proSettings.shutterNsOverride == null &&
                kotlin.math.abs(proSettings.evStops) > 0.01f -> proSettings.evStops
            !exifEv.isNaN() -> exifEv.toFloat()
            else -> session.evStops
        }

        val formattedTime = formatExifTimestamp(exifDateTime, session.captureTimestampMs)

        return CapturedExifMetadata(
            focalLengthMm = focalMm,
            focalDisplay = "${focalMm}mm",
            apertureDisplay = CameraFormatters.formatAperture(finalAperture),
            shutterDisplay = CameraFormatters.formatShutter(finalExposureNs),
            isoDisplay = "ISO $finalIso",
            evDisplay = CameraFormatters.formatEv(finalEvStops),
            timestampDisplay = formattedTime,
            rawIso = finalIso,
            rawExposureSec = finalExposureNs / 1_000_000_000.0,
            rawAperture = finalAperture,
            rawEvStops = finalEvStops
        )
    }

    fun formatExifTimestamp(exifDateTime: String?, fallbackMs: Long): String {
        if (!exifDateTime.isNullOrBlank()) {
            val parsed = runCatching {
                SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(exifDateTime.trim())
            }.getOrNull()
            if (parsed != null) {
                return SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(parsed)
            }
        }
        return SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(Date(fallbackMs))
    }

    fun writeEnrichedExifAttributes(destPath: String, meta: CapturedExifMetadata) {
        runCatching {
            val exif = ExifInterface(destPath)
            exif.setAttribute(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, meta.focalLengthMm.toString())
            exif.setAttribute(
                ExifInterface.TAG_F_NUMBER,
                String.format(Locale.US, "%.2f", meta.rawAperture)
            )
            exif.setAttribute(
                ExifInterface.TAG_EXPOSURE_TIME,
                String.format(Locale.US, "%.8f", meta.rawExposureSec)
            )
            exif.setAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, meta.rawIso.toString())
            exif.setAttribute(
                ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
                String.format(Locale.US, "%.2f", meta.rawEvStops)
            )
            exif.setAttribute(ExifInterface.TAG_SOFTWARE, "LeicaMod Android")
            exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            exif.saveAttributes()
        }
    }
}

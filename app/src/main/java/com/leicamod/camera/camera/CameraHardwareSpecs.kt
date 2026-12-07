package com.leicamod.camera.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import com.leicamod.camera.data.model.CameraFormatters
import com.leicamod.camera.data.model.CameraHardwareCapabilities
import com.leicamod.camera.data.model.FocalLensOption
import kotlin.math.roundToInt

object CameraHardwareSpecs {

    @OptIn(ExperimentalCamera2Interop::class)
    fun inspect(cameraInfo: CameraInfo): CameraHardwareCapabilities {
        val zoomState = cameraInfo.zoomState.value
        val minZoom = zoomState?.minZoomRatio ?: 1f
        val maxZoom = zoomState?.maxZoomRatio ?: 4f

        val characteristics = runCatching {
            Camera2CameraInfo.from(cameraInfo).let { c2Info ->
                c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                c2Info
            }
        }.getOrNull()

        val focalLengths = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
        )
        val apertures = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES
        )
        val sensorSize = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE
        )
        val isoRange = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
        )
        val exposureRange = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE
        )
        val evRange = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE
        )
        val evStep = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP
        )?.toFloat() ?: (1f / 3f)
        val minFocus = characteristics?.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
        ) ?: 10f

        val baseFocal = focalLengths?.firstOrNull() ?: 4.8f
        val sensorW = sensorSize?.width ?: 7.2f
        val equivMm = CameraFormatters.compute35mmEquivalent(baseFocal, sensorW, 1f)
        val defaultAperture = apertures?.firstOrNull() ?: 1.6f

        return CameraHardwareCapabilities(
            minZoomRatio = minZoom,
            maxZoomRatio = maxZoom,
            baseFocalLengthMm = baseFocal,
            sensorWidthMm = sensorW,
            baseEquivFocalMm = equivMm,
            defaultAperture = defaultAperture,
            isoMin = isoRange?.lower ?: 50,
            isoMax = isoRange?.upper ?: 6400,
            exposureMinNs = exposureRange?.lower ?: 125_000L,
            exposureMaxNs = exposureRange?.upper ?: 1_000_000_000L,
            evMinIndex = evRange?.lower ?: -6,
            evMaxIndex = evRange?.upper ?: 6,
            evStep = if (evStep > 0f) evStep else 1f / 3f,
            minFocusDistance = if (minFocus > 0f) minFocus else 10f
        )
    }

    fun availableLensOptions(
        capabilities: CameraHardwareCapabilities,
        isFrontCamera: Boolean
    ): List<FocalLensOption> {
        if (isFrontCamera) {
            return listOf(FocalLensOption.MAIN_1X)
        }
        val list = mutableListOf<FocalLensOption>()
        if (capabilities.minZoomRatio <= 0.75f) {
            list += FocalLensOption.ULTRA_WIDE
        }
        list += FocalLensOption.MAIN_1X
        if (capabilities.maxZoomRatio >= 2.0f) {
            list += FocalLensOption.TELE_2X
        }
        if (capabilities.maxZoomRatio >= 3.0f) {
            list += FocalLensOption.TELE_3X
        }
        if (capabilities.maxZoomRatio >= 5.0f) {
            list += FocalLensOption.TELE_5X
        }
        if (capabilities.maxZoomRatio >= 9.5f) {
            list += FocalLensOption.TELE_10X
        }
        return list
    }

    fun findUltraWideCameraId(context: Context): String? {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return runCatching {
            var mainFocal = Float.MAX_VALUE
            var widestId: String? = null
            var widestFocal = Float.MAX_VALUE
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (facing != CameraCharacteristics.LENS_FACING_BACK) continue
                val focal = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.firstOrNull() ?: continue
                if (mainFocal == Float.MAX_VALUE) mainFocal = focal
                if (focal < widestFocal) {
                    widestFocal = focal
                    widestId = id
                }
            }
            if (widestId != null && widestFocal < mainFocal * 0.78f) widestId else null
        }.getOrNull()
    }

    fun clampIsoStops(capabilities: CameraHardwareCapabilities): List<Int> {
        val filtered = CameraFormatters.standardIsoStops.filter {
            it in capabilities.isoMin..capabilities.isoMax
        }
        return filtered.ifEmpty {
            listOf(
                capabilities.isoMin,
                ((capabilities.isoMin + capabilities.isoMax) / 2),
                capabilities.isoMax
            ).distinct().sorted()
        }
    }

    fun clampShutterStops(capabilities: CameraHardwareCapabilities): List<Long> {
        val maxSelectableNs = maxOf(capabilities.exposureMaxNs, 30_000_000_000L)
        val filtered = CameraFormatters.standardShutterStopsNs.filter {
            it in capabilities.exposureMinNs..maxSelectableNs
        }
        return filtered.ifEmpty {
            listOf(
                capabilities.exposureMinNs,
                8_000_000L.coerceIn(capabilities.exposureMinNs, maxSelectableNs),
                30_000_000_000L
            ).distinct().sorted()
        }
    }

    fun evStopsRange(capabilities: CameraHardwareCapabilities): ClosedFloatingPointRange<Float> {
        val minStops = (capabilities.evMinIndex * capabilities.evStep * 10f).roundToInt() / 10f
        val maxStops = (capabilities.evMaxIndex * capabilities.evStep * 10f).roundToInt() / 10f
        return minStops.coerceAtLeast(-3.0f)..maxStops.coerceAtMost(3.0f)
    }
}

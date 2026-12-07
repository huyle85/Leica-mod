package com.leicamod.camera.camera

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.atan2

data class OrientationState(
    val rollDegrees: Float,
    val targetRotation: Int
)

@Composable
fun rememberOrientationMonitor(): OrientationState {
    val context = LocalContext.current
    val rollState = remember { mutableFloatStateOf(0f) }
    val rotationState = remember { mutableIntStateOf(Surface.ROTATION_0) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        var smoothedX = 0f
        var smoothedY = 9.8f
        val alpha = 0.16f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
                smoothedX = smoothedX + alpha * (event.values[0] - smoothedX)
                smoothedY = smoothedY + alpha * (event.values[1] - smoothedY)

                val angleRad = atan2(smoothedX.toDouble(), smoothedY.toDouble())
                val degrees = Math.toDegrees(angleRad).toFloat()
                rollState.floatValue = degrees

                rotationState.intValue = when {
                    degrees > 45f && degrees <= 135f -> Surface.ROTATION_270
                    degrees < -45f && degrees >= -135f -> Surface.ROTATION_90
                    degrees > 135f || degrees < -135f -> Surface.ROTATION_180
                    else -> Surface.ROTATION_0
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    return OrientationState(
        rollDegrees = rollState.floatValue,
        targetRotation = rotationState.intValue
    )
}

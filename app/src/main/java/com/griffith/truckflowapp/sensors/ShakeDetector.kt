package com.griffith.truckflowapp.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sqrt

// This sets the minimum acceleration needed to detect a shake.
private const val THRESHOLD = 15f

// I use this delay to prevent one shake from triggering multiple times.
private const val DEBOUNCE_MS = 1000L

// This function detects when the user shakes their device.
// I use the accelerometer to trigger an action when a shake is detected.
@Composable
fun rememberShakeDetector(onShake: () -> Unit) {

    // This gets the current Android context.
    val context = LocalContext.current

    // I use SensorManager to access the device's sensors.
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    // This gets the accelerometer if the device supports it.
    val accelerometer = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    // This keeps the callback updated without registering the listener again.
    val currentOnShake by rememberUpdatedState(onShake)

    // DisposableEffect manages the sensor listener while this composable is active.
    DisposableEffect(accelerometer) {

        // This checks whether the device has an accelerometer.
        if (accelerometer == null) {
            Log.d("ShakeDetector", "No accelerometer on this device")

            // No listener needs to be removed if the sensor is unavailable.
            onDispose { }

        } else {

            // I use this to track when the last shake was detected.
            var lastShakeAt = 0L

            // This listener receives updates from the accelerometer.
            val listener = object : SensorEventListener {

                // This function runs whenever the accelerometer provides new values.
                override fun onSensorChanged(event: SensorEvent?) {

                    // I ignore events that are not from the accelerometer.
                    if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

                    // These are the acceleration values for each axis.
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]

                    // I calculate the total acceleration using all three axes.
                    val magnitude = sqrt(x * x + y * y + z * z)

                    // This checks whether the movement is strong enough to count as a shake.
                    if (magnitude > THRESHOLD) {

                        val now = System.currentTimeMillis()

                        // I use a delay so the same shake is not detected repeatedly.
                        if (now - lastShakeAt > DEBOUNCE_MS) {

                            lastShakeAt = now

                            // This logs the detected shake for testing.
                            Log.d("ShakeDetector", "Shake detected, magnitude=$magnitude")

                            // This runs the action provided by the screen.
                            currentOnShake()
                        }
                    }
                }

                // No additional handling is needed when sensor accuracy changes.
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    // No action needed.
                }
            }

            // I register the listener to start receiving accelerometer readings.
            sensorManager.registerListener(
                listener,
                accelerometer,
                SensorManager.SENSOR_DELAY_UI
            )

            // I unregister the listener when the composable leaves the screen.
            // This prevents unnecessary sensor updates and battery usage.
            onDispose {
                sensorManager.unregisterListener(listener)
                Log.d("ShakeDetector", "Sensor unregistered")
            }
        }
    }
}

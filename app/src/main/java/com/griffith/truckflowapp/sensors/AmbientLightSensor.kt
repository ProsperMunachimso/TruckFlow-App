package com.griffith.truckflowapp.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

// This function reads the device's ambient light sensor.
// I use it to get the current light level in lux.
@Composable
fun rememberAmbientLightLux(): State<Float?> {

    // This gets the current Android context.
    val context = LocalContext.current

    // I use SensorManager to access the device's sensors.
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    // This gets the ambient light sensor if the device has one.
    val lightSensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    }

    // I use this state to store the latest light reading.
    // It remains null if no reading is available.
    val luxState = remember { mutableStateOf<Float?>(null) }

    // DisposableEffect manages the sensor listener while this composable is active.
    DisposableEffect(lightSensor) {

        // This checks whether the device supports the light sensor.
        if (lightSensor == null) {
            Log.d("AmbientLight", "No ambient light sensor on this device")

            // I still provide onDispose even when no sensor is available.
            onDispose {
                // No listener was registered, so nothing needs to be removed.
            }

        } else {

            // I use a listener to receive updates when the light level changes.
            val listener = object : SensorEventListener {

                // This function runs whenever the sensor provides a new reading.
                override fun onSensorChanged(event: SensorEvent?) {
                    if (event != null && event.sensor.type == Sensor.TYPE_LIGHT) {

                        // I store the light reading so the UI can react to changes.
                        luxState.value = event.values[0]

                        // This logs the current light level for testing.
                        Log.d("AmbientLight", "Lux: ${event.values[0]}")
                    }
                }

                // No additional handling is needed when sensor accuracy changes.
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    // No action needed.
                }
            }

            // I register the listener using SENSOR_DELAY_UI to receive updates.
            sensorManager.registerListener(
                listener,
                lightSensor,
                SensorManager.SENSOR_DELAY_UI
            )

            // I unregister the listener when the composable leaves the screen.
            // This prevents unnecessary sensor updates and battery usage.
            onDispose {
                sensorManager.unregisterListener(listener)
                Log.d("AmbientLight", "Sensor unregistered")
            }
        }
    }

    // This returns the light reading for other composables to use.
    return luxState
}

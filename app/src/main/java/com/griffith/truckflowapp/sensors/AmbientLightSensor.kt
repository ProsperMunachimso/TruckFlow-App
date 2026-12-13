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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// This function reads the device's ambient light sensor.
// I use the light reading to support automatic theme switching.
@Composable
fun rememberAmbientLightLux(
    enabled: Boolean = true
): State<Float?> {
    val context = LocalContext.current
    // Provides access to the lifecycle of the current Activity.
    val lifecycleOwner = LocalLifecycleOwner.current

    // I use SensorManager to access the device's sensors.
    val sensorManager = remember(context) {
        context.getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager
    }

    // Retrieves the ambient light sensor if the device supports it.
    val lightSensor = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    }

    // Stores the latest light reading in lux.
    // Null indicates that no reading is currently available.
    val luxState = remember {
        mutableStateOf<Float?>(null)
    }

    // Manages the listener when the theme mode or Activity lifecycle changes.
    DisposableEffect(
        sensorManager,
        lightSensor,
        enabled,
        lifecycleOwner
    ) {
        // Clears any previous reading when the effect restarts.
        luxState.value = null

        if (!enabled || lightSensor == null) {
            if (enabled && lightSensor == null) {
                Log.d(
                    "AmbientLight",
                    "No ambient light sensor on this device"
                )
            }
            // No listener is required when automatic mode is disabled or the device does not support the sensor.
            onDispose { }

        } else {
            // Prevents the same listener from being registered multiple times.
            var isRegistered = false
            val listener = object : SensorEventListener {

                // Updates the Compose state whenever a new light reading is received.
                override fun onSensorChanged(event: SensorEvent?) {
                    if (
                        event != null && event.sensor.type == Sensor.TYPE_LIGHT
                    ) {
                        luxState.value = event.values[0]
                        Log.d("AmbientLight", "Lux: ${event.values[0]}")
                    }
                }
                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int
                ) {
                    // No additional handling is required.
                }
            }

            // Registers the listener only if it is not already active.
            fun registerSensor() {
                if (!isRegistered) {
                    isRegistered = sensorManager.registerListener(
                        listener,
                        lightSensor,
                        SensorManager.SENSOR_DELAY_UI
                    )
                    Log.d(
                        "AmbientLight",
                        "Sensor registered: $isRegistered"
                    )
                }
            }

            // Stops sensor updates when they are no longer required.
            fun unregisterSensor() {
                if (isRegistered) {
                    sensorManager.unregisterListener(listener)
                    isRegistered = false
                    Log.d(
                        "AmbientLight",
                        "Sensor unregistered"
                    )
                }
            }

            // I observe the Activity lifecycle to avoid receiving unnecessary sensor updates while the app is in the background.
            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> registerSensor()
                    Lifecycle.Event.ON_PAUSE -> unregisterSensor()
                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
            // Registers the sensor immediately if the Activity is already active.
            if (
                lifecycleOwner.lifecycle.currentState
                    .isAtLeast(Lifecycle.State.RESUMED)
            ) {
                registerSensor()
            }
            // Removes both listeners when the composable leaves the composition or automatic theme switching is disabled.
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                unregisterSensor()
            }
        }
    }
    return luxState
}
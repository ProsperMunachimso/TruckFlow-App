package com.griffith.truckflowapp.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// Requests the user's location and converts the coordinates into a readable address.
// The returned lambda is called when the user taps the location button.
@SuppressLint("MissingPermission")
@Composable
fun rememberLocationPicker(
    onLocationPicked: (String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {

    // Provides access to Android system services and permissions.
    val context = LocalContext.current

    // Creates the fused location client once and reuses it during recomposition.
    val fusedClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    // Provides a coroutine scope for background tasks.
    val scope = rememberCoroutineScope()

    // Stores whether the app has permission to access the device's location.
    var permissionGranted by remember {
        mutableStateOf(hasLocationPermission(context))
    }

    // Handles the Android location permission request.
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->

        // Checks whether either precise or approximate location permission was granted.
        permissionGranted = results.values.any { it }

        if (!permissionGranted) {
            onError("Location permission denied — enter address manually")
        }
    }

    // Returns a function that can be called from the booking screen.
    return {
        if (!permissionGranted) {

            // Requests both precise and approximate location permissions.
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {

            // Retrieves the current location using balanced power accuracy.
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                null
            )
                .addOnSuccessListener { location ->

                    if (location != null) {

                        // Performs reverse geocoding on a background thread.
                        scope.launch {
                            val address = withContext(Dispatchers.IO) {
                                reverseGeocode(context, location)
                            } ?: formatLatLng(location)

                            // Sends the retrieved address back to the booking screen.
                            onLocationPicked(address)
                        }
                    } else {

                        // Displays an error if the device cannot determine its location.
                        onError("Could not determine location. Try again near a window.")
                    }
                }
                .addOnFailureListener { e ->

                    // Logs the error to help identify location retrieval problems.
                    Log.e("LocationHelper", "getCurrentLocation failed", e)

                    // Sends an error message back to the booking screen.
                    onError("Location error: ${e.message}")
                }
        }
    }
}

// Checks whether the app has permission to access precise or approximate location.
private fun hasLocationPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
}

// Converts the device's latitude and longitude into a readable address.
private fun reverseGeocode(context: Context, location: Location): String? {
    return try {

        // Creates a Geocoder using the device's default language and region.
        val geocoder = Geocoder(context, Locale.getDefault())

        // Retrieves the first address matching the supplied coordinates.
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(
            location.latitude,
            location.longitude,
            1
        )

        // Combines the available street, city and county details into one address.
        addresses?.firstOrNull()?.let { addr ->
            listOfNotNull(
                addr.thoroughfare,
                addr.locality,
                addr.adminArea
            )
                .distinct()
                .joinToString(", ")
                .ifBlank { null }
        }

    } catch (e: Exception) {

        // Logs the error and returns null so the coordinates can be used as a fallback.
        Log.e("LocationHelper", "Reverse geocode failed", e)
        null
    }
}

// Formats latitude and longitude when a readable address cannot be retrieved.
private fun formatLatLng(location: Location): String {
    return "%.4f, %.4f".format(
        Locale.getDefault(),
        location.latitude,
        location.longitude
    )
}

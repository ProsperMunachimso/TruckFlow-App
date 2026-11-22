
package com.griffith.truckflowapp.ui.theme

// This enum defines the different theme modes available in TruckFlow.
// I use it to control how the app switches between light and dark mode.
enum class ThemeMode(val label: String) {

    SYSTEM("System"),       // Follows the device's default theme.

    LIGHT("Light"),         // Keeps the app in light mode.

    DARK("Dark"),           // Keeps the app in dark mode.

    AUTO_AMBIENT("Ambient")  // Uses the ambient light sensor to change the theme.
}

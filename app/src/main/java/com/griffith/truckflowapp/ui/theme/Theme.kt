package com.griffith.truckflowapp.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.griffith.truckflowapp.sensors.rememberAmbientLightLux
import androidx.compose.runtime.setValue

// Defines the light thresholds used for automatic theme switching.
private const val DARK_THRESHOLD = 20f
private const val LIGHT_THRESHOLD = 40f

// This defines the colours used when the app is in dark mode.
private val DarkColorScheme = darkColorScheme(
    primary = AmberSecondary,
    onPrimary = NavyDark,
    secondary = AmberDark,
    onSecondary = NavyDark,
    tertiary = SteelTertiary,
    background = NavyDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    error = ErrorRed
)

// This defines the colours used when the app is in light mode.
private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    secondary = AmberSecondary,
    onSecondary = NavyDark,
    tertiary = SteelTertiary,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    error = ErrorRed
)

// This function applies the selected theme throughout TruckFlow.
// I also use the ambient light sensor to switch themes automatically.
@Composable
fun TruckFlowAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onAmbientLuxChanged: (Float?) -> Unit = {},
    content: @Composable () -> Unit
) {

    // This checks whether the device is currently using dark mode.
    val systemDark = isSystemInDarkTheme()

    // Checks whether automatic theme switching is enabled.
    val isAmbientEnabled = themeMode == ThemeMode.AUTO_AMBIENT

    // I only activate the light sensor when ambient mode is selected.
    val lux by rememberAmbientLightLux(
        enabled = isAmbientEnabled
    )

    // Stores the current automatic theme so it can be retained
    // when the light reading is between the two thresholds.
    var ambientDark by remember(themeMode) {
        mutableStateOf(systemDark)
    }

    // Updates the automatic theme whenever the light level changes.
    LaunchedEffect(lux, themeMode, systemDark) {
        if (isAmbientEnabled) {
            val currentLux = lux

            // I use hysteresis to prevent frequent theme switching when the surrounding light fluctuates.
            ambientDark = when {
                // Falls back to the system theme if no reading is available.
                currentLux == null -> systemDark
                // Switches to dark mode in low-light environments.
                currentLux < DARK_THRESHOLD -> true
                // Switches to light mode in brighter environments.
                currentLux > LIGHT_THRESHOLD -> false

                // Retains the current theme between the two thresholds.
                else -> ambientDark
            }
        }
    }

    // Shares the latest light reading with other parts of the application.
    // I will use this to display the live lux value in the Settings screen.
    LaunchedEffect(lux, isAmbientEnabled) {
        onAmbientLuxChanged(
            if (isAmbientEnabled) lux else null
        )
    }

    // This determines which theme to use based on the selected mode.
    val darkTheme = when (themeMode) {

        // This follows the device's theme setting.
        ThemeMode.SYSTEM -> systemDark

        // These allow the user to select a theme manually.
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true

        // Uses hysteresis to automatically switch themes based on ambient light.
        // Falls back to the system theme if no sensor reading is available.
        ThemeMode.AUTO_AMBIENT -> {
            if (lux == null) systemDark else ambientDark
        }
    }

    // This selects the appropriate colour scheme.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // I use LocalView to access the current Android window.
    val view = LocalView.current

    // This skips window updates when previewing the UI in Android Studio.
    if (!view.isInEditMode) {

        // I update the status bar to match the selected theme.
        SideEffect {
            val window = (view.context as? Activity)?.window // Safely retrieves the Activity associated with the current view.

            if (window != null) {
                // This changes the status bar background colour.
                window.statusBarColor = colorScheme.primary.toArgb()

                // I determine the icon colour using the brightness of
                // the status bar background rather than the theme mode.
                WindowCompat.getInsetsController(window, view)
                    .isAppearanceLightStatusBars = colorScheme.primary.luminance() > 0.5f
            }
        }
    }

    // This applies the selected colours and typography to the app.
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

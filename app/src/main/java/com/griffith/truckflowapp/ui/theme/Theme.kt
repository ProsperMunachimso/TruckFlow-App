package com.griffith.truckflowapp.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.griffith.truckflowapp.sensors.rememberAmbientLightLux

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
    content: @Composable () -> Unit
) {

    // This checks whether the device is currently using dark mode.
    val systemDark = isSystemInDarkTheme()

    // I read the current light level from the ambient light sensor.
    val lux by rememberAmbientLightLux()

    // This determines which theme to use based on the selected mode.
    val darkTheme = when (themeMode) {

        // This follows the device's theme setting.
        ThemeMode.SYSTEM -> systemDark

        // These allow the user to select a theme manually.
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true

        // I use the light sensor to switch to dark mode below 100 lux.
        // If no reading is available, the app follows the system theme.
        ThemeMode.AUTO_AMBIENT -> lux?.let { it < 100f } ?: systemDark
    }

    // This selects the appropriate colour scheme.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // I use LocalView to access the current Android window.
    val view = LocalView.current

    // This skips window updates when previewing the UI in Android Studio.
    if (!view.isInEditMode) {

        // I update the status bar to match the selected theme.
        SideEffect {
            val window = (view.context as Activity).window

            // This changes the status bar background colour.
            window.statusBarColor = colorScheme.primary.toArgb()

            // This adjusts the status bar icons for better visibility.
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = !darkTheme
        }
    }

    // This applies the selected colours and typography to the app.
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

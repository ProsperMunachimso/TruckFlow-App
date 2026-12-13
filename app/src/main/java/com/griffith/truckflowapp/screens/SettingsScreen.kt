package com.griffith.truckflowapp.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.ui.theme.ThemeMode
import java.util.Locale

// This function is for displaying the application's appearance settings.
// I reuse this screen across all three user roles so they can change their preferred theme.
// The selected theme is saved using DataStore through MainActivity.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    ambientLux: Float?,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onNavigateBack: () -> Unit
) {

    // I use Scaffold to provide a consistent layout with the other screens.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },

                // Returns the user to their respective dashboard.
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Go back"
                        )
                    }
                },

                // Uses the current theme colours so the app bar updates whenever the appearance changes.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // I use a scrollable Column to arrange the settings vertically.
        // This allows all options to remain accessible on smaller devices.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // This row introduces the appearance settings section.
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )

                // Provides spacing between the icon and the section heading.
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    // Briefly explains the purpose of the settings screen.
                    Text(
                        text = "Personalise your TruckFlow experience",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // I group the available theme options into a single card to keep related settings together.
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                // SelectableGroup identifies the theme options as a related selection group for accessibility services.
                Column(
                    modifier = Modifier.selectableGroup()
                ) {
                    // Allows TruckFlow to follow the device's appearance settings.
                    ThemeOptionRow(
                        title = "System default",
                        description = "Follow your device settings",
                        icon = Icons.Filled.PhoneAndroid,
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = {
                            onThemeModeChanged(ThemeMode.SYSTEM)
                        }
                    )

                    // Separates the individual theme options.
                    HorizontalDivider()

                    // Allows the user to permanently select light mode until they choose another appearance.
                    ThemeOptionRow(
                        title = "Light mode",
                        description = "Always use a light appearance",
                        icon = Icons.Filled.LightMode,
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = {
                            onThemeModeChanged(ThemeMode.LIGHT)
                        }
                    )

                    HorizontalDivider()

                    // Allows the user to select dark mode independently of the device settings and surrounding light.
                    ThemeOptionRow(
                        title = "Dark mode",
                        description = "Always use a dark appearance",
                        icon = Icons.Filled.DarkMode,
                        selected = themeMode == ThemeMode.DARK,
                        onClick = {
                            onThemeModeChanged(ThemeMode.DARK)
                        }
                    )

                    HorizontalDivider()

                    // Enables automatic theme switching using the ambient light sensor.
                    // The application theme handles the sensor registration and switching logic.
                    ThemeOptionRow(
                        title = "Automatic (Ambient)",
                        description = "Adapt to surrounding light levels",
                        icon = Icons.Filled.BrightnessAuto,
                        selected = themeMode == ThemeMode.AUTO_AMBIENT,
                        onClick = {
                            onThemeModeChanged(ThemeMode.AUTO_AMBIENT)
                        }
                    )
                }
            }
            // I only display sensor information when automatic mode is selected because the sensor is disabled in the other theme modes.
            if (themeMode == ThemeMode.AUTO_AMBIENT) {
                AmbientSensorCard(ambientLux = ambientLux)
            }

            // Informs the user that their preference is saved automatically without requiring a separate save button.
            Text(
                text = "Your appearance preferences are saved automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// This function is for displaying an individual theme option.
// I created a reusable composable to maintain a consistent layout and avoid repeating the same UI code for all four options.
@Composable
private fun ThemeOptionRow(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {

    // I make the entire row selectable rather than just the radio button.
    // This provides a larger touch area and makes selection easier.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,

                // Identifies the row as a radio button for accessibility services.
                role = Role.RadioButton
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Displays an icon representing the corresponding theme option.
        Icon(
            imageVector = icon,
            contentDescription = null,

            // Highlights the icon when its corresponding theme is selected.
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(28.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // I use weight to allow the text to occupy the remaining space
        // without pushing the radio button outside the row.
        Column(
            modifier = Modifier.weight(1f)
        ) {

            // Displays the name of the theme option.
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Explains how the corresponding theme mode behaves.
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Indicates whether this theme matches the currently saved preference.
        // I set onClick to null because the parent row already handles selection.
        RadioButton(
            selected = selected,
            onClick = null
        )
    }
}

// This function is for displaying the current ambient light sensor information.
// I receive the reading from the application theme instead of registering another sensor listener, which avoids unnecessary sensor usage.
@Composable
private fun AmbientSensorCard(
    ambientLux: Float?
) {
    // Retrieves the device's system appearance for the sensor fallback.
    val systemDark = isSystemInDarkTheme()

    // I compare the current background colour with the dark theme background to determine which appearance is currently applied.
    val isDarkAppearance = MaterialTheme.colorScheme.background == com.griffith.truckflowapp.ui.theme.NavyDark

    // Groups the sensor reading, current appearance and switching thresholds.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Displays the heading and icon for the ambient light sensor.
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.BrightnessAuto,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Ambient Light Sensor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Checks whether a sensor reading is currently available.
            // A null value means that a reading has not been received.
            if (ambientLux != null) {

                Text(
                    text = "Current light level",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Displays the live light reading alongside an appearance icon.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // I format the sensor reading to one decimal place to make the value easier to read.
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            "%.1f lux",
                            ambientLux
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Pushes the appearance icon to the opposite end of the row.
                    Spacer(modifier = Modifier.weight(1f))

                    // Displays a moon or sun icon depending on the applied theme.
                    Icon(
                        imageVector = if (isDarkAppearance) {
                            Icons.Filled.DarkMode
                        } else {
                            Icons.Filled.LightMode
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                HorizontalDivider()

                // Displays the actual appearance applied by the application.
                // This may remain unchanged when the reading is between the two thresholds because of hysteresis.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Current appearance",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = if (isDarkAppearance) "Dark" else "Light",
                        fontWeight = FontWeight.SemiBold
                    )
                }

            } else {

                // I display a fallback message while waiting for a sensor reading.
                // This also handles devices that do not have an ambient light sensor.
                Text(
                    text = "Waiting for a light reading. If the sensor is unavailable, TruckFlow follows the system theme.",
                    style = MaterialTheme.typography.bodyMedium
                )

                // Shows the system appearance used when no reading is available.
                Text(
                    text = if (systemDark) {
                        "System appearance: Dark"
                    } else {
                        "System appearance: Light"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Explains how the automatic theme switching feature works.
            Text(
                text = "Automatic switching",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            // Low light readings cause the application to switch to dark mode.
            Text(
                text = "Below 20 lux: Dark mode",
                style = MaterialTheme.typography.bodySmall
            )

            // I use a range between the two thresholds to prevent frequent theme switching when the light level fluctuates.
            Text(
                text = "20–40 lux: Retain current appearance",
                style = MaterialTheme.typography.bodySmall
            )
            // Higher light readings cause the application to switch to light mode.
            Text(
                text = "Above 40 lux: Light mode",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
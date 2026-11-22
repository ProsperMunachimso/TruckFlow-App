package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.model.UserRole
import com.griffith.truckflowapp.ui.theme.ThemeMode
import com.griffith.truckflowapp.ui.theme.TruckFlowAppTheme

// This screen allows users to select their role.
// I also added a button to switch between the different theme modes.
@Composable
fun RoleSelectionScreen(
    currentThemeMode: ThemeMode,
    onCycleThemeMode: () -> Unit,
    onRoleSelected: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {

    // I use Box to position the theme button separately from the role buttons.
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // This button displays the current theme and switches modes when clicked.
        Surface(
            onClick = onCycleThemeMode,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            // I use Row to display the theme icon and label side by side.
            Row(
                modifier = Modifier.padding(
                    horizontal = 12.dp,
                    vertical = 6.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Brightness6,
                    contentDescription = "Change theme",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))

                // This displays the currently selected theme mode.
                Text(
                    text = currentThemeMode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // This keeps the app title and role buttons centred on the screen.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // This displays the app name and slogan.
            Text(
                text = "TruckFlow",
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                text = "Trucks. Labour. Moving Forward.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(32.dp))

            // This allows the user to continue as a Client.
            Button(
                onClick = { onRoleSelected(UserRole.CLIENT) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue as Client")
            }

            Spacer(modifier = Modifier.height(12.dp))

            // This allows the user to continue as a Truck Owner.
            Button(
                onClick = { onRoleSelected(UserRole.OWNER) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue as Truck Owner")
            }

            Spacer(modifier = Modifier.height(12.dp))

            // This allows the user to continue as a Labourer.
            Button(
                onClick = { onRoleSelected(UserRole.LABOURER) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue as Labourer")
            }
        }
    }
}
// This preview displays the Role Selection screen using the default theme.
@Preview(showBackground = true)
@Composable
private fun RoleSelectionScreenPreview() {
    TruckFlowAppTheme {
        RoleSelectionScreen(
            currentThemeMode = ThemeMode.SYSTEM,
            onCycleThemeMode = {},
            onRoleSelected = {}
        )
    }
}

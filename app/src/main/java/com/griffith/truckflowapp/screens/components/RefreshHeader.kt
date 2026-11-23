package com.griffith.truckflowapp.screens.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.sensors.rememberShakeDetector

// This component displays the screen heading and refresh status.
// I use it to detect shakes and let each screen handle its own refresh.
@Composable
fun RefreshHeader(
    title: String,
    subtitle: String,
    lastRefreshedText: String,
    isRefreshing: Boolean,
    onShakeRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {

    // This detects a shake and calls the refresh function provided by the screen.
    rememberShakeDetector(onShake = onShakeRefresh)

    // I use Column to arrange the heading and refresh information vertically.
    Column(modifier = modifier) {

        // This displays the screen title.
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // This displays the description below the title.
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        // This row displays the current refresh status.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // I show this chip while the screen is refreshing.
            if (isRefreshing) {
                AssistChip(
                    onClick = { /* This chip is only for visual feedback. */ },
                    label = { Text("Refreshing…") },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            } else {

                // This displays the last refresh time and shake instruction.
                Text(
                    text = "Last refreshed: $lastRefreshedText · Shake to refresh",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.sensors.rememberShakeDetector
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// This component displays the screen title and last refresh time.
// I also use it to detect a shake and show refresh feedback.
@Composable
fun RefreshHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {

    // I use this state to store the time of the last refresh.
    var lastRefreshedText by remember {
        mutableStateOf(
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        )
    }

    // This tracks whether the refresh animation is active.
    var isRefreshing by remember { mutableStateOf(false) }

    // I use the shake detector to update the refresh time.
    rememberShakeDetector {

        // This records the current time when a shake is detected.
        lastRefreshedText = LocalTime.now()
            .format(DateTimeFormatter.ofPattern("HH:mm:ss"))

        // This shows the refreshing message.
        isRefreshing = true
    }

    // This displays the refreshing message for 800 milliseconds.
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(800)
            isRefreshing = false
        }
    }

    // I use Column to arrange the header information vertically.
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

        // This row displays the refresh status.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // I show a refreshing chip while the refresh is active.
            if (isRefreshing) {
                AssistChip(
                    onClick = { /* This chip is only used for feedback. */ },
                    label = { Text("Refreshing…") },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            } else {

                // This shows the last refresh time and shake instruction.
                Text(
                    text = "Last refreshed: $lastRefreshedText · Shake to refresh",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

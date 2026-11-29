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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.MockBookingRepository
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.screens.components.BookingStatusChip

// Displays jobs where clients have requested loading or unloading assistance.
// When a Labourer accepts a job, the shared booking repository is updated,
// allowing the Client dashboard to reflect the new booking status.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabourerDashboardScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Observe the shared booking list so this screen receives updates
    // whenever a booking is added or its details are changed.
    val bookings by MockBookingRepository.observeBookings()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Filter the bookings to show only jobs that need labour and are still pending.
    // remember avoids recalculating the list unless the observed bookings change.
    val availableJobs = remember(bookings) {
        bookings.filter {
            it.needsLabour &&
                    it.status == com.griffith.truckflowapp.model.BookingStatus.PENDING
        }
    }

    // Scaffold provides the main screen layout, including the app bar
    // and the content area displayed underneath it.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Labourer Dashboard") },

                // Return to the previous screen when the back button is pressed.
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },

                // Apply the app's primary colour to the app bar and its contents.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // Check whether there are any jobs available before displaying the list.
        if (availableJobs.isEmpty()) {
            // Display an empty-state message when no jobs match the filter.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {

                    // Indicates that there are currently no jobs to accept.
                    Icon(
                        imageVector = Icons.Filled.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "No jobs available right now",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Explains why the list is empty and when jobs will appear.
                    Text(
                        text = "Jobs appear here when clients request labour assistance.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {

            // LazyColumn displays the available jobs in a vertically scrollable list.
            // It composes items as they are needed rather than loading every card at once.
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Display the number of jobs currently available to the Labourer.
                item {
                    Column {
                        Text(
                            text = "${availableJobs.size} job${if (availableJobs.size == 1) "" else "s"} available",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Accept a job to confirm you will be there.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Create a separate card for each available booking.
                // The booking ID is used as the key to identify each item.
                items(availableJobs, key = { it.id }) { booking ->
                    LabourJobCard(
                        booking = booking,

                        // Pass the selected booking ID to the repository.
                        // The repository removes the labour requirement and confirms the job.
                        onAccept = {
                            MockBookingRepository.acceptLabourJob(booking.id)
                        }
                    )
                }
            }
        }
    }
}

// Displays the route, pickup date and status of a job.
// Also provides the Accept Job button for the Labourer.
@Composable
private fun LabourJobCard(
    booking: RecentBooking,
    onAccept: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        // Arrange the booking information vertically inside the card.
        Column(modifier = Modifier.padding(16.dp)) {

            // Show the labour requirement and current booking status.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Labour needed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Reuse the status chip to show the current booking status.
                BookingStatusChip(status = booking.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Display the pickup and delivery locations as a single route.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${booking.pickup} → ${booking.delivery}",
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Show the date when the booking is scheduled for pickup.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = booking.pickupDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Allow the Labourer to accept the job.
            // The supplied callback handles the repository update.
            Button(
                onClick = onAccept,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Accept Job")
            }
        }
    }
}

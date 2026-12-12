package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.screens.components.BookingStatusChip
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import kotlinx.coroutines.launch

// This screen is for displaying bookings assigned to the logged-in truck owner.
// It allows the owner to start a shipment and mark it as delivered.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerAssignmentsScreen(
    ownerId: String,
    onNavigateBack: () -> Unit
) {
    // Retrieves only the bookings assigned to the logged-in owner.
    // I use collectAsStateWithLifecycle so the UI updates when the booking status changes.
    val assignments by RepositoryProvider.bookings.observeAssignmentsForOwner(ownerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // I use a coroutine scope to perform database operations from the screen.
    val scope = rememberCoroutineScope()

    // Stores any error that occurs while updating the shipment status.
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Updates the selected booking to its next shipment status.
    fun advance(booking: RecentBooking, to: BookingStatus) {
        scope.launch {
            try {
                // Passes the booking ID, new status and owner ID to the repository.
                // The repository validates ownership and the status transition.
                RepositoryProvider.bookings.updateShipmentStatus(booking.id, to, ownerId)
            } catch (e: Exception) {
                // Stores the error message so it can be displayed to the owner.
                errorMessage = e.message
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Assignments") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // Displays an empty state when the owner has no assigned bookings.
        if (assignments.isEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Assignment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp)
                    )
                    Text(
                        "No assignments yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Bookings you win with a quote will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {

            // Displays the owner's assigned bookings in a scrollable list.
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Displays an error card if a shipment status update fails.
                if (errorMessage != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Text(
                                errorMessage!!,
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                // I use the booking ID as a unique key for each assignment.
                items(assignments, key = { it.id }) { booking ->
                    AssignmentCard(
                        booking = booking,

                        // Updates the selected booking when the owner presses its action button.
                        onAdvance = { to -> advance(booking, to) }
                    )
                }
            }
        }
    }
}

// This composable is for displaying an individual assignment, its current shipment status and the available action.
@Composable
private fun AssignmentCard(
    booking: RecentBooking,
    onAdvance: (BookingStatus) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {

            // Displays the booking ID alongside its current status.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(booking.id, style = MaterialTheme.typography.labelMedium)
                BookingStatusChip(status = booking.status)
            }

            Spacer(Modifier.height(6.dp))

            // Displays the pickup and delivery locations.
            Text(
                "${booking.pickup} → ${booking.delivery}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            // Displays the pickup date selected by the client.
            Text(
                booking.pickupDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(10.dp))

            // I display different actions depending on the current booking status.
            when (booking.status) {

                // Allows the owner to start a confirmed shipment.
                BookingStatus.CONFIRMED -> Button(
                    onClick = { onAdvance(BookingStatus.IN_TRANSIT) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start Delivery")
                }
                // Allows the owner to confirm that the shipment has reached its destination.
                BookingStatus.IN_TRANSIT -> Button(
                    onClick = { onAdvance(BookingStatus.DELIVERED) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mark Delivered")
                }

                // Displays a completion message instead of an action button.
                BookingStatus.DELIVERED -> Text(
                    "Delivered",
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
                // No actions are available for other booking statuses.
                else -> Unit
            }
        }
    }
}
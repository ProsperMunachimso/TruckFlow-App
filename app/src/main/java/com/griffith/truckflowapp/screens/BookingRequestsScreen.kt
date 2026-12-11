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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.screens.components.BookingStatusChip

// Displays the booking requests available to a Truck Owner.
// I retrieve the bookings from the Room repository.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingRequestsScreen(
    onNavigateBack: () -> Unit,
    onBookingClick: (String) -> Unit,
    onSubmitQuote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allBookings by RepositoryProvider.bookings.observeBookings()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // I only display pending bookings because these are still open for quotes.
    val bookings = remember(allBookings) {
        allBookings.filter { it.status == BookingStatus.PENDING }
    }

    // Scaffold provides the main screen structure, including the top app bar
    // and the content area displayed underneath it.
    Scaffold(
        // The top app bar remains visible while the booking list is displayed.
        topBar = {
            TopAppBar(
                // Displays the screen title.
                title = { Text("Booking Requests") },

                // Provides a back button to return to the previous screen.
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },

                // Uses the app's primary colour for the app bar.
                // The title and back icon use the matching onPrimary colour.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // Check whether there are any bookings to display.
        if (bookings.isEmpty()) {

            // Show an empty-state message when the repository has no bookings.
            // Box places the message in the centre of the available screen space.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {

                    // Assignment icon represents booking requests.
                    Icon(
                        imageVector = Icons.Filled.Assignment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Main message shown when no booking requests are available.
                    Text(
                        text = "No booking requests yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Gives the user an explanation of where future bookings will appear.
                    Text(
                        text = "New bookings will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {

            // LazyColumn displays the bookings in a scrollable list.
            // Only the items currently needed on screen are composed.
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding),

                // Adds spacing around the list content.
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),

                // Adds space between each booking card.
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Display the total number of bookings above the list.
                // The text changes between singular and plural automatically.
                item {
                    Text(
                        text = "${bookings.size} booking${if (bookings.size == 1) "" else "s"} awaiting your trucks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Create one booking card for every booking in the list.
                // Using the booking ID as the key helps Compose identify each item.
                items(bookings, key = { it.id }) { booking ->
                    BookingRequestCard(
                        booking = booking,
                        // Pass the selected booking ID to the navigation callback.
                        // The calling screen uses it to open the booking details.
                        onClick = { onBookingClick(booking.id) },

                        // Passes the selected booking ID to the quote submission screen.
                        onSubmitQuote = { onSubmitQuote(booking.id) }
                    )

                }
            }
        }
    }
}

// Reusable card that displays a summary of one booking request.
// Tapping the card allows the user to open its full details.
@Composable
private fun BookingRequestCard(
    booking: RecentBooking,
    onClick: () -> Unit,
    onSubmitQuote: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),

        // Runs the supplied callback when the user taps the card.
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        // Arrange the booking information vertically inside the card.
        Column(modifier = Modifier.padding(16.dp)) {

            // Display the booking reference and status on the same row.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shows the unique booking reference.
                Text(
                    text = booking.id,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Reuses the status component to show the current booking status.
                BookingStatusChip(status = booking.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Display the pickup and delivery locations together.
            Row(verticalAlignment = Alignment.CenterVertically) {

                // Location icon identifies the route information.
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Shows the starting point and destination of the booking.
                Text(
                    text = "${booking.pickup} → ${booking.delivery}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Display the scheduled pickup date below the route.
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

            Spacer(modifier = Modifier.height(12.dp))

            // Allows the owner to submit a quote for this booking.
            OutlinedButton(
                onClick = onSubmitQuote,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit Quote")
            }
            Spacer(modifier = Modifier.height(6.dp))
            // Place the View details prompt at the bottom-right of the card.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View details",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                // Arrow indicates that the card can be opened for more information.
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

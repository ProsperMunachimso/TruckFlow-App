package com.griffith.truckflowapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.screens.components.BookingStatusChip
import com.griffith.truckflowapp.ui.theme.TruckFlowAppTheme
import androidx.compose.runtime.getValue

// Activity responsible for displaying the details of a selected booking.
// It is kept as a separate Activity to demonstrate explicit Intent navigation.
class BookingDetailsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // I initialise the repositories before accessing the database.
        RepositoryProvider.initialize(applicationContext)

        // Get the booking ID passed through the explicit Intent.
        val bookingId = intent.getStringExtra(EXTRA_BOOKING_ID)

        setContent {
            TruckFlowAppTheme {

                // I observe bookings from Room to retrieve the selected booking.
                val bookings by RepositoryProvider.bookings.observeBookings()
                    .collectAsStateWithLifecycle(initialValue = emptyList())

                // Find the selected booking using its ID.
                val booking = if (bookingId != null) {
                    bookings.find { it.id == bookingId }
                } else {
                    bookings.firstOrNull()
                }

                BookingDetailsScreen(
                    booking = booking,
                    onNavigateBack = { finish() }
                )
            }
        }
    }

    companion object {
        // This key is used by the calling screen when passing the booking ID.
        const val EXTRA_BOOKING_ID = "bookingId"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingDetailsScreen(
    booking: RecentBooking?,
    onNavigateBack: () -> Unit
) {
    // Get the current Android context so the screen can launch Google Maps.
    val context = LocalContext.current

    // Scaffold provides the main screen structure, including the top app bar.
    // Scaffold provides the basic layout structure for the screen.
    // It separates the top app bar from the main content and handles screen insets.
    Scaffold(
        // The topBar is displayed at the top of the screen.
        topBar = {
            TopAppBar(
                // Sets the title displayed in the app bar.
                title = { Text("Booking Details") },

                // Adds a back button to the left side of the app bar.
                navigationIcon = {
                    IconButton(
                        // Calls onNavigateBack when the user taps the back button.
                        onClick = onNavigateBack
                    ) {
                        Icon(
                            // Displays an arrow pointing backwards.
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },

                // Applies the application's primary colour to the app bar.
                // The title and back icon use the corresponding onPrimary colour.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // Scaffold provides padding so the main content does not overlap the app bar.
        // This padding is applied to the content further down the screen.

        // Check whether a booking was successfully retrieved.
        if (booking == null) {

            // Show a message instead of the booking details if no booking exists.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Booking not found",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "The booking may have been removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {

            // Display the booking information in a vertically scrollable layout.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Show the booking reference alongside its current status.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = booking.id,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Reuse the status component to display the booking status.
                    BookingStatusChip(status = booking.status)
                }

                // Display the pickup address.
                // Tapping the card opens driving directions to the pickup location.
                TappableAddressCard(
                    label = "Pickup",
                    address = booking.pickup,
                    onTap = { openInMaps(context, booking.pickup) }
                )

                // Display the delivery address.
                // Tapping the card opens driving directions to the delivery location.
                TappableAddressCard(
                    label = "Delivery",
                    address = booking.delivery,
                    onTap = { openInMaps(context, booking.delivery) }
                )

                // Display the date on which the booking is scheduled for pickup.
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Pickup date",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = booking.pickupDate,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

// Reusable card for displaying an address that the user can tap.
// The onTap parameter determines what happens when the card is clicked.
@Composable
private fun TappableAddressCard(
    label: String,
    address: String,
    onTap: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onTap,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Location icon identifies the address section.
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(12.dp))

            // weight(1f) allows the address text to use the available space.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            // Indicates that tapping the card will open another app or page.
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = "Open in Maps",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// Opens Google Maps and requests driving directions to the selected address.
private fun openInMaps(context: Context, address: String) {

    // Encode the address to make it safe to include in the URL.
    // This handles spaces, commas and other special characters.
    val encodedAddress = Uri.encode(address)

    // Build the Google Maps Directions URL.
    // travelmode=driving requests directions suitable for a truck journey.
    val uri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1" +
                "&destination=$encodedAddress" +
                "&travelmode=driving"
    )

    // ACTION_VIEW tells Android to open the URL in an app that can handle it.
    val intent = Intent(Intent.ACTION_VIEW, uri)

    try {
        // Launch Google Maps if installed, or a supported browser otherwise.
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {

        // Inform the user if Android cannot find an app to open the directions.
        Toast.makeText(
            context,
            "Unable to open Maps",
            Toast.LENGTH_SHORT
        ).show()
    }
}

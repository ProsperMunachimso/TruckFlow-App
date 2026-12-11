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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.screens.components.BookingStatusChip
import com.griffith.truckflowapp.screens.components.RefreshHeader
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.RepositoryProvider.bookings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.Button

// This enum class is for defining the two tabs on the My Bookings screen.
enum class BookingTab(val title: String) {
    UPCOMING("Upcoming"),
    PAST("Past")
}

// I used these statuses to identify which bookings are still active.
private val upcomingStatuses = setOf(
    BookingStatus.PENDING,
    BookingStatus.CONFIRMED,
    BookingStatus.IN_TRANSIT
)

// This screen is for displaying all the client's bookings.
// I used two tabs to separate upcoming bookings from past bookings.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToTrackShipment: (String) -> Unit,
    onNavigateToViewQuotes: (String) -> Unit,
    userId: String,
    modifier: Modifier = Modifier
) {

    // I retrieve only the bookings belonging to the logged-in client.
    val bookings by RepositoryProvider.bookings.observeBookingsByClient(userId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val scope = rememberCoroutineScope()

    // I used remember to keep track of the selected tab.
    // The Upcoming tab is selected when the screen first opens.
    var selectedTab by remember { mutableStateOf(BookingTab.UPCOMING) }

    // This stores the time when the bookings were last refreshed.
    var lastRefreshedText by remember {
        mutableStateOf(
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        )
    }

    // This tracks whether a refresh is currently in progress.
    var isRefreshing by remember { mutableStateOf(false) }

    // I use a short delay to simulate the refresh process.
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(800)
            isRefreshing = false
        }
    }

    // I filter bookings based on their current status.
    val upcoming = remember(bookings) {
        bookings.filter { it.status in upcomingStatuses }
    }

    val past = remember(bookings) {
        bookings.filter { it.status !in upcomingStatuses }
    }

    // Display bookings based on the tab selected by the user.
    val visibleBookings = if (selectedTab == BookingTab.UPCOMING) upcoming else past

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Bookings") },

                // This button returns the user to the previous screen.
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },

                // I used the app's primary colours for the top bar.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // I use RefreshHeader to display the booking heading and refresh status.
            RefreshHeader(
                title = "My Bookings",
                subtitle = "All your shipments in one place.",
                lastRefreshedText = lastRefreshedText,
                isRefreshing = isRefreshing,
                onShakeRefresh = {
                    // This prevents multiple refreshes from running at the same time.
                    if (!isRefreshing) {
                        isRefreshing = true
                        scope.launch {
                            try {
                                // I call the repository's refresh function for future backend integration.
                                RepositoryProvider.bookings.refresh()
                                // This updates the time when the bookings were last refreshed.
                                lastRefreshedText = SimpleDateFormat(
                                    "HH:mm:ss", Locale.getDefault()
                                ).format(Date())

                            } finally {
                                // This resets the refresh status even if an error occurs.
                                isRefreshing = false
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            // I used TabRow to let users switch between upcoming and past bookings.
            // Each tab also displays the number of bookings.
            TabRow(selectedTabIndex = selectedTab.ordinal) {
                Tab(
                    selected = selectedTab == BookingTab.UPCOMING,
                    onClick = { selectedTab = BookingTab.UPCOMING },
                    text = {
                        Text("${BookingTab.UPCOMING.title} (${upcoming.size})")
                    }
                )

                Tab(
                    selected = selectedTab == BookingTab.PAST,
                    onClick = { selectedTab = BookingTab.PAST },
                    text = {
                        Text("${BookingTab.PAST.title} (${past.size})")
                    }
                )
            }

            // Show a message if there are no bookings in the selected tab.
            if (visibleBookings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Display a different message for each tab.
                        Text(
                            text = if (selectedTab == BookingTab.UPCOMING) {
                                "No upcoming bookings"
                            } else {
                                "No past bookings yet"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = if (selectedTab == BookingTab.UPCOMING) {
                                "Tap 'Book a Truck' on the dashboard to create one."
                            } else {
                                "Completed and cancelled bookings will appear here."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {

                // I used LazyColumn to display the bookings in a scrollable list.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // Create a booking card for each booking in the selected tab.
                    items(visibleBookings, key = { it.id }) { booking ->
                        BookingHistoryCard(
                            booking = booking,

                            // Only allow tracking for bookings that are still active.
                            onTrack = if (booking.status in upcomingStatuses) {
                                { onNavigateToTrackShipment(booking.id) }
                            } else {
                                null
                            },
                            // I only allow clients to view and respond to quotes while their booking is still pending.
                            onViewQuotes = if (booking.status == BookingStatus.PENDING) {
                                { onNavigateToViewQuotes(booking.id) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}

// This function is for displaying the details of an individual booking.
// I used a Card to group the booking ID, route, date and status together.
@Composable
private fun BookingHistoryCard(
    booking: RecentBooking,
    onTrack: (() -> Unit)?,
    onViewQuotes: (() -> Unit)?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Display the booking ID and status side by side.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.id,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // I reused BookingStatusChip to keep the status design consistent.
                BookingStatusChip(status = booking.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Show the pickup and delivery locations.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${booking.pickup} → ${booking.delivery}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Display the pickup date with a calendar icon.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = booking.pickupDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Displays the View Quotes button for pending bookings.
            // I use this to allow clients to review offers from truck owners.
            if (onViewQuotes != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onViewQuotes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.End)
                ) {
                    Text("View Quotes")
                }
            }

            // Only show the Track button when tracking is available.
            if (onTrack != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onTrack,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Track")
                }
            }
        }
    }
}

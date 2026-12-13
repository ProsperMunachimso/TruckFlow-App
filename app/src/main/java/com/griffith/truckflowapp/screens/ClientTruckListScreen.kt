package com.griffith.truckflowapp.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import com.griffith.truckflowapp.ui.theme.TruckFlowAppTheme
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.DashboardMetrics
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.screens.components.BookingStatusChip
import com.griffith.truckflowapp.screens.components.MetricCard
import com.griffith.truckflowapp.screens.components.RefreshHeader
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api

// Main client dashboard adapted from the existing TruckFlow React dashboard.
// It keeps the same general information hierarchy: greeting, summary metrics,
// common actions, and recent bookings. The desktop booking table becomes a vertical
// list of cards because a full-width table is difficult to read on a phone.
// I retrieve bookings from Room and calculate the dashboard metrics dynamically.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientTruckListScreen(
    onNavigateToCreateBooking: () -> Unit,
    onNavigateToTrackShipment: (String) -> Unit,
    onNavigateToMyBookings: () -> Unit,
    onNavigateToInvoices: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit,
    userName: String,
    userId: String,
    modifier: Modifier = Modifier
) {
    // The Android Context is required to launch external apps and Activities from Compose button click handlers.
    val context = LocalContext.current

    // I use the logged-in client's ID to retrieve only their bookings.
    // Room automatically updates the dashboard whenever their bookings change.
    val bookings by RepositoryProvider.bookings.observeBookingsByClient(userId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Retrieves the total amount the client has paid towards their invoices.
    val totalPaidCents by RepositoryProvider.invoices.observeTotalPaidForClient(userId)
        .collectAsStateWithLifecycle(initialValue = 0L)

    // Retrieves the client's remaining unpaid invoice balance.
    val outstandingCents by RepositoryProvider.invoices.observeOutstandingForClient(userId)
        .collectAsStateWithLifecycle(initialValue = 0L)

    // I calculate the dashboard metrics using bookings and financial data stored in Room.
    // The metrics are recalculated whenever bookings or invoice balances change.
    val metrics = remember(bookings, totalPaidCents, outstandingCents) {
        DashboardMetrics(

            // Counts bookings that are still active.
            activeShipments = bookings.count {
                it.status == BookingStatus.PENDING ||
                        it.status == BookingStatus.CONFIRMED ||
                        it.status == BookingStatus.IN_TRANSIT
            },

            // Counts bookings that have been delivered.
            completedDeliveries = bookings.count {
                it.status == BookingStatus.DELIVERED
            },

            // Counts labour requests that have not yet been accepted by a labourer.
            // I include both pending and confirmed bookings because either can require labour.
            labourRequestsPending = bookings.count {
                it.needsLabour && it.acceptedByLabourerId == null &&
                        (it.status == BookingStatus.PENDING || it.status == BookingStatus.CONFIRMED)
            },

            // Converts the total amount paid from cents to euros.
            totalSpend = totalPaidCents / 100.0,

            // Converts the outstanding invoice balance from cents to euros.
            outstandingBalance = outstandingCents / 100.0
            )
    }

    // This stores the time when the bookings were last refreshed.
    var lastRefreshedText by remember {
        mutableStateOf(
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        )
    }

    // This tracks whether a refresh is currently in progress.
    var isRefreshing by remember { mutableStateOf(false) }

    // I use a coroutine scope to refresh bookings without blocking the UI.
    val scope = rememberCoroutineScope()

    // This tracks the currently selected booking status.
    var selectedFilter by remember { mutableStateOf<BookingStatus?>(null) }

    // I filter the bookings based on the selected status.
    val visibleBookings = if (selectedFilter == null) {
        bookings
    } else {
        bookings.filter { it.status == selectedFilter }
    }

    // I use Scaffold to provide a top application bar while keeping the dashboard content vertically scrollable.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TruckFlow") },

                // Displays the logout action in the top-right corner.
                actions = {
                    // Opens the shared Settings screen so the client can change their appearance.
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings"
                        )
                    }

                    // Clears the client's session and returns them to the login screen.
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout"
                        )
                    }
                },

                // I use the application theme to keep the top bar
                // consistent with the rest of the dashboard.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // I use LazyColumn to display the dashboard content
        // and compose list items as needed.
        LazyColumn(
            modifier = modifier
                .fillMaxSize()

                // Prevents the dashboard content from overlapping the top bar.
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // First list item: screen title and explanatory subtitle.
            // MaterialTheme typography and colours keep this header consistent
            // with the shared styles defined in the theme package.
            // This displays the dashboard heading and last refresh time.
            // I use RefreshHeader to detect shakes and show refresh feedback.
            // This displays the dashboard heading and refresh status.
            // I use the shake gesture to fetch updated bookings from the repository.
            item {
                RefreshHeader(
                    title = "Dashboard",
                    subtitle = "Welcome back, $userName! Here's an overview of your operations.",
                    lastRefreshedText = lastRefreshedText,
                    isRefreshing = isRefreshing,
                    onShakeRefresh = {

                        // This prevents multiple refreshes from running at the same time.
                        if (!isRefreshing) {
                            isRefreshing = true
                            scope.launch {
                                try {
                                    // I keep the refresh function for future backend integration.
                                    // Room automatically updates the bookings when data changes.
                                    RepositoryProvider.bookings.refresh()

                                    // This updates the last refresh timestamp.
                                    lastRefreshedText = SimpleDateFormat(
                                        "HH:mm:ss", Locale.getDefault()
                                    ).format(Date())

                                } finally {
                                    // This resets the refresh status when the operation ends.
                                    isRefreshing = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            // Dashboard statistics are displayed in a 2-by-2 arrangement instead of the wider desktop layout.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { // Each Row contains two reusable MetricCards.
                        MetricCard(
                            icon = Icons.Filled.LocalShipping,
                            value = metrics.activeShipments.toString(),
                            label = "Active Shipments",
                            iconTint = MaterialTheme.colorScheme.primary,
                            caption = "Current Bookings",
                            modifier = Modifier.weight(1f) // I used Modifier.weight(1f) to give both cards an equal share of available width.
                            // while the spacing prevents the cards from touching.
                        )
                        MetricCard(
                            icon = Icons.Filled.CheckCircle,
                            value = metrics.completedDeliveries.toString(),
                            label = "Completed",
                            iconTint = SuccessGreen,
                            caption = "Delivered bookings",
                            modifier = Modifier.weight(1f) // I used Modifier.weight(1f) to give both cards an equal share of available width.
                            // while the spacing prevents the cards from touching.
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { // Each Row contains two reusable MetricCards.
                        MetricCard(
                            icon = Icons.Filled.PersonAdd,
                            value = metrics.labourRequestsPending.toString(),
                            label = "Labour Requests",
                            iconTint = MaterialTheme.colorScheme.secondary,
                            caption = "Awaiting labour",
                            modifier = Modifier.weight(1f)// I used Modifier.weight(1f) to give both cards an equal share of available width.
                            // while the spacing prevents the cards from touching.
                        )
                        MetricCard(
                            icon = Icons.Filled.AttachMoney,
                            value = "€%.2f".format(Locale.US, metrics.totalSpend),
                            label = "Total Spend",
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            caption = "Total Payments",
                            modifier = Modifier.weight(1f)// I used Modifier.weight(1f) to give both cards an equal share of available width.
                            // while the spacing prevents the cards from touching.
                        )
                    }
                        // Displays the total amount the client still owes across their invoices.
                        MetricCard(
                            icon = Icons.Filled.AccountBalanceWallet,
                            value = "€%.2f".format(Locale.US, metrics.outstandingBalance),
                            label = "Outstanding Balance",
                            // Changes the icon colour depending on whether the client owes money.
                            iconTint = if (metrics.outstandingBalance > 0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                SuccessGreen
                            },
                            // Displays a caption based on the client's outstanding balance.
                            caption = if (metrics.outstandingBalance > 0) {
                                "Awaiting payment"
                            } else {
                                "No outstanding payments"
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

            // Separate dashboard sections visually without adding another large heading.
            item { HorizontalDivider() }

            // This section displays the main actions available to the client.
            // Clients can create bookings, request labour and view their invoices.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    // Primary action visually emphasised using a filled Button.
                    Button(
                        onClick = onNavigateToCreateBooking,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AddCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Book a Truck")
                    }
                    // This button is for the labour assistance becase client's can request for laboour.
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(
                                context,
                                "Request labour — included in the booking form",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Assignment, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Request Labour")
                    }
                    // Opens the client's invoices so they can view charges, payment history and outstanding balances.
                    OutlinedButton(
                        onClick = { onNavigateToInvoices() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Receipt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("My Invoices")
                    }
                }
            }

            // Separate dashboard sections visually without adding another large heading.
            item { HorizontalDivider() }

            // Recent bookings heading uses a title style for hierarchy and a smaller
            // subtitle to explain what information the list contains.
            item {
                Column {
                    Text(
                        text = "Recent Bookings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Your latest shipment activities",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedFilter == null,
                                onClick = { selectedFilter = null },
                                label = { Text("All") }
                            )
                        }
                        items(BookingStatus.entries) { status ->
                            FilterChip(
                                selected = selectedFilter == status,
                                onClick = { selectedFilter = status },
                                label = { Text(status.label) }
                            )
                        }
                    }
                }
            }

            // Display an empty-state message if there are no bookings.
            if (visibleBookings.isEmpty()) {
                item {
                    Text(
                        text = if (selectedFilter == null) { //Checks to see if there have been bookings made in the past
                            "No bookings yet. Tap 'Book a Truck' to create one."
                        } else {
                            "No ${selectedFilter?.label} bookings."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(visibleBookings) { booking ->
                    RecentBookingCard(
                        booking = booking,
                        onTrack = onNavigateToTrackShipment
                    ) // This creates a reusable RecentBookingCard for each entry.
                }
            }

            // Opens the client's full booking history.
            item {
                OutlinedButton(
                    onClick = { onNavigateToMyBookings() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    Text("View All Bookings")
                }
            }
        } // Closes LazyColumn
    } // Closes Scaffold
} // Closes ClientTruckListScreen

// Reusable recent-booking card, adapted from one row of the React bookings table.
// The first row shows the booking reference and a coloured status indicator.
// Route and pickup date are stacked underneath for easier reading on mobile.
// The Track button opens the tracking screen using the selected booking's ID.
@Composable
private fun RecentBookingCard(booking: RecentBooking, onTrack: (String) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Place the icon and numeric value on opposite sides of the card.
            // SpaceBetween uses the available width rather than fixed offsets.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.id,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Render the booking status with a consistent reusable chip.
                BookingStatusChip(status = booking.status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${booking.pickup} → ${booking.delivery}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = booking.pickupDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onTrack(booking.id) },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Track")
            }
        }
    }
}

// Android Studio preview renders the dashboard with the shared TruckFlow theme.
// This helps inspect spacing and colours without launching the full application.
// It does not verify navigation, Intents, or runtime interaction behaviour.
@Preview(showBackground = true)
@Composable
private fun ClientTruckListScreenPreview() {
    TruckFlowAppTheme {
        ClientTruckListScreen(
            onNavigateToCreateBooking = {},
            onNavigateToTrackShipment = {},
            onNavigateToMyBookings = {},
            onNavigateToInvoices = {},
            onNavigateToSettings = {},
            onLogout = {},
            userName = "",
            userId = ""
        )
    }
}
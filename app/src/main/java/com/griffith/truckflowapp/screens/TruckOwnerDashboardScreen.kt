package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.griffith.truckflowapp.model.OwnerMetrics
import com.griffith.truckflowapp.model.Truck
import com.griffith.truckflowapp.screens.components.MetricCard
import com.griffith.truckflowapp.screens.components.RefreshHeader
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import com.griffith.truckflowapp.ui.theme.TruckFlowAppTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.BookingStatus
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import java.util.Calendar

// This function displays the Truck Owner dashboard.
// It shows the owner's statistics, quick actions and truck listings.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruckOwnerDashboardScreen(
//    onNavigateBack: () -> Unit,
    onNavigateToAddTruck: () -> Unit,
    onNavigateToMyTrucks: () -> Unit,
    onNavigateToBookingRequests: () -> Unit,
    onNavigateToMyQuotes: () -> Unit,
    onNavigateToInvoices: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit,
    userName: String,
    userId: String,
    modifier: Modifier = Modifier
) {
    // I retrieve only the trucks belonging to the logged-in truck owner.
    // The dashboard automatically updates when their trucks are added or modified.
    val trucks by RepositoryProvider.trucks.observeTrucksByOwner(userId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // I observe bookings from Room to calculate the owner's booking statistics.
    val bookings by RepositoryProvider.bookings.observeBookings()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // I calculate the start of the current month to retrieve monthly revenue.
    val monthStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // Retrieves the total payments received by the owner since the start of the month.
    val monthlyRevenueCents by RepositoryProvider.payments
        .observeRevenueForOwnerSince(userId, monthStart)
        .collectAsStateWithLifecycle(initialValue = 0L)

    // Retrieves the total amount clients still owe the truck owner.
    val outstandingCents by RepositoryProvider.invoices
        .observeOutstandingForOwner(userId)
        .collectAsStateWithLifecycle(initialValue = 0L)

    // I calculate the owner's dashboard metrics using fleet, booking and financial data.
    // The metrics are recalculated whenever any of these values change.
    val metrics = remember(trucks, bookings, monthlyRevenueCents, outstandingCents, userId) {
        OwnerMetrics(
            // Counts all trucks stored in the database.
            myTrucks = trucks.size,

            // Counts booking requests that are awaiting confirmation.
            bookingRequests = bookings.count {
                it.status == BookingStatus.PENDING
            },

            // Counts active bookings assigned to the logged-in truck owner.
            activeBookings = bookings.count {
                it.assignedOwnerId == userId && (it.status == BookingStatus.CONFIRMED || it.status == BookingStatus.IN_TRANSIT)
            },
            // Converts the monthly payments received from cents to euros.
            monthlyRevenue = monthlyRevenueCents / 100.0,
            // Converts the outstanding invoice balance from cents to euros.
            outstandingBalance = outstandingCents / 100.0
        )
    }

    // This stores the time when the dashboard was last refreshed.
    var lastRefreshedText by remember {
        mutableStateOf(
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        )
    }

    // This tracks whether a refresh is currently in progress.
    var isRefreshing by remember { mutableStateOf(false) }

    // I use a short delay to simulate the refresh until the backend is connected.
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(800)
            isRefreshing = false
        }
    }

    // Scaffold provides the main layout and the top navigation bar.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Truck Owner") },
                // Displays the settings and logout actions in the top-right corner.
                actions = {
                    // Allows the truck owner to access the application's appearance settings.
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings"
                        )
                    }

                    // Clears the owner's session and returns them to the login screen.
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout"
                        )
                    }
                },

                // I used the app's primary colours for the top bar.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // I used LazyColumn to make the dashboard scrollable.
        // The padding keeps the content away from the edges and top bar.
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Displays the dashboard heading and welcome message.
            // This displays the fleet heading and refresh status.
            // I use RefreshHeader to detect shakes and show refresh feedback.
            item {
                RefreshHeader(
                    title = "My Fleet",
                    subtitle = "Welcome back, $userName! Here's how your trucks are doing.",
                    lastRefreshedText = lastRefreshedText,
                    isRefreshing = isRefreshing,
                    onShakeRefresh = {

                        // This prevents multiple refreshes from running at the same time.
                        if (!isRefreshing) {
                            isRefreshing = true

                            // This updates the last refresh time.
                            lastRefreshedText = SimpleDateFormat(
                                "HH:mm:ss", Locale.getDefault()
                            ).format(Date())
                        }
                    },
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            // I used the reusable MetricCard to display four statistics.
            // The cards are arranged in two rows with equal spacing.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    // The first row displays the truck count and booking requests.
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard(
                            icon = Icons.Filled.LocalShipping,
                            value = metrics.myTrucks.toString(),
                            label = "My Trucks",
                            iconTint = MaterialTheme.colorScheme.primary,
                            caption = "All listings",
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            icon = Icons.Filled.Assignment,
                            value = metrics.bookingRequests.toString(),
                            label = "Requests",
                            iconTint = MaterialTheme.colorScheme.secondary,
                            caption = "Open for quotes",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // The second row displays active bookings and monthly revenue.
                    // weight(1f) gives both cards equal space in the row.
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard(
                            icon = Icons.Filled.CheckCircle,
                            value = metrics.activeBookings.toString(),
                            label = "Active",
                            iconTint = SuccessGreen,
                            caption = "In progress",
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            icon = Icons.Filled.AttachMoney,
                            value = "€%.2f".format(Locale.US, metrics.monthlyRevenue),
                            label = "Revenue",
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            caption = "This month",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Displays the total amount clients still owe the truck owner.
                    MetricCard(
                        icon = Icons.Filled.AccountBalanceWallet,
                        value = "€%.2f".format(Locale.US, metrics.outstandingBalance),
                        label = "Outstanding Balance",
                        // Changes the icon colour depending on whether payments are outstanding.
                        iconTint = if (metrics.outstandingBalance > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            SuccessGreen
                        },
                        caption = if (metrics.outstandingBalance > 0) {
                            "Awaiting client payments"
                        } else {
                            "No outstanding payments"
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // I used a divider to separate the statistics from the actions.
            item { HorizontalDivider() }

            // These buttons allow the owner to add trucks, view listings
            // and manage incoming booking requests.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    // This is the main action for adding a new truck.
                    Button(
                        onClick = onNavigateToAddTruck,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.AddCircle,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add New Truck")
                    }

                    // Opens the screen showing all the owner's trucks.
                    OutlinedButton(
                        onClick = onNavigateToMyTrucks,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.LocalShipping,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View My Trucks")
                    }

                    // Opens the booking requests screen.
                    OutlinedButton(
                        onClick = onNavigateToBookingRequests,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.Assignment,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Booking Requests")
                    }

                    // Opens the screen where owners can view, revise and withdraw their quotes.
                    OutlinedButton(
                        onClick = onNavigateToMyQuotes,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.Assignment,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("My Quotes")
                    }

                    // Opens the owner's assigned bookings where they can start shipments and mark them as delivered.
                    OutlinedButton(
                        onClick = onNavigateToAssignments,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.LocalShipping,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("My Assignments")
                    }

                    // Opens the invoice screen where owners can generate invoices, view payment history and monitor outstanding balances.
                    OutlinedButton(
                        onClick = onNavigateToInvoices,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.Receipt,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Invoices")
                    }
                }
            }

            item { HorizontalDivider() }

            // Displays the heading for the truck listings section.
            item {
                Column {
                    Text(
                        text = "My Trucks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Your current listings",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // I used items() to create a preview card for each truck.
            // LazyColumn handles displaying the cards as the user scrolls.
            // I use the truck ID as a unique key for each truck card.
            items(trucks, key = { it.id }) { truck ->
                TruckPreviewCard(truck = truck)
            }
        }
    }
}

// This function displays a summary of an individual truck.
// It shows the truck type, capacity, daily price and availability.
@Composable
private fun TruckPreviewCard(truck: Truck) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        // I used a Column to arrange the truck information vertically.
        Column(modifier = Modifier.padding(14.dp)) {

            // This Row places the truck details and availability status
            // on opposite sides of the card.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {

                    // Displays the truck icon beside its type.
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = truck.type,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Displays whether the truck is available for booking.
                TruckAvailabilityChip(isAvailable = truck.isAvailable)
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Displays the truck's capacity in kilograms.
            Text(
                text = "${truck.capacityKg} kg capacity",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Displays the truck's daily rental price.
            Text(
                text = "€${truck.pricePerDay.toInt()}/day",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// This function displays the availability status of a truck.
// I used different colours to distinguish available and unavailable trucks.
@Composable
private fun TruckAvailabilityChip(isAvailable: Boolean) {

    // I change the background colour depending on availability.
    val background = if (isAvailable)
        SuccessGreen.copy(alpha = 0.15f)
    else
        MaterialTheme.colorScheme.errorContainer

    // I also change the text colour to match the availability status.
    val foreground = if (isAvailable)
        SuccessGreen
    else
        MaterialTheme.colorScheme.onErrorContainer

    // The label changes based on whether the truck is available.
    val label = if (isAvailable) "Available" else "Unavailable"

    // Surface gives the availability label its rounded background.
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = background
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = foreground,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        )
    }
}

// This preview allows me to check the dashboard design in Android Studio.
@Preview(showBackground = true)
@Composable
private fun TruckOwnerDashboardPreview() {
    TruckFlowAppTheme {
        TruckOwnerDashboardScreen(
//            onNavigateBack = {},
            onNavigateToAddTruck = {},
            onNavigateToMyTrucks = {},
            onNavigateToBookingRequests = {},
            onNavigateToMyQuotes = {},
            onNavigateToInvoices = {},
            onNavigateToAssignments = {},
            onNavigateToSettings = {},
            onLogout = {},
            userName = "",
            userId = ""
        )
    }
}

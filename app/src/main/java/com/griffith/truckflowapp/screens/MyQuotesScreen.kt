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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.griffith.truckflowapp.model.Quote
import com.griffith.truckflowapp.model.QuoteStatus
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.model.Truck
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import java.util.Locale

// This screen is for displaying quotes submitted by the truck owner.
// I use two tabs to separate pending quotes from quote history.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyQuotesScreen(
    ownerId: String,
    onNavigateBack: () -> Unit,
    onReviseQuote: (String) -> Unit
) {
    // Retrieves only quotes belonging to the logged-in owner.
    val quotes by RepositoryProvider.quotes.observeByOwner(ownerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // I retrieve bookings to display the route and pickup date associated with each quote.
    val allBookings by RepositoryProvider.bookings.observeBookings()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Retrieves the owner’s trucks to display their details on each quote card.
    val trucks by RepositoryProvider.trucks.observeTrucksByOwner(ownerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Stores the selected tab, with Active selected initially.
    var selectedTab by remember { mutableStateOf(0) } // 0 = Active, 1 = History
    // Stores any error that occurs while withdrawing a quote.
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Filters pending quotes whenever the quote list changes.
    val pendingQuotes = remember(quotes) {
        quotes.filter { it.status == QuoteStatus.PENDING }
    }
    // Groups all non-pending quotes into the History tab.
    val historyQuotes = remember(quotes) {
        quotes.filter { it.status != QuoteStatus.PENDING }
    }
    // Displays the quotes belonging to the selected tab.
    val visibleQuotes = if (selectedTab == 0) pendingQuotes else historyQuotes

    // This function allows the owner to withdraw a pending quote.
    fun withdraw(quote: Quote) {
        scope.launch {
            try {
                // Updates the quote through the repository without deleting it.
                RepositoryProvider.quotes.withdrawQuote(quote.id)
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to withdraw quote"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Quotes") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // I display the number of quotes in each tab.
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Active (${pendingQuotes.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("History (${historyQuotes.size})") }
                )
            }

            // Displays an empty state when the selected tab has no quotes.
            if (visibleQuotes.isEmpty()) {
                Box(
                    Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (selectedTab == 0) "No active quotes" else "No quote history yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (selectedTab == 0) {
                                "Submit quotes from Booking Requests to compete for work."
                            } else {
                                "Your accepted, rejected and withdrawn quotes will appear here."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Displays the quotes in a scrollable list.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Displays any withdrawal error above the quote cards.
                    if (errorMessage != null) {
                        item {
                            Card(colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )) {
                                Text(
                                    errorMessage!!,
                                    modifier = Modifier.padding(12.dp),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                    // I use the quote ID as a stable key for each card.
                    items(visibleQuotes, key = { it.id }) { quote ->
                        OwnerQuoteCard(
                            quote = quote,
                            // Finds the booking and truck associated with this quote.
                            booking = allBookings.find { it.id == quote.bookingId },
                            truck = trucks.find { it.id == quote.truckId },
                            onWithdraw = { withdraw(quote) },
                            // Opens the quote submission screen for the selected booking.
                            onRevise = { onReviseQuote(quote.bookingId) }
                        )
                    }
                }
            }
        }
    }
}

// This function displays the details and available actions for an individual quote.
@Composable
private fun OwnerQuoteCard(
    quote: Quote,
    booking: RecentBooking?,
    truck: Truck?,
    onWithdraw: () -> Unit,
    onRevise: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Booking ${quote.bookingId}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OwnerQuoteStatusChip(status = quote.status)
            }

            Spacer(Modifier.height(4.dp))

            // Displays the route and pickup date if the booking is available.
            booking?.let {
                Text(
                    "${it.pickup} → ${it.delivery}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Pickup ${it.pickupDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                // Displays the truck type and capacity when available.
                truck?.let { "${it.type} · ${it.capacityKg} kg" } ?: "Truck",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Your quote",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    // Converts the stored total from cents to euros for display.
                    formatCents(quote.totalCents),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Only displays notes when the owner has provided them.
            quote.notes?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // I allow pending, rejected and withdrawn quotes to be revised.
            // Accepted and closed quotes cannot be reopened.
            val canRevise = quote.status == QuoteStatus.PENDING ||
                    quote.status == QuoteStatus.REJECTED ||
                    quote.status == QuoteStatus.WITHDRAWN
            // Only pending quotes can be withdrawn.
            val canWithdraw = quote.status == QuoteStatus.PENDING

            // Displays the action buttons according to the quote status.
            if (canRevise || canWithdraw) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canRevise) {
                        OutlinedButton(
                            onClick = onRevise,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Revise")
                        }
                    }
                    if (canWithdraw) {
                        OutlinedButton(
                            onClick = onWithdraw,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Withdraw")
                        }
                    }
                }
            }
        }
    }
}

// This function displays a coloured chip for the current quote status.
@Composable
private fun OwnerQuoteStatusChip(status: QuoteStatus) {
    // I select the background and text colours based on the quote status.
    val (bg, fg) = when (status) {
        QuoteStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to
                MaterialTheme.colorScheme.onSecondaryContainer
        QuoteStatus.ACCEPTED -> SuccessGreen.copy(alpha = 0.2f) to SuccessGreen
        QuoteStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to
                MaterialTheme.colorScheme.onErrorContainer
        QuoteStatus.WITHDRAWN -> MaterialTheme.colorScheme.surfaceVariant to
                MaterialTheme.colorScheme.onSurfaceVariant
        QuoteStatus.CLOSED -> MaterialTheme.colorScheme.surfaceVariant to
                MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = RoundedCornerShape(12.dp), color = bg) {
        Text(
            status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// Formats monetary values stored in cents as euros with two decimal places.
private fun formatCents(cents: Long): String =
    "€%.2f".format(Locale.US, cents / 100.0)
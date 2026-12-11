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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.griffith.truckflowapp.model.Quote
import com.griffith.truckflowapp.model.QuoteStatus
import com.griffith.truckflowapp.model.Truck
import com.griffith.truckflowapp.screens.components.BookingStatusChip
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import java.util.Locale

// Client-facing view of competing quotes for one booking.
// Accepting runs a Room transaction that assigns the truck and flips
// the booking to CONFIRMED. Rejecting marks one quote REJECTED and
// leaves the booking PENDING so other quotes stay viable.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewQuotesScreen(
    bookingId: String,
    clientId: String,
    onNavigateBack: () -> Unit
) {
    // I observe only bookings belonging to the current client.
    val bookings by RepositoryProvider.bookings.observeBookingsByClient(clientId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    // Finds the booking selected by the client.
    val booking = bookings.find { it.id == bookingId }

    // Observes quotes so the list updates when an owner submits or revises an offer.
    val quotes by RepositoryProvider.quotes.observeByBooking(bookingId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Cache truck and owner details so we don't re-query on every
    // recomposition. Refetched only when the quote list actually changes.
    var truckById by remember { mutableStateOf<Map<String, Truck>>(emptyMap()) }
    var ownerNameById by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    // Loads the truck and owner details whenever the quote list changes.
    LaunchedEffect(quotes) {
        val truckCache = mutableMapOf<String, Truck>()
        val ownerCache = mutableMapOf<String, String>()
        for (quote in quotes) {
            // Avoids retrieving the same truck more than once.
            if (quote.truckId !in truckCache) {
                RepositoryProvider.trucks.findById(quote.truckId)?.let {
                    truckCache[quote.truckId] = it
                }
            }
            // Retrieves the owner name if it is not already cached.
            if (quote.ownerId !in ownerCache) {
                RepositoryProvider.users.findById(quote.ownerId)?.let {
                    ownerCache[quote.ownerId] = it.name
                }
            }
        }
        // Updates the displayed details after the lookups finish.
        truckById = truckCache
        ownerNameById = ownerCache
    }

    // Stores the ID of the quote currently being processed.
    var actionInProgress by remember { mutableStateOf<String?>(null) }
    // Stores any error returned by the repository.
    var errorMessage by remember { mutableStateOf<String?>(null) }
    // Stores the quote awaiting acceptance confirmation.
    var confirmAccept by remember { mutableStateOf<Quote?>(null) }
    // I use this scope to perform database operations from the screen.
    val scope = rememberCoroutineScope()

    // Accepts the selected quote and returns to the previous screen on success.
    fun accept(quote: Quote) {
        // Marks the quote as being processed.
        actionInProgress = quote.id
        scope.launch {
            try {
                // The repository confirms the booking and closes competing pending quotes.
                RepositoryProvider.quotes.acceptQuote(quote.id, clientId)
                onNavigateBack()
            } catch (e: Exception) {
                // Displays the reason why acceptance failed.
                errorMessage = e.message ?: "Failed to accept quote"
            } finally {
                // Clears the processing state after the operation finishes.
                actionInProgress = null
            }
        }
    }

    // Rejects an individual quote without leaving the screen.
    fun reject(quote: Quote) {
        actionInProgress = quote.id
        scope.launch {
            try {
                // Updates the quote status through the repository.
                RepositoryProvider.quotes.rejectQuote(quote.id)
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to reject quote"
            } finally {
                actionInProgress = null
            }
        }
    }

    // I show a confirmation dialog before accepting a quote.
    confirmAccept?.let { quote ->
        AlertDialog(
            onDismissRequest = { confirmAccept = null },
            title = { Text("Accept quote?") },
            text = {
                Text(
                    "Accepting will confirm the booking with this truck " +
                            "and close all other quotes. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        // Keeps the selected quote before dismissing the dialog.
                        val q = quote
                        confirmAccept = null
                        accept(q)
                    }
                ) { Text("Accept") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAccept = null }) { Text("Cancel") }
            }
        )
    }

    // Provides the screen layout and navigation bar.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quotes") },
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
            // Stops displaying booking details if the selected booking cannot be found.
            if (booking == null) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Booking not found", style = MaterialTheme.typography.titleMedium)
                }
                return@Column
            }

            // Displays the booking reference, route and current status.
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Booking ${booking.id}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BookingStatusChip(status = booking.status)
                    }
                    Text(
                        "${booking.pickup} → ${booking.delivery}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Shows a message when the booking is no longer open for negotiation.
            if (booking.status != BookingStatus.PENDING) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "Booking ${booking.status.label.lowercase()}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "This booking has already been decided. Quotes below are shown for reference.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            HorizontalDivider()

            // Displays an empty state when there are no quotes to review.
            if (quotes.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "No quotes yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Truck owners will submit quotes for this booking. Check back soon.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // I use a LazyColumn to display the quotes efficiently.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Displays the number of quotes received for this booking.
                    item {
                        Text(
                            "${quotes.size} quote${if (quotes.size == 1) "" else "s"} received",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    // Uses the quote ID as a stable key for each card.
                    items(quotes, key = { it.id }) { quote ->
                        QuoteCard(
                            quote = quote,
                            truck = truckById[quote.truckId],
                            ownerName = ownerNameById[quote.ownerId] ?: "Unknown owner",
                            // Only enables quote actions while the booking and quote are pending and no action is running.
                            canAccept = booking.status == BookingStatus.PENDING &&
                                    quote.status == QuoteStatus.PENDING &&
                                    actionInProgress == null,
                            actionInProgress = actionInProgress == quote.id,
                            onAccept = { confirmAccept = quote },
                            onReject = { reject(quote) }
                        )
                    }
                    // Displays any error that occurred during acceptance or rejection.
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
                }
            }
        }
    }
}

// This composable displays the truck, owner, price breakdown and actions for a quote.
@Composable
private fun QuoteCard(
    quote: Quote,
    truck: Truck?,
    ownerName: String,
    canAccept: Boolean,
    actionInProgress: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(14.dp)) {
            // Displays the truck type alongside the current quote status.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        truck?.type ?: "Truck",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                QuoteStatusChip(status = quote.status)
            }

            Spacer(Modifier.height(4.dp))
            // Displays the name of the owner who submitted the quote.
            Text(
                "by $ownerName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Shows additional truck details when they are available.
            truck?.let {
                Text(
                    "${it.capacityKg} kg capacity · €${it.pricePerDay.toInt()}/day base",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            // Displays the transport charge and any optional charges.
            PriceRow("Transport", quote.transportCents)
            if (quote.labourCents > 0) PriceRow("Labour", quote.labourCents)
            if (quote.additionalCents > 0) PriceRow("Additional", quote.additionalCents)

            Spacer(Modifier.height(6.dp))
            // Highlights the total price offered by the owner.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Total",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    formatCents(quote.totalCents),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Displays any notes included with the quote.
            quote.notes?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Only shows the acceptance and rejection buttons when actions are allowed.
            if (canAccept) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAccept,
                        enabled = !actionInProgress,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Checks the processing state to select the button content.
                        if (actionInProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Accept")
                        }
                    }
                    // Allows the client to reject this quote.
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !actionInProgress,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Reject")
                    }
                }
            }
        }
    }
}

// This composable displays an individual charge and its formatted price.
@Composable
private fun PriceRow(label: String, cents: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(formatCents(cents), style = MaterialTheme.typography.bodySmall)
    }
}

// This composable displays a colour-coded label for the quote status.
@Composable
private fun QuoteStatusChip(status: QuoteStatus) {
    // Selects the background and text colours based on the status.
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
    // Displays the status inside a rounded surface.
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

// Converts the stored amount in cents into a formatted euro price.
private fun formatCents(cents: Long): String =
    "€%.2f".format(Locale.US, cents / 100.0)
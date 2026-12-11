package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.Invoice
import com.griffith.truckflowapp.model.InvoiceStatus
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.model.UserRole
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// This screen displays invoices for clients and truck owners.
// I also allow owners to generate invoices for eligible bookings.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceListScreen(
    userId: String,
    userRole: UserRole,
    onNavigateBack: () -> Unit,
    onInvoiceClick: (String) -> Unit
) {
    // Retrieves invoices according to the logged-in user’s role.
    // I collect the Room Flow with lifecycle awareness so the list updates
    // when invoices are inserted or their payment status changes.
    val invoices by if (userRole == UserRole.CLIENT) {
        // Clients only retrieve invoices addressed to their own user ID.
        RepositoryProvider.invoices.observeByClient(userId)
    } else {
        // Owners retrieve invoices issued under their own user ID.
        RepositoryProvider.invoices.observeByOwner(userId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    // Owner-only: confirmed bookings without an invoice yet
    val awaitingInvoice by if (userRole == UserRole.OWNER) {
        RepositoryProvider.invoices.observeBookingsAwaitingInvoice(userId)
    } else {
        // Clients do not generate invoices, so I provide an empty Flow.
        kotlinx.coroutines.flow.flowOf(emptyList<RecentBooking>())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    // I use a coroutine scope for invoice generation and state to display errors.
    // I use a composition-aware coroutine scope for suspend repository calls.
    val scope = rememberCoroutineScope()
    // Stores the error message and retains it across recompositions.
    var errorMessage by remember { mutableStateOf<String?>(null) }
    // Generates an invoice for the selected booking using the repository.
    fun generateInvoice(booking: RecentBooking) {
        // Launches invoice generation without blocking the UI.
        scope.launch {
            try {
                // The repository validates ownership and prevents duplicate invoices.
                // Passes the booking and current owner IDs for repository validation.
                // Room updates both lists automatically after successful insertion.
                RepositoryProvider.invoices.generateInvoice(booking.id, userId)
            } catch (e: Exception) {
                // Stores the repository error so it can be displayed on screen.
                errorMessage = e.message
            }
        }
    }

    // Displays the invoice list with a role-specific title and back navigation.
    // Provides the top app bar and the main invoice list layout.
    Scaffold(
        topBar = {
            TopAppBar(
                // Changes the screen title depending on the user role.
                title = { Text(if (userRole == UserRole.CLIENT) "My Invoices" else "Invoices") },
                navigationIcon = {
                    // Returns to the previous screen through the navigation callback.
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
        // I use LazyColumn to compose list items as they become visible.
        // Scaffold padding keeps the content below the top app bar.
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Displays any error returned during invoice generation.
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

            // Shows confirmed bookings that still require an invoice.
            if (awaitingInvoice.isNotEmpty()) {
                item {
                    Text(
                        "Awaiting Invoice (${awaitingInvoice.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                // Creates a card for each booking awaiting an invoice.
                // The prefixed booking ID provides a stable key distinct from invoice IDs.
                items(awaitingInvoice, key = { "await-${it.id}" }) { booking ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                // Identifies the booking that the invoice will reference.
                                "Booking ${booking.id}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                // Shows the route so the owner can identify the job.
                                "${booking.pickup} → ${booking.delivery}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(8.dp))
                            // Allows the owner to generate an invoice from the accepted quote.
                            Button(
                                onClick = { generateInvoice(booking) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Generate Invoice")
                            }
                        }
                    }
                }
                // Separates bookings awaiting invoices from existing invoices.
                item { HorizontalDivider() }
            }
            // Displays an empty state when no invoices have been generated.
            if (invoices.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        // Centres the empty-state icon and explanatory text.
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.Receipt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "No invoices yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                // Gives clients and owners different guidance when the list is empty.
                                if (userRole == UserRole.CLIENT) {
                                    "Invoices from truck owners will appear here."
                                } else {
                                    "Generate an invoice from a confirmed booking."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        "Sent Invoices (${invoices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                // Opens the details screen using the selected invoice ID.
                // I use the invoice ID as a stable key when the list changes.
                items(invoices, key = { it.id }) { invoice ->
                    InvoiceRow(invoice = invoice, onClick = { onInvoiceClick(invoice.id) })
                }
            }
        }
    }
}

// This composable displays a summary of an invoice in a clickable card.
@Composable
private fun InvoiceRow(invoice: Invoice, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        // Makes the entire card clickable rather than just the details label.
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(14.dp)) {
            // Displays the invoice number alongside its current payment status.
            Row(
                modifier = Modifier.fillMaxWidth(),
                // Places the two values at opposite ends of the row.
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    invoice.invoiceNumber,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                InvoiceStatusChip(status = invoice.status)
            }
            Spacer(Modifier.height(4.dp))
            // Formats the issue and due dates for display.
            Text(
                "Issued ${formatDate(invoice.issueDate)} · Due ${formatDate(invoice.dueDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            // Displays the total agreed charges in euros.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Total",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    // Converts stored cents into euros and displays two decimal places.
                    "€%.2f".format(Locale.US, invoice.totalCents / 100.0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            // Shows the remaining balance for partially paid invoices.
            if (invoice.status == InvoiceStatus.PARTIALLY_PAID) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Outstanding",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        // Subtracts recorded payments from the agreed invoice total.
                        "€%.2f".format(Locale.US, (invoice.totalCents - invoice.paidCents) / 100.0),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            // Indicates that the card can be opened to view more details.
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "View details",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                // The arrow indicates navigation and mirrors in right-to-left layouts.
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// This composable displays the payment status using a corresponding colour.
@Composable
fun InvoiceStatusChip(status: InvoiceStatus) {
    // I use different colours to distinguish unpaid, partially paid and paid invoices.
    val (bg, fg) = when (status) {
        // Uses the error colours to distinguish invoices with no recorded payments.
        InvoiceStatus.UNPAID -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        // Uses secondary colours for invoices that still have a remaining balance.
        InvoiceStatus.PARTIALLY_PAID -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        // Uses the success colour for fully paid invoices.
        InvoiceStatus.PAID -> SuccessGreen.copy(alpha = 0.2f) to SuccessGreen
    }
    // Wraps the status label in a rounded surface with its assigned background.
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

// Converts a timestamp into a readable date.
private fun formatDate(millis: Long): String =
    // Uses the device locale to format the stored millisecond timestamp.
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))

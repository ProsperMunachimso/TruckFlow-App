package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.IdGenerator
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.Invoice
import com.griffith.truckflowapp.model.InvoiceStatus
import com.griffith.truckflowapp.model.Payment
import com.griffith.truckflowapp.model.PaymentMethod
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

// This screen displays invoice charges, payment status and payment history.
// Clients can make simulated payments while truck owners can view payment records.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailsScreen(
    invoiceId: String,
    clientId: String,
    canRecordPayment: Boolean,
    onNavigateBack: () -> Unit
) {
    // Read the invoice once — it's a snapshot. After recording a
    // payment we refetch by observing via the list query in the parent.
    var invoice by remember { mutableStateOf<Invoice?>(null) }
    LaunchedEffect(invoiceId) {
        invoice = RepositoryProvider.invoices.findById(invoiceId)
    }

    // Observes payment records so the history updates when Room data changes.
    val payments by RepositoryProvider.payments.observeByInvoice(invoiceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Refetch invoice when payments change so paidCents/status stay current.
    LaunchedEffect(payments.size) {
        invoice = RepositoryProvider.invoices.findById(invoiceId)
    }

    // Stores the dialog visibility and any error returned when recording a payment.
    var showPaymentDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Opens the payment dialog when an invoice is available.
    if (showPaymentDialog && invoice != null) {
        PayInvoiceDialog(
            invoice = invoice!!,
            onDismiss = { showPaymentDialog = false },
            onSubmit = { amountCents, method, note ->
                // Records the payment in a coroutine without blocking the UI.
                scope.launch {
                    try {
                        RepositoryProvider.payments.recordPayment(
                            // Creates a payment record linked to the current invoice.
                            Payment(
                                id = IdGenerator.newPaymentId(),
                                invoiceId = invoiceId,
                                amountCents = amountCents,
                                method = method,
                                paidAt = System.currentTimeMillis(),
                                note = note.ifBlank { null }
                            ),
                            clientId = clientId // Passes the authenticated client's ID to erify invoice ownership.
                        )
                        // Closes the dialog after the payment has been saved.
                        showPaymentDialog = false
                    } catch (e: Exception) {
                        errorMessage = e.message
                        showPaymentDialog = false
                    }
                }
            }
        )
    }

    // Displays the invoice details with back navigation.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Invoice") },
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
        // Displays a loading indicator while the invoice is unavailable.
        if (invoice == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val inv = invoice!!
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Displays errors returned by the payment repository.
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

            // Displays the invoice number, status, booking reference and dates.
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                inv.invoiceNumber,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            InvoiceStatusChip(status = inv.status)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Booking ${inv.bookingId}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Issued ${formatDate(inv.issueDate)} · Due ${formatDate(inv.dueDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Displays the agreed charges copied from the accepted quote.
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Charges",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        LineRow("Transport", inv.transportCents)
                        // Only displays optional charges when they have a positive amount.
                        if (inv.labourCents > 0) LineRow("Labour", inv.labourCents)
                        if (inv.additionalCents > 0) LineRow("Additional", inv.additionalCents)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total", fontWeight = FontWeight.Bold)
                            Text(
                                "€%.2f".format(Locale.US, inv.totalCents / 100.0),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // Displays the amount paid and outstanding balance after a payment.
                        if (inv.paidCents > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Paid", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("€%.2f".format(Locale.US, inv.paidCents / 100.0))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Outstanding",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    "€%.2f".format(Locale.US, (inv.totalCents - inv.paidCents) / 100.0),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Only allows the client who owns the invoice to pay the outstanding balance.
            if (canRecordPayment && inv.clientId == clientId && inv.status != InvoiceStatus.PAID) {
                item {
                    Button(
                        onClick = { showPaymentDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pay Invoice")
                    }
                }
            }

            // Displays the number of payments recorded against the invoice.
            item {
                Text(
                    "Payment History (${payments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (payments.isEmpty()) {
                item {
                    Text(
                        "No payments recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Creates a card for each payment in the invoice history.
                items(payments, key = { it.id }) { payment ->
                    Card {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    payment.method.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    formatDateTime(payment.paidAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                // Displays the optional payment note when one exists.
                                payment.note?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                "€%.2f".format(Locale.US, payment.amountCents / 100.0),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// This composable displays a charge label and its amount in euros.
@Composable
private fun LineRow(label: String, cents: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text("€%.2f".format(Locale.US, cents / 100.0), style = MaterialTheme.typography.bodyMedium)
    }
}

// This dialog allows clients to enter their payment amount, select a payment method and provide an optional note.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayInvoiceDialog(
    invoice: Invoice,
    onDismiss: () -> Unit,
    onSubmit: (amountCents: Long, method: PaymentMethod, note: String) -> Unit
) {
    // Stores the form values and validation errors.
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var methodExpanded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Calculates the outstanding amount using the current invoice balance.
    val remainingCents = invoice.totalCents - invoice.paidCents

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay Invoice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Informs the client that no actual money will be transferred.
                Text(
                    text = "This is a simulated payment. No money will be transferred.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Accepts a decimal payment amount in euros.
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMessage = null },
                    label = { Text("Amount (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Allows the user to select a payment method from the available options.
                ExposedDropdownMenuBox(
                    expanded = methodExpanded,
                    onExpandedChange = { methodExpanded = it }
                ) {
                    OutlinedTextField(
                        value = method.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Method") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded)
                        },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = methodExpanded,
                        onDismissRequest = { methodExpanded = false }
                    ) {
                        // Creates a dropdown item for each supported payment method.
                        PaymentMethod.entries.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.label) },
                                onClick = { method = m; methodExpanded = false }
                            )
                        }
                    }
                }

                // Allows an optional reference or note to be entered.
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                // Checks that the entered amount is numeric and positive.
                val euros = amountText.trim().toDoubleOrNull()
                if (euros == null || euros <= 0) {
                    errorMessage = "Enter a valid amount"
                    return@TextButton
                }
                // Converts the entered euros to cents before recording the payment.
                val cents = (euros * 100).roundToLong()
                // Prevents payments exceeding the outstanding invoice balance.
                if (cents > remainingCents) {
                    errorMessage = "Exceeds outstanding balance"
                    return@TextButton
                }
                // Passes the validated payment details back to the screen.
                onSubmit(cents, method, note)
            }) { Text("Confirm Payment") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// Formats the invoice issue and due dates.
private fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))

// Formats payment timestamps with both date and time.
private fun formatDateTime(millis: Long): String =
    SimpleDateFormat("d MMM yyyy HH:mm", Locale.getDefault()).format(Date(millis))

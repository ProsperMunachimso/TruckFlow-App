package com.griffith.truckflowapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.IdGenerator
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.model.Quote
import com.griffith.truckflowapp.model.QuoteStatus
import com.griffith.truckflowapp.model.Truck
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToLong

// This screen allows truck owners to submit or revise a quote.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitQuoteScreen(
    bookingId: String,
    ownerId: String,
    onNavigateBack: () -> Unit
) {
    // Retrieves the booking from Room.
    val bookings by RepositoryProvider.bookings.observeBookings()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    // Finds the booking using the ID passed through navigation.
    val booking = bookings.find { it.id == bookingId }

    // Retrieves the trucks belonging to the logged-in owner.
    val allTrucks by RepositoryProvider.trucks.observeTrucksByOwner(ownerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val availableTrucks = remember(allTrucks) {
        // Only trucks marked as available are shown in the dropdown.
        allTrucks.filter { it.isAvailable }
    }

    // Form state
    // Stores the ID of the truck selected by the owner.
    var selectedTruckId by remember { mutableStateOf("") }
    var transportText by remember { mutableStateOf("") }
    var labourText by remember { mutableStateOf("0") }
    var additionalText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    var truckError by remember { mutableStateOf<String?>(null) }
    var transportError by remember { mutableStateOf<String?>(null) }
    var labourError by remember { mutableStateOf<String?>(null) }
    var additionalError by remember { mutableStateOf<String?>(null) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Controls whether the truck dropdown is open.
    var truckDropdownExpanded by remember { mutableStateOf(false) }
    // I use this scope to launch the quote submission coroutine.
    val scope = rememberCoroutineScope()

    // I pre-fill the form when the owner already has a pending quote.
    var preloaded by remember { mutableStateOf(false) }
    LaunchedEffect(bookingId, ownerId) {
        // Prevents the existing quote from being loaded more than once.
        if (!preloaded) {
            val existing = RepositoryProvider.quotes.findPendingQuote(bookingId, ownerId)
            // Restores the previous truck selection and pricing details.
            if (existing != null) {
                selectedTruckId = existing.truckId
                transportText = centsToEuroString(existing.transportCents)
                labourText = centsToEuroString(existing.labourCents)
                additionalText = centsToEuroString(existing.additionalCents)
                notes = existing.notes ?: ""
            }
            // Marks the initial loading as complete.
            preloaded = true
        }
    }

    // Calculates the total as the owner enters prices.
    val transportEuros = parseEuros(transportText) ?: 0.0
    val labourEuros = parseEuros(labourText) ?: 0.0
    val additionalEuros = parseEuros(additionalText) ?: 0.0
    // Adds the three costs to display the current total.
    val liveTotal = transportEuros + labourEuros + additionalEuros

    fun validateAndSubmit() {
        // Converts the entered prices to cents before validation.
        val transportCents = parseEuros(transportText)?.let { (it * 100).roundToLong() }
        val labourCents = parseEuros(labourText)?.let { (it * 100).roundToLong() } ?: 0L
        val additionalCents = parseEuros(additionalText)?.let { (it * 100).roundToLong() } ?: 0L

        // Checks that the owner has selected a truck.
        truckError = if (selectedTruckId.isBlank()) "Select a truck" else null

        // Checks that the transport cost is valid and positive.
        transportError = when {
            transportText.isBlank() -> "Transport cost is required"
            transportCents == null -> "Enter a valid amount"
            transportCents <= 0 -> "Transport cost must be positive"
            else -> null
        }
        // Allows optional labour costs but rejects negative amounts.
        labourError = when {
            labourText.isNotBlank() && parseEuros(labourText) == null -> "Enter a valid amount"
            labourCents < 0 -> "Labour cost cannot be negative"
            else -> null
        }
        // Validates the optional additional charges.
        additionalError = when {
            additionalText.isNotBlank() && parseEuros(additionalText) == null -> "Enter a valid amount"
            additionalCents < 0 -> "Additional cost cannot be negative"
            else -> null
        }

        val isValid = truckError == null && transportError == null &&
                labourError == null && additionalError == null &&
                transportCents != null && transportCents > 0

        // Stops submission if any validation checks fail.
        if (!isValid) return

        // Disables the submit button while the quote is being saved.
        isSubmitting = true
        submitError = null

        // I launch a coroutine to save the quote through the repository.
        scope.launch {
            try {
                // Creates a pending quote using the form values.
                val quote = Quote(
                    id = IdGenerator.newQuoteId(),
                    bookingId = bookingId,
                    ownerId = ownerId,
                    truckId = selectedTruckId,
                    transportCents = transportCents!!,
                    labourCents = labourCents,
                    additionalCents = additionalCents,
                    totalCents = transportCents + labourCents + additionalCents,
                    notes = notes.takeIf { it.isNotBlank() },
                    createdAt = System.currentTimeMillis(),
                    status = QuoteStatus.PENDING
                )
                // The repository inserts a new quote or revises the existing pending quote.
                RepositoryProvider.quotes.submitQuote(quote)
                // Returns to the previous screen after a successful submission.
                onNavigateBack()
            } catch (e: Exception) {
                // Stores the error message so it can be displayed on the screen.
                submitError = e.message ?: "Failed to submit quote"
            } finally {
                // Resets the loading state after submission finishes.
                isSubmitting = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Submit Quote") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Show the booking being quoted on. Read-only context.
            if (booking != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Booking ${booking.id}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${booking.pickup} → ${booking.delivery}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Pickup ${booking.pickupDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            // Truck selection
            Text(
                text = "Select Truck",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (availableTrucks.isEmpty()) {
                // Edge case: owner has no available trucks. Show a
                // clear message rather than an empty dropdown.
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "No available trucks",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Add a truck or mark one as available before quoting.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                ExposedDropdownMenuBox(
                    expanded = truckDropdownExpanded,
                    onExpandedChange = { truckDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        // Displays the details of the currently selected truck.
                        value = availableTrucks.find { it.id == selectedTruckId }?.let {
                            "${it.type} · ${it.capacityKg} kg · €${it.pricePerDay.toInt()}/day"
                        } ?: "",
                        onValueChange = { /* readOnly */ },
                        readOnly = true,
                        label = { Text("Truck *") },
                        placeholder = { Text("Select a truck") },
                        isError = truckError != null,
                        supportingText = truckError?.let { { Text(it) } },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = truckDropdownExpanded
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = truckDropdownExpanded,
                        onDismissRequest = { truckDropdownExpanded = false }
                    ) {
                        // Creates a dropdown item for each available truck.
                        availableTrucks.forEach { truck ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${truck.type} · ${truck.capacityKg} kg · €${truck.pricePerDay.toInt()}/day"
                                    )
                                },
                                onClick = {
                                    // Stores the selected truck and clears the previous selection error.
                                    selectedTruckId = truck.id
                                    truckError = null
                                    // Closes the dropdown after selection or dismissal.
                                    truckDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Cost breakdown
            Text(
                text = "Pricing (€)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = transportText,
                onValueChange = { transportText = it; transportError = null },
                label = { Text("Transport cost *") },
                placeholder = { Text("0.00") },
                isError = transportError != null,
                supportingText = transportError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = labourText,
                onValueChange = { labourText = it; labourError = null },
                label = { Text("Labour cost (optional)") },
                isError = labourError != null,
                supportingText = labourError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = additionalText,
                onValueChange = { additionalText = it; additionalError = null },
                label = { Text("Additional charges (optional)") },
                isError = additionalError != null,
                supportingText = additionalError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Live total
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "€%.2f".format(Locale.US, liveTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider()

            // Notes
            Text(
                text = "Notes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Additional notes (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Displays the submission error only when one exists.
            if (submitError != null) {
                Text(
                    text = submitError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Actions
            Button(
                onClick = { validateAndSubmit() },
                enabled = !isSubmitting && availableTrucks.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Shows a progress indicator instead of the normal button content.
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submitting…")
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Quote")
                }
            }
            OutlinedButton(
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel")
            }
        }
    }
}

// Money helpers
// Converts cents to a euro string with two decimal places.
private fun centsToEuroString(cents: Long): String =
    "%.2f".format(Locale.US, cents / 100.0)

// Converts the entered text to a number or returns null if invalid.
private fun parseEuros(text: String): Double? =
    text.trim().toDoubleOrNull()

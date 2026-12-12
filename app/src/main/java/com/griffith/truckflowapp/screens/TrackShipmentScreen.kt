package com.griffith.truckflowapp.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.ShipmentTracking
import com.griffith.truckflowapp.viewmodel.TrackingUiState
import com.griffith.truckflowapp.viewmodel.TrackingViewModel

// This screen is for displaying the tracking details of a shipment.
// I used the TrackingViewModel to receive location and status updates and show the truck's progress along its route.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackShipmentScreen(
    bookingId: String,
    clientId: String,
    onNavigateBack: () -> Unit,
    viewModel: TrackingViewModel = viewModel()
) {
    // Retrieves the tracking flow for the selected booking.
    val trackingFlow = remember(bookingId, viewModel) {
        viewModel.track(bookingId, clientId)
    }

    // Observes the current state of the shipment tracking screen.
    val uiState by trackingFlow.collectAsStateWithLifecycle()

    // Observes shipment status changes and simulated progress.
    val tracking by trackingFlow.collectAsStateWithLifecycle()

    // Scaffold provides the layout for the top bar and screen content.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Track Shipment") },

                // The back button returns the user to the previous screen.
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },

                // I used the app's primary colours to keep the design consistent.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        // This Box holds either the loading indicator or tracking details.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Displays the appropriate content based on the tracking state.
            when (val state = uiState) {
                // Displays a loading indicator while retrieving the booking from Room.
                TrackingUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                // Displays the shipment details when the booking is retrieved successfully.
                is TrackingUiState.Success -> {
                    TrackingContent(
                        tracking = state.tracking,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    )
                }

                // Displays an error if the booking does not exist, belongs to another client or cannot be retrieved.
                is TrackingUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.error
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Tracking unavailable",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// This function displays the booking information, tracking progress
// and the truck's current coordinates.
@Composable
private fun TrackingContent(
    tracking: ShipmentTracking,
    modifier: Modifier = Modifier
) {
    // I used a Column to arrange the tracking cards vertically.
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // This card displays the booking ID, route and current status.
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {

                // I used a Row to place the booking ID and status side by side.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Booking ${tracking.bookingId}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Displays the current booking status.
                    StatusChip(status = tracking.status)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Shows the pickup and delivery locations.
                Text(
                    text = "${tracking.pickupLocation} → ${tracking.deliveryLocation}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // This card shows the truck's progress from pickup to delivery.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Shipment Progress",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                // Explains that the movement is simulated rather than real GPS tracking.
                Text(
                    text = "Simulated movement based on shipment status",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                // The progress bar updates whenever the truck moves.
                RouteProgressBar(progress = tracking.progress)

                Spacer(modifier = Modifier.height(12.dp))

                // I placed the pickup and delivery names at opposite ends.
                // I also give both locations an equal share of the available width to prevent longer addresses from squeezing the other location.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        tracking.pickupLocation,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        tracking.deliveryLocation,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Convert the progress value from 0–1 into a percentage.
                Text(
                    text = "${(tracking.progress * 100).toInt()}% simulated progress",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // This card explains the current shipment status to the client.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {

                Text(
                    text = "Shipment update",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Displays a message based on the actual booking status.
                val statusMessage = when (tracking.status) {
                    BookingStatus.PENDING -> "Your booking is awaiting quote acceptance."
                    BookingStatus.CONFIRMED -> "Your truck has been assigned and is awaiting departure."
                    BookingStatus.IN_TRANSIT ->
                        if (tracking.progress >= 0.95f) {
                            "Awaiting delivery confirmation from the truck owner."
                        } else {
                            "Your shipment is on its way to the destination."
                        }
                    BookingStatus.DELIVERED -> "Your shipment has been delivered successfully."
                    BookingStatus.CANCELLED -> "This booking has been cancelled."
                }
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// This function displays the simulated movement of the truck between the pickup and delivery locations.
@Composable
private fun RouteProgressBar(progress: Float) {
    // Animates changes in progress to make the movement smoother.
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "truck_progress"
    )

    // I use BoxWithConstraints to calculate the available space for the truck to move without leaving the progress bar.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        val truckSize = 40.dp

        // Calculates the distance the truck can travel.
        val availableWidth = (maxWidth - truckSize).coerceAtLeast(0.dp)

        // Calculates the truck's horizontal position.
        val truckOffset = availableWidth * animatedProgress

        // Displays the background of the progress bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .align(Alignment.CenterStart)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(3.dp)
                )
        )
        // Fills the progress bar as the truck moves.
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(6.dp)
                .align(Alignment.CenterStart)
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(3.dp)
                )
        )
        // Moves the truck using its calculated horizontal position.
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = truckOffset)
                .size(truckSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.LocalShipping,
                    contentDescription = "Simulated truck position",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// This function displays the shipment status using different
// colours depending on the current booking status.
@Composable
private fun StatusChip(status: BookingStatus) {

    // I used different background colours to distinguish each status.
    val background = when (status) {
        BookingStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
        BookingStatus.CONFIRMED -> MaterialTheme.colorScheme.primaryContainer
        BookingStatus.IN_TRANSIT -> MaterialTheme.colorScheme.tertiaryContainer
        BookingStatus.DELIVERED -> MaterialTheme.colorScheme.primaryContainer
        BookingStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
    }

    // These colours make sure the text is readable on each background.
    val foreground = when (status) {
        BookingStatus.PENDING -> MaterialTheme.colorScheme.onSecondaryContainer
        BookingStatus.CONFIRMED -> MaterialTheme.colorScheme.onPrimaryContainer
        BookingStatus.IN_TRANSIT -> MaterialTheme.colorScheme.onTertiaryContainer
        BookingStatus.DELIVERED -> MaterialTheme.colorScheme.onPrimaryContainer
        BookingStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
    }

    // I used a rounded Surface to display the status as a small badge.
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = background
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // Show a checkmark when the shipment has been delivered.
            if (status == BookingStatus.DELIVERED) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(14.dp)
                )

                Spacer(modifier = Modifier.size(4.dp))
            }

            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = foreground
            )
        }
    }
}

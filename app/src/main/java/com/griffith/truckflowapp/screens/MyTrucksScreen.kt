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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.MockTruckRepository
import com.griffith.truckflowapp.model.Truck
import com.griffith.truckflowapp.screens.components.RefreshHeader
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import androidx.compose.runtime.setValue
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.RepositoryProvider.trucks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// This screen displays all the trucks added by the owner.
// It also allows the owner to change each truck's availability.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyTrucksScreen(
    onNavigateBack: () -> Unit,
    userId: String,
    modifier: Modifier = Modifier
) {
    // I retrieve only the trucks registered by the logged-in owner.
    val trucks by RepositoryProvider.trucks.observeTrucksByOwner(userId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // I use a coroutine scope to perform database operations without blocking the UI.
    val scope = rememberCoroutineScope()

    // This stores the time when the truck list was last refreshed.
    var lastRefreshedText by remember {
        mutableStateOf(
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        )
    }

    // This tracks whether a refresh is currently in progress.
    var isRefreshing by remember { mutableStateOf(false) }

    // Scaffold provides the main layout and top navigation bar.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Trucks") },

                // This button returns to the previous screen.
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

        // I check whether the repository contains any trucks.
        if (trucks.isEmpty()) {

            // This displays an empty state when no trucks are available.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "No trucks yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Add one from the dashboard to get started.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {

            // I used LazyColumn to display the trucks in a scrollable list.
            // This only composes the items needed for the visible screen.
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // This header displays the total number of trucks.
                // This displays the truck count and refresh status.
                // I use RefreshHeader to detect shakes and show refresh feedback.
                item {
                    RefreshHeader(
                        title = "My Trucks",
                        subtitle = "${trucks.size} truck${if (trucks.size == 1) "" else "s"} in your fleet",
                        lastRefreshedText = lastRefreshedText,
                        isRefreshing = isRefreshing,
                        onShakeRefresh = {
                            // This prevents multiple refreshes from running at the same time.
                            if (!isRefreshing) {
                                isRefreshing = true

                                scope.launch {
                                    try {
                                        // I keep the refresh function for future backend integration.
                                        RepositoryProvider.trucks.refresh()

                                        // This updates the last refresh time.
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

                // I loop through the truck list and create a card for each truck.
                // The truck ID is used as a unique key for each item.
                items(trucks, key = { it.id }) { truck ->
                    TruckManagementCard(
                        truck = truck,
                        // I update the truck's availability in the Room database.
                        onAvailabilityChange = { isAvailable ->
                            scope.launch {
                                RepositoryProvider.trucks.updateTruckAvailability(
                                    truckId = truck.id,
                                    isAvailable = isAvailable
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

// This function displays a truck's details in a card.
// It also provides a switch for changing its availability.
@Composable
private fun TruckManagementCard(
    truck: Truck,
    onAvailabilityChange: (Boolean) -> Unit
) {

    // I use a Card to group each truck's details together.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // This row displays the truck type and availability status.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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

                // This displays the current availability beside the truck type.
                AvailabilityChip(isAvailable = truck.isAvailable)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // I display the truck's capacity and daily rental price here.
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {

                // This column displays the maximum truck capacity.
                Column {
                    Text(
                        text = "Capacity",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "${truck.capacityKg} kg",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }

                // This column displays how much the truck costs per day.
                Column {
                    Text(
                        text = "Daily price",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "€${truck.pricePerDay.toInt()}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // This row contains the availability label and switch.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available for bookings",
                    style = MaterialTheme.typography.bodyMedium
                )

                // I use the truck's availability as the switch state.
                // When changed, the callback updates the shared repository.
                Switch(
                    checked = truck.isAvailable,
                    onCheckedChange = onAvailabilityChange
                )
            }
        }
    }
}

// This function displays a coloured label showing the truck's availability.
@Composable
private fun AvailabilityChip(isAvailable: Boolean) {

    // I use green for available trucks and the error colour for unavailable trucks.
    val background = if (isAvailable)
        SuccessGreen.copy(alpha = 0.15f)
    else
        MaterialTheme.colorScheme.errorContainer

    // This sets the text colour based on the truck's availability.
    val foreground = if (isAvailable)
        SuccessGreen
    else
        MaterialTheme.colorScheme.onErrorContainer

    // This changes the label depending on whether the truck is available.
    val label = if (isAvailable) "Available" else "Unavailable"

    // I use a Surface with rounded corners to display the status label.
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = background
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = foreground,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

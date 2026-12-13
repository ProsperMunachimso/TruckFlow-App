package com.griffith.truckflowapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.griffith.truckflowapp.data.RepositoryProvider
import com.griffith.truckflowapp.data.SessionManager
import com.griffith.truckflowapp.data.ThemePreferences
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.model.UserRole
import com.griffith.truckflowapp.screens.components.BookingStatusChip
import com.griffith.truckflowapp.ui.theme.ThemeMode
import com.griffith.truckflowapp.ui.theme.TruckFlowAppTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// This class displays the details of a selected booking.
// I keep it as a separate Activity to demonstrate explicit Intent navigation.
class BookingDetailsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ensures the repositories are initialised before accessing Room.
        RepositoryProvider.initialize(applicationContext)

        // I use the same ThemePreferences as MainActivity so this Activity respects the appearance selected by the user in Settings.
        val themePreferences = ThemePreferences(applicationContext)

        // I use SessionManager to identify the user whose appearance preference should be loaded.
        val sessionManager = SessionManager(applicationContext)

        // Retrieves the booking ID passed through the explicit Intent.
        val bookingId = intent.getStringExtra(EXTRA_BOOKING_ID)
        setContent {
            // Observes the current session to identify the authenticated user.
            val currentSession by sessionManager.session.collectAsStateWithLifecycle(initialValue = null)
            val userId = currentSession?.userId

            // Resets the theme observation whenever the authenticated account changes.
            val themeMode = key(userId) {
                // Retrieves the appearance preference associated with the user's ID.
                val themeModeFlow = remember(userId) {
                    themePreferences.observeThemeMode(userId)
                }
                // Observes the saved preference while the Activity is active.
                val selectedMode by themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
                selectedMode
            }

            // Applies the individual user's appearance to the booking details.
            // I reuse the shared theme to support automatic ambient light switching.
            TruckFlowAppTheme(themeMode = themeMode) {
                // Stores the current screen state, starting with a loading state.
                var uiState by remember {
                    mutableStateOf<BookingDetailsUiState>(BookingDetailsUiState.Loading)
                }
                // I use LaunchedEffect to retrieve booking details without blocking the UI.
                LaunchedEffect(bookingId) {
                    // Prevents an unrelated booking from being displayed if no ID was passed.
                    if (bookingId.isNullOrBlank()) {
                        uiState = BookingDetailsUiState.Error("No booking was selected.")
                        return@LaunchedEffect
                    }
                    try {
                        // Validates the saved session against the users stored in Room.
                        val session = sessionManager.validateSession(
                            RepositoryProvider.users
                        )

                        if (session == null) {
                            uiState = BookingDetailsUiState.Error("Please log in to view booking details.")
                            return@LaunchedEffect
                        }
                        // I observe only the selected booking instead of retrieving every booking.
                        RepositoryProvider.bookings
                            .observeBookingById(bookingId)
                            .map { booking ->

                                // Converts the retrieved booking into the appropriate UI state.
                                if (booking == null) {
                                    BookingDetailsUiState.Error("The selected booking could not be found.")
                                } else {
                                    // Determines whether the user can view the booking based on their role.
                                    val canView = when (session.role) {
                                        // Clients can only view their own bookings.
                                        UserRole.CLIENT -> booking.clientId == session.userId

                                        // Owners can review pending bookings before submitting quotes and view bookings assigned to them.
                                        UserRole.OWNER -> booking.status == BookingStatus.PENDING || booking.assignedOwnerId == session.userId
                                        // Labourers can only view jobs they have accepted.
                                        UserRole.LABOURER -> booking.acceptedByLabourerId == session.userId
                                    }
                                    if (canView) {
                                        BookingDetailsUiState.Success(booking)
                                    } else {
                                        BookingDetailsUiState.Error("You do not have permission to view this booking.")
                                    }
                                }
                            }
                            // Handles errors that occur while observing the booking.
                            .catch {
                                emit(
                                    BookingDetailsUiState.Error("Unable to retrieve booking details.")
                                )
                            }
                            // Updates the UI whenever Room emits new booking information.
                            .collect { state ->
                                uiState = state
                            }
                    } catch (e: CancellationException) {
                        // Allows the coroutine to cancel normally when the effect is disposed.
                        throw e
                    } catch (e: Exception) {
                        uiState = BookingDetailsUiState.Error("Unable to load booking details.")
                    }
                }
                // Passes the current state to the screen and closes the Activity on back navigation.
                BookingDetailsScreen(
                    uiState = uiState,
                    onNavigateBack = { finish() }
                )
            }
        }
    }
    companion object {
        // Shared key for passing the booking ID through an explicit Intent.
        const val EXTRA_BOOKING_ID = "bookingId"
    }
}

// Represents the different states of the booking details screen.
// I use a sealed interface to represent the possible states of the booking details screen.
private sealed interface BookingDetailsUiState {
    // Indicates that the booking is being retrieved from Room.
    data object Loading : BookingDetailsUiState

    // Stores the booking when it has been successfully retrieved.
    data class Success(
        val booking: RecentBooking
    ) : BookingDetailsUiState

    // Stores an error message when the booking cannot be retrieved or accessed.
    data class Error(
        val message: String
    ) : BookingDetailsUiState
}

// This function displays the booking details based on the current UI state.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingDetailsScreen(
    uiState: BookingDetailsUiState,
    onNavigateBack: () -> Unit
) {
    // I use Scaffold to separate the top app bar from the booking content.
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Booking Details") },
                // Allows the user to return to the previous screen.
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                // Uses matching theme colours to maintain contrast.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        // Displays the appropriate content depending on the current UI state.
        when (uiState) {
            // Shows a centred loading indicator while Room retrieves the booking.
            BookingDetailsUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            // Passes the retrieved booking to the content composable.
            is BookingDetailsUiState.Success -> {
                BookingDetailsContent(
                    booking = uiState.booking,
                    modifier = Modifier.padding(padding)
                )
            }
            // Displays an error message if the booking cannot be retrieved or accessed.
            is BookingDetailsUiState.Error -> {
                BookingDetailsError(
                    message = uiState.message,
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

// This function displays the booking information in separate sections.
@Composable
private fun BookingDetailsContent(
    booking: RecentBooking,
    modifier: Modifier = Modifier
) {
    // Retrieves the context needed to launch Google Maps.
    val context = LocalContext.current

    // I use a scrollable Column to accommodate booking details on different screen sizes.
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Displays the booking reference and current shipment status.
        BookingOverviewCard(booking = booking)

        Text(
            text = "Shipment Route",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        // Displays the shipment route and allows the user to open directions to either the pickup or delivery location.
        ShipmentRouteCard(
            booking = booking,
            onPickupClick = {
                openInMaps(context, booking.pickup)
            },
            onDeliveryClick = {
                openInMaps(context, booking.delivery)
            }
        )
        Text(
            text = "Labour Assistance",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        // Displays the labour requirement and current assignment status.
        LabourDetailsCard(booking = booking)

        // I only display the truck assignment section once a truck has been assigned.
        if (booking.assignedTruckId != null) {
            Text(
                text = "Truck Assignment",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            TruckAssignmentCard(booking = booking)
        }
        // Opens Google Maps with both addresses to display the complete shipment route.
        Button(
            onClick = {
                openFullRoute(
                    context = context,
                    pickup = booking.pickup,
                    delivery = booking.delivery
                )
            },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))

            Text("View Full Route")
        }
        // Informs the user that directions are provided by an external service.
        Text(
            text = "Directions are provided by Google Maps.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// This function displays the booking reference and current shipment status.
@Composable
private fun BookingOverviewCard(
    booking: RecentBooking
) {
    // I use primaryContainer to distinguish the overview from the other cards.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Places the booking reference and status chip beside each other.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Weight allows the booking reference to occupy the remaining space without pushing the status chip outside the card.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Booking Reference",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    // Displays the unique reference of the selected booking.
                    Text(
                        text = booking.id,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                // Reuses the existing status chip to maintain consistency across screens.
                BookingStatusChip(status = booking.status)
            }

            // Separates the booking reference from the shipment overview.
            // I reduce the opacity to make the divider less prominent.
            HorizontalDivider(
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
            )
            // Displays the shipment icon alongside a description of its current status.
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalShipping,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "Shipment Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    // I use a when expression to provide a meaningful description for each possible shipment status.
                    Text(
                        text = when (booking.status) {
                            BookingStatus.PENDING -> "Awaiting quote acceptance"
                            BookingStatus.CONFIRMED -> "Shipment confirmed"
                            BookingStatus.IN_TRANSIT -> "Shipment is on its way"
                            BookingStatus.DELIVERED -> "Shipment successfully delivered"
                            BookingStatus.CANCELLED -> "This booking has been cancelled"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        // Uses the corresponding content colour to maintain contrast.
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

// I group the pickup, delivery and scheduled date into a single route card to make the journey easier to understand.
@Composable
private fun ShipmentRouteCard(
    booking: RecentBooking,
    onPickupClick: () -> Unit,
    onDeliveryClick: () -> Unit
) {
    // Uses a neutral container colour to distinguish the route from the overview.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        // Arranges the route information vertically in the order of the journey.
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Displays the pickup address using the actual booking information.
            // The callback allows the user to open directions to this location.
            RouteLocationRow(
                label = "Pickup Location",
                address = booking.pickup,
                onClick = onPickupClick
            )

            // Creates a visual connection between the pickup and delivery points.
            // The start padding aligns the divider with the centre of the location icons.
            Row(
                modifier = Modifier.padding(start = 11.dp)
            ) {
                VerticalDivider(
                    modifier = Modifier.height(30.dp),
                    thickness = 2.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }

            // I reuse RouteLocationRow to maintain a consistent layout while passing a different address and navigation callback.
            RouteLocationRow(
                label = "Delivery Location",
                address = booking.delivery,
                onClick = onDeliveryClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Separates the route information from the scheduled pickup date.
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Spacer(modifier = Modifier.height(16.dp))

            // Groups the calendar icon and scheduled pickup information.
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Places the date label above the actual scheduled date.
                Column {
                    Text(
                        text = "Scheduled Pickup",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Retrieves the pickup date originally selected by the client.
                    Text(
                        text = booking.pickupDate,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// This function provides a reusable row for displaying an address
// and allowing the user to open directions in Google Maps.
@Composable
private fun RouteLocationRow(
    label: String,
    address: String,
    onClick: () -> Unit
) {
    // Arranges the location icon, address and Maps button horizontally.
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // I use weight to allow long addresses to wrap without squeezing the Maps button.
        Column(modifier = Modifier.weight(1f)) {

            // Identifies whether the address is a pickup or delivery location.
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = address,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
        }
        // Executes the navigation callback for the selected address.
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                // Provides a location-specific description for accessibility.
                contentDescription = "Open $label in Maps",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// This function displays the labour assignment status independently of the shipment status.
@Composable
private fun LabourDetailsCard(
    booking: RecentBooking
) {
    // Determines the current labour state using the information stored in Room.
    val isCompleted = booking.labourCompletedAt != null
    val isAssigned = booking.acceptedByLabourerId != null
    val isCancelled = booking.status == BookingStatus.CANCELLED

    // I use a when expression to determine the appropriate labour status.
    // Completed labour takes priority over an assigned or cancelled state.
    val labourStatus = when {
        !booking.needsLabour -> "Not Required"
        isCompleted -> "Labour Completed"
        isCancelled -> "Cancelled"
        isAssigned -> "Labourer Assigned"

        // New labour assignments are not permitted once the shipment is in transit or delivered.
        booking.status == BookingStatus.IN_TRANSIT || booking.status == BookingStatus.DELIVERED -> "No Labourer Assigned"
        else -> "Awaiting Labourer"
    }

    // Provides additional information to help the user understand the current labour status.
    val description = when {
        !booking.needsLabour -> "The client did not request labour assistance."
        isCompleted -> "The assigned labourer has completed the job."
        isCancelled -> "Labour assistance is no longer required for this booking."
        isAssigned -> "A labourer has accepted the job."

        booking.status == BookingStatus.IN_TRANSIT || booking.status == BookingStatus.DELIVERED -> "The labour request is no longer available for acceptance."

        else -> "The job is available for labourers to accept."
    }

    // Changes the card's background colour depending on the labour status.
    val containerColor = when {
        !booking.needsLabour -> MaterialTheme.colorScheme.surfaceVariant
        isCompleted -> MaterialTheme.colorScheme.tertiaryContainer
        isCancelled -> MaterialTheme.colorScheme.errorContainer
        isAssigned -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    // I use the corresponding content colours to maintain contrast between the background, text and icons in both light and dark themes.
    val contentColor = when {
        !booking.needsLabour -> MaterialTheme.colorScheme.onSurfaceVariant
        isCompleted -> MaterialTheme.colorScheme.onTertiaryContainer
        isCancelled -> MaterialTheme.colorScheme.onErrorContainer
        isAssigned -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    // Applies the dynamically selected colours to the labour details card.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Selects an appropriate icon to visually represent the labour status.
            Icon(
                imageVector = when {
                    isCompleted -> Icons.Filled.CheckCircle
                    !booking.needsLabour || isCancelled -> Icons.Filled.Info
                    else -> Icons.Filled.PersonAdd
                },
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Allows the status and description to occupy the remaining space beside the icon.
            Column(modifier = Modifier.weight(1f)) {
                // Emphasises the current labour status using a semi-bold title.
                Text(
                    text = labourStatus,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

// This function displays the truck assigned to the booking through an accepted quote.
@Composable
private fun TruckAssignmentCard(
    booking: RecentBooking
) {
    // Uses the same container colour as the shipment route card for visual consistency.
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        // Groups the truck icon and assignment information horizontally.
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.LocalShipping,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // I use weight to give the assignment information the remaining space.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Assigned Truck",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Displays the assigned truck reference stored in the booking.
                // Provides a fallback if no truck has been assigned.
                Text(
                    text = booking.assignedTruckId ?: "Not assigned",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                // Explains how the truck was assigned to the booking.
                Text(
                    text = "Truck selected through the accepted quote.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// This function displays an error when the booking cannot be retrieved or accessed.
@Composable
private fun BookingDetailsError(
    message: String,
    modifier: Modifier = Modifier
) {
    // I centre the error content vertically and horizontally to make it clearly visible when booking details are unavailable.
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Uses the theme's error colour to visually indicate a problem.
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(56.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Provides a consistent heading for different booking errors.
        Text(
            text = "Booking Unavailable",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Displays the specific error message received from the UI state.
        // This allows the same composable to handle retrieval and permission errors.
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// This function opens driving directions from the user's current location to the selected pickup or delivery address.
private fun openInMaps(
    context: Context,
    address: String
) {
    // Encodes the address to safely handle spaces and special characters in the URL.
    val encodedAddress = Uri.encode(address)

    // Constructs a Google Maps URL with the selected address as the destination.
    // The driving mode requests road-based directions.
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1" + "&destination=$encodedAddress" + "&travelmode=driving")
    launchMapsIntent(context, uri)
}

// This function opens the complete shipment route from pickup to delivery.
private fun openFullRoute(
    context: Context,
    pickup: String,
    delivery: String
) {
    // Encodes both addresses before including them in the directions URL.
    val encodedPickup = Uri.encode(pickup)
    val encodedDelivery = Uri.encode(delivery)

    // Unlike openInMaps, I specify both the origin and destination so the user can view the entire planned shipment route.
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1" + "&origin=$encodedPickup" + "&destination=$encodedDelivery" + "&travelmode=driving")
    launchMapsIntent(context, uri)
}

// I reuse this function to launch Maps through an implicit Intent and avoid duplicating the Intent and error-handling logic.
private fun launchMapsIntent(
    context: Context,
    uri: Uri
) {
    // ACTION_VIEW allows Android to find a suitable application to open the URL.
    val intent = Intent(Intent.ACTION_VIEW, uri)

    try {
        // Opens Google Maps or another application capable of handling the URL.
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Prevents the application from crashing if no suitable application is available.
        // A Toast informs the user that the directions could not be opened.
        Toast.makeText(
            context,
            "Unable to open Maps",
            Toast.LENGTH_SHORT
        ).show()
    }
}
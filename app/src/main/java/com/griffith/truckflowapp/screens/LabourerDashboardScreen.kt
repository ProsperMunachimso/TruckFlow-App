package com.griffith.truckflowapp.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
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
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import com.griffith.truckflowapp.screens.components.BookingStatusChip
import com.griffith.truckflowapp.ui.theme.SuccessGreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// This screen is for displaying available labour jobs and managing
// the jobs accepted and completed by the logged-in labourer.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabourerDashboardScreen(
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit,
    userId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // I use a coroutine scope to perform database operations without blocking the UI.
    val scope = rememberCoroutineScope()

    // Stores the currently selected tab.
    var selectedTab by remember { mutableStateOf(0) }

    // Stores any errors that occur when accepting or completing jobs.
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Prevents repeated actions while a job is being updated.
    var isProcessing by remember { mutableStateOf(false) }

    val repository = RepositoryProvider.bookings

    // Retrieves available labour jobs directly from Room.
    val availableJobsFlow = remember(repository) {
        repository.observeAvailableLabourJobs()
    }

    val availableJobs by availableJobsFlow
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Retrieves unfinished jobs belonging to the logged-in labourer.
    val acceptedJobsFlow = remember(repository, userId) {
        repository.observeAcceptedJobsFor(userId)
    }

    val acceptedJobs by acceptedJobsFlow
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Retrieves the labourer's completed job history.
    val completedJobsFlow = remember(repository, userId) {
        repository.observeCompletedJobsFor(userId)
    }

    val completedJobs by completedJobsFlow
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Combines accepted and completed jobs for the My Jobs tab.
    // I use distinctBy to prevent duplicate cards during database updates.
    val myJobs = remember(acceptedJobs, completedJobs) {
        (completedJobs + acceptedJobs).distinctBy { it.id }
    }

    // Assigns the selected job to the logged-in labourer.
    fun accept(booking: RecentBooking) {

        if (isProcessing || userId.isBlank()) return

        isProcessing = true
        errorMessage = null

        scope.launch {
            try {
                repository.assignLabourer(
                    bookingId = booking.id,
                    labourerId = userId
                )

                // Displays confirmation after the assignment is saved.
                Toast.makeText(
                    context,
                    "Job accepted",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unable to accept job"
            } finally {
                isProcessing = false
            }
        }
    }

    // Allows the assigned labourer to mark their job as completed.
    fun markComplete(booking: RecentBooking) {

        if (isProcessing || userId.isBlank()) return

        isProcessing = true
        errorMessage = null

        scope.launch {
            try {
                repository.markLabourCompleted(
                    bookingId = booking.id,
                    labourerId = userId
                )

                // Displays confirmation after the completion time is saved.
                Toast.makeText(
                    context,
                    "Job completed",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unable to complete job"
            } finally {
                isProcessing = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Labourer Dashboard") },

                // Displays the settings and logout actions in the top-right corner.
                actions = {
                    // Opens the shared appearance settings for the labourer.
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings"
                        )
                    }
                    // Clears the labourer's session and returns them to the login screen.
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout"
                        )
                    }
                },

                // Keeps the top bar consistent with the other dashboards.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            // I use tabs to separate available jobs from the labourer's own jobs.
            TabRow(selectedTabIndex = selectedTab) {

                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                        errorMessage = null
                    },
                    text = {
                        Text("Available (${availableJobs.size})")
                    }
                )

                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        errorMessage = null
                    },
                    text = {
                        Text("My Jobs (${myJobs.size})")
                    }
                )
            }

            // Displays an error message if a database operation fails.
            errorMessage?.let { message ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            // Displays available jobs when the first tab is selected.
            if (selectedTab == 0) {

                if (availableJobs.isEmpty()) {
                    EmptyLabourerState(
                        title = "You're all caught up",
                        subtitle = "New jobs appear here when clients request labour assistance."
                    )
                } else {

                    // I use LazyColumn to display job cards as they are needed.
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        // Uses the booking ID to identify each job in the list.
                        items(availableJobs, key = { it.id }) { booking ->
                            LabourJobCard(
                                booking = booking,
                                actionLabel = "Accept Job",
                                onAction = { accept(booking) },
                                isProcessing = isProcessing || userId.isBlank()
                            )
                        }
                    }
                }

            } else {

                // Displays the labourer's accepted and completed jobs.
                if (myJobs.isEmpty()) {
                    EmptyLabourerState(
                        title = "No jobs yet",
                        subtitle = "Accept an available job to see it here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        items(myJobs, key = { it.id }) { booking ->

                            // Completed and cancelled jobs cannot be completed again.
                            val canComplete =
                                booking.labourCompletedAt == null &&
                                        booking.status != BookingStatus.CANCELLED

                            LabourJobCard(
                                booking = booking,
                                actionLabel = if (canComplete) {
                                    "Mark Complete"
                                } else {
                                    null
                                },
                                onAction = if (canComplete) {
                                    { markComplete(booking) }
                                } else {
                                    null
                                },
                                isProcessing = isProcessing || userId.isBlank()
                            )
                        }
                    }
                }
            }
        }
    }
}

// This function displays a message when the selected tab contains no jobs.
// I reuse it for both the Available and My Jobs tabs.
@Composable
private fun EmptyLabourerState(
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.AssignmentTurnedIn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// This function displays the details and current labour status of a job.
// I reuse the same card for available, accepted and completed jobs.
@Composable
private fun LabourJobCard(
    booking: RecentBooking,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    isProcessing: Boolean
) {
    // Determines the labour assignment status independently of the shipment status.
    val isCompleted = booking.labourCompletedAt != null
    val isAccepted = booking.acceptedByLabourerId != null
    val isCancelled = booking.status == BookingStatus.CANCELLED

    // Displays a heading based on the current labour status.
    val labourStatus = when {
        isCompleted -> "Completed"
        isCancelled -> "Cancelled"
        isAccepted -> "Job Accepted"
        else -> "Labour Needed"
    }

    // Changes the icon colour depending on the labour status.
    val statusColor = when {
        isCompleted -> SuccessGreen
        isCancelled -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Displays the labour status alongside the shipment status.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                // I use weight to prevent the heading from squeezing the status chip.
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCompleted) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.PersonAdd
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = labourStatus,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Displays the shipment status using the shared status component.
                BookingStatusChip(status = booking.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Displays the booking reference.
            Text(
                text = booking.id,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Displays the pickup and delivery locations.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${booking.pickup} → ${booking.delivery}",
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Displays the scheduled pickup date.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = booking.pickupDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Only displays an action when the job can be accepted or completed.
            if (actionLabel != null && onAction != null) {

                Spacer(modifier = Modifier.height(10.dp))

                // Disables the button while a database operation is running.
                Button(
                    onClick = onAction,
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
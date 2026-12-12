package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import kotlinx.coroutines.flow.Flow

// This interface defines the operations used to manage bookings.
// I use an interface so the storage implementation can change without having to modify the UI.
interface BookingRepository {

    // Observes bookings and allows the UI to update when data changes.
    fun observeBookings(): Flow<List<RecentBooking>>

    // Called when the user shakes the device to refresh bookings.
    // Room already provides live updates, so no manual refresh is needed.
    // This method can also support future backend integration.

    // Observes bookings belonging to a specific client.
    fun observeBookingsByClient(clientId: String): Flow<List<RecentBooking>>
    // Retrieves bookings assigned to a specific truck owner.
    fun observeAssignmentsForOwner(ownerId: String): Flow<List<RecentBooking>>

    // Observes an individual booking to retrieve its current shipment status.
    fun observeBookingById(bookingId: String): Flow<RecentBooking?>

    // Retrieves available jobs that require labour and have not been accepted.
    fun observeAvailableLabourJobs(): Flow<List<RecentBooking>>

    // Retrieves unfinished jobs accepted by a specific labourer.
    fun observeAcceptedJobsFor(labourerId: String): Flow<List<RecentBooking>>

    // Retrieves jobs completed by a specific labourer.
    fun observeCompletedJobsFor(labourerId: String): Flow<List<RecentBooking>>

    suspend fun refresh()

    // Adds a new booking using the details entered by the client.
    suspend fun addBooking(booking: RecentBooking)

    // Assigns a labourer to a booking without changing its shipment status.
    // I pass the labourer's ID to associate the job with their account.
    suspend fun assignLabourer(
        bookingId: String,
        labourerId: String
    )

    // Allows the assigned labourer to mark their job as completed.
    suspend fun markLabourCompleted(
        bookingId: String,
        labourerId: String
    )

    // Allows the assigned truck owner to update the shipment status.
    // I pass the owner's ID to validate booking ownership.
    suspend fun updateShipmentStatus(
        bookingId: String,
        newStatus: BookingStatus,
        ownerId: String
    )
}
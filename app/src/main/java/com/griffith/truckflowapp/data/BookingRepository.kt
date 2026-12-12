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
    suspend fun refresh()

    // Adds a new booking using the details entered by the client.
    suspend fun addBooking(booking: RecentBooking)

    // Updates the booking status to CONFIRMED and removes
    // the labour requirement when a labourer accepts the job.
    suspend fun acceptLabourJob(bookingId: String)

    // Allows the assigned truck owner to update the shipment status.
    // I pass the owner's ID to validate booking ownership.
    suspend fun updateShipmentStatus(
        bookingId: String,
        newStatus: BookingStatus,
        ownerId: String
    )
}
package com.griffith.truckflowapp.data

import androidx.room.withTransaction
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.RecentBooking
import kotlinx.coroutines.flow.Flow

// This class implements the BookingRepository interface using Room.
// I use BookingDao to manage bookings in the local database.
class RoomBookingRepository(
    private val dao: BookingDao,
    private val db: TruckFlowDatabase
) : BookingRepository {

    // Observes all bookings and automatically updates the UI when data changes.
    override fun observeBookings(): Flow<List<RecentBooking>> = dao.observeAll()

    // I use the filtered DAO query to retrieve only the client's own bookings.
    override fun observeBookingsByClient(clientId: String): Flow<List<RecentBooking>> = dao.observeByClient(clientId)

    // Retrieves bookings assigned to the logged-in truck owner.
    override fun observeAssignmentsForOwner(ownerId: String): Flow<List<RecentBooking>> = dao.observeAssignmentsForOwner(ownerId)

    // Retrieves live booking updates from the Room database for shipment tracking.
    override fun observeBookingById(bookingId: String): Flow<RecentBooking?> = dao.observeById(bookingId)

    override suspend fun refresh() {
        // Room automatically provides updated data when the database changes.
        // I kept this for future backend integration.
    }

    // Stores a new booking in the local database.
    override suspend fun addBooking(booking: RecentBooking) {
        dao.insert(booking)
    }

    // Updates the booking when a labourer accepts a job.
    override suspend fun acceptLabourJob(bookingId: String) {

        // Retrieves the selected booking or exits if it does not exist.
        val booking = dao.findById(bookingId) ?: return

        // Removes the labour requirement and changes the booking status to confirmed.
        dao.update(booking.copy(needsLabour = false))
    }

    // This function allows the assigned truck owner to update the shipment status.
    override suspend fun updateShipmentStatus(
        bookingId: String,
        newStatus: BookingStatus,
        ownerId: String
    ) {
        // I use a transaction to keep validation and shipment updates atomic.
        db.withTransaction {
            // Retrieves the booking or throws an exception if it does not exist.
            val booking = dao.findById(bookingId) ?: throw IllegalStateException("Booking not found")

            // Ensures only the assigned truck owner can update the shipment.
            if (ownerId.isBlank() || booking.assignedOwnerId != ownerId) {
                throw IllegalStateException("You are not the assigned owner")
            }

            // Checks whether the requested shipment status transition is valid.
            // This prevents owners from skipping or reversing shipment stages.
            val valid = when (booking.status) {
                BookingStatus.CONFIRMED -> newStatus == BookingStatus.IN_TRANSIT
                BookingStatus.IN_TRANSIT -> newStatus == BookingStatus.DELIVERED
                else -> false
            }
            // Prevents invalid shipment status changes.
            if (!valid) {
                throw IllegalStateException(
                    "Cannot move from ${booking.status.label} to ${newStatus.label}"
                )
            }
            // Updates the shipment status while preserving the other booking details.
            dao.update(booking.copy(status = newStatus))
        }
    }
}
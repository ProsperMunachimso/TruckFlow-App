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

    // Retrieves available jobs that require labour and have not been accepted.
    override fun observeAvailableLabourJobs(): Flow<List<RecentBooking>> =
        dao.observeAvailableLabourJobs()

    // Retrieves unfinished jobs accepted by the logged-in labourer.
    override fun observeAcceptedJobsFor(labourerId: String): Flow<List<RecentBooking>> = dao.observeAcceptedJobsFor(labourerId)

    // Retrieves the labourer's completed job history.
    override fun observeCompletedJobsFor(labourerId: String): Flow<List<RecentBooking>> = dao.observeCompletedJobsFor(labourerId)

    override suspend fun refresh() {
        // Room automatically provides updated data when the database changes.
        // I kept this for future backend integration.
    }

    // Stores a new booking in the local database.
    override suspend fun addBooking(booking: RecentBooking) {
        dao.insert(booking)
    }

    // This function assigns a labourer to a booking without changing its shipment status.
    override suspend fun assignLabourer(
        bookingId: String,
        labourerId: String
    ) {
        // I use a transaction to prevent multiple labourers from accepting the same job.
        db.withTransaction {
            // Ensures a labourer ID has been provided.
            if (labourerId.isBlank()) {
                throw IllegalStateException("Invalid labourer account")
            }
            // Retrieves the selected booking.
            val booking = dao.findById(bookingId) ?: throw IllegalStateException("Booking not found")

            // Checks whether the client requested labour assistance.
            if (!booking.needsLabour) {
                throw IllegalStateException("This booking does not require labour")
            }

            // Prevents a job from being accepted more than once.
            if (booking.acceptedByLabourerId != null) {
                throw IllegalStateException("Job has already been accepted")
            }

            // Only pending and confirmed bookings can receive labour assignments.
            if (booking.status != BookingStatus.PENDING &&
                booking.status != BookingStatus.CONFIRMED
            ) {
                throw IllegalStateException("Booking is no longer available")
            }
            // Stores the assigned labourer's ID while preserving the original labour requirement.
            // The shipment status remains unchanged.
            dao.update(
                booking.copy(acceptedByLabourerId = labourerId)
            )
        }
    }

    // This function allows the assigned labourer to mark their job as completed.
    override suspend fun markLabourCompleted(
        bookingId: String,
        labourerId: String
    ) {
        // Keeps the validation and completion update within the same transaction.
        db.withTransaction {
            // Retrieves the booking or throws an exception if it does not exist.
            val booking = dao.findById(bookingId) ?: throw IllegalStateException("Booking not found")

            // Ensures only the assigned labourer can complete the job.
            if (labourerId.isBlank() ||
                booking.acceptedByLabourerId != labourerId
            ) {
                throw IllegalStateException("You did not accept this job")
            }
            // Prevents cancelled bookings from being marked as completed.
            if (booking.status == BookingStatus.CANCELLED) {
                throw IllegalStateException("This booking has been cancelled")
            }
            // Prevents the same job from being completed more than once.
            if (booking.labourCompletedAt != null) {
                throw IllegalStateException("Job already marked complete")
            }
            // Records the completion time while preserving the other booking details.
            dao.update(
                booking.copy(
                    labourCompletedAt = System.currentTimeMillis()
                )
            )
        }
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
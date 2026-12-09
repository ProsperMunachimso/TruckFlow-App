package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.RecentBooking
import kotlinx.coroutines.flow.Flow

// This class implements the BookingRepository interface using Room.
// I use BookingDao to manage bookings in the local database.
class RoomBookingRepository(
    private val dao: BookingDao
) : BookingRepository {

    // Observes all bookings and automatically updates the UI when data changes.
    override fun observeBookings(): Flow<List<RecentBooking>> = dao.observeAll()

    // I use the filtered DAO query to retrieve only the client's own bookings.
    override fun observeBookingsByClient(clientId: String): Flow<List<RecentBooking>> = dao.observeByClient(clientId)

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
}
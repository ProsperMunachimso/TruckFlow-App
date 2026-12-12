package com.griffith.truckflowapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.griffith.truckflowapp.model.RecentBooking
import kotlinx.coroutines.flow.Flow

// This interface defines the operations used to access and manage bookings in the Room database.
// Room automatically generates the implementation of these methods.
@Dao
interface BookingDao {

    // Retrieves all bookings with the most recently inserted booking first.
    // I use Flow so the UI automatically updates when bookings change.
    @Query("SELECT * FROM bookings ORDER BY rowid DESC")
    fun observeAll(): Flow<List<RecentBooking>>

    // Retrieves only the bookings created by the specified client.
    // Room automatically emits updated results when their bookings change.
    @Query("SELECT * FROM bookings WHERE clientId = :clientId ORDER BY rowid DESC")
    fun observeByClient(clientId: String): Flow<List<RecentBooking>>

    // Retrieves a specific booking using its ID.
    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): RecentBooking?

    // Observes a specific booking using its ID.
    // I use Flow so the tracking screen automatically receives shipment status updates.
    @Query("SELECT * FROM bookings WHERE id = :bookingId LIMIT 1")
    fun observeById(bookingId: String): Flow<RecentBooking?>

    // Inserts a booking or replaces an existing booking with the same ID.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(booking: RecentBooking)

    // Inserts multiple bookings into the database at once.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bookings: List<RecentBooking>)

    // Updates an existing booking in the database.
    @Update
    suspend fun update(booking: RecentBooking)

    // Removes a specific booking from the database.
    @Delete
    suspend fun delete(booking: RecentBooking)

    // Removes all bookings from the bookings table.
    @Query("DELETE FROM bookings")
    suspend fun clear()

    // Returns the total number of bookings stored in the database.
    @Query("SELECT COUNT(*) FROM bookings")
    suspend fun count(): Int

    // Retrieves bookings assigned to the logged-in truck owner.
    // I use Flow so the owner's assigned bookings automatically update whenever their shipment status changes.
    @Query(""" SELECT * FROM bookings
    WHERE assignedOwnerId = :ownerId
      AND status IN ('CONFIRMED', 'IN_TRANSIT', 'DELIVERED')
    ORDER BY rowid DESC """)
    fun observeAssignmentsForOwner(ownerId: String): Flow<List<RecentBooking>>

    // Retrieves available jobs that require labour and have not been accepted.
    // Only pending and confirmed bookings are available for labourers.
    @Query(""" SELECT * FROM bookings
    WHERE needsLabour = 1
      AND acceptedByLabourerId IS NULL
      AND status IN ('PENDING', 'CONFIRMED')
    ORDER BY rowid DESC """)
    fun observeAvailableLabourJobs(): Flow<List<RecentBooking>>

    // Retrieves jobs accepted by the logged-in labourer that have not been completed.
    @Query(""" SELECT * FROM bookings
    WHERE acceptedByLabourerId = :labourerId
      AND labourCompletedAt IS NULL
    ORDER BY rowid DESC """)
    fun observeAcceptedJobsFor(labourerId: String): Flow<List<RecentBooking>>

    // Retrieves jobs completed by the logged-in labourer.
    // I display the most recently completed jobs first.
    @Query(""" SELECT * FROM bookings
    WHERE acceptedByLabourerId = :labourerId
      AND labourCompletedAt IS NOT NULL
    ORDER BY labourCompletedAt DESC """)
    fun observeCompletedJobsFor(labourerId: String): Flow<List<RecentBooking>>
}
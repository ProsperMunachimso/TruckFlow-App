package com.griffith.truckflowapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.griffith.truckflowapp.model.Quote
import com.griffith.truckflowapp.model.QuoteStatus
import kotlinx.coroutines.flow.Flow

// This interface defines the database operations for managing quotes.
@Dao
interface QuoteDao {

    // Retrieves all quotes for a booking, ordered from the lowest price.
    @Query("SELECT * FROM quotes WHERE bookingId = :bookingId ORDER BY totalCents ASC")
    fun observeByBooking(bookingId: String): Flow<List<Quote>>

    // Retrieves quotes submitted by a specific truck owner.
    @Query("SELECT * FROM quotes WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    fun observeByOwner(ownerId: String): Flow<List<Quote>>

    // Retrieves a specific quote using its ID.
    @Query("SELECT * FROM quotes WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): Quote?

    // I use this to check whether the owner already has a pending quote for the booking before submitting or revising it.
    @Query("""SELECT * FROM quotes WHERE bookingId = :bookingId AND ownerId = :ownerId AND status = 'PENDING' LIMIT 1 """)
    suspend fun findPendingByBookingAndOwner(
        bookingId: String,
        ownerId: String
    ): Quote?

    // Retrieves an owner's existing quote for a booking regardless of its status.
    @Query("SELECT * FROM quotes WHERE bookingId = :bookingId AND ownerId = :ownerId LIMIT 1")
    suspend fun findByBookingAndOwner(
        bookingId: String,
        ownerId: String
    ): Quote?

    // Inserts a new quote and prevents existing quotes from being overwritten.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(quote: Quote)

    // Updates the details of an existing quote.
    @Update
    suspend fun update(quote: Quote)

    // Updates the status without changing the other quote details.
    @Query("UPDATE quotes SET status = :status WHERE id = :quoteId")
    suspend fun updateStatus(quoteId: String, status: QuoteStatus)

    // Counts the pending quotes belonging to a specific truck owner.
    @Query("SELECT COUNT(*) FROM quotes WHERE ownerId = :ownerId AND status = 'PENDING'")
    fun countPendingByOwner(ownerId: String): Flow<Int>

    // Closes all other pending quotes when the client accepts a quote.
    // I preserve rejected and withdrawn quotes to retain their previous status.
    @Query(""" UPDATE quotes SET status = 'CLOSED' WHERE bookingId = :bookingId AND id != :acceptedQuoteId AND status = 'PENDING' """)
    suspend fun closeCompetitors(
        bookingId: String,
        acceptedQuoteId: String
    )

    // Retrieves the accepted quote for a booking.
    @Query("SELECT * FROM quotes WHERE bookingId = :bookingId AND status = 'ACCEPTED' LIMIT 1")
    suspend fun findAcceptedByBooking(bookingId: String): Quote?
}
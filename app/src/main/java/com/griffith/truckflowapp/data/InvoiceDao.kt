package com.griffith.truckflowapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.griffith.truckflowapp.model.Invoice
import com.griffith.truckflowapp.model.InvoiceStatus
import kotlinx.coroutines.flow.Flow

// This interface defines the database operations for invoices.
// I use Flow to automatically update the UI when invoice records change.
@Dao
interface InvoiceDao {

    // Retrieves invoices belonging to a specific client, with the most recently issued invoices displayed first.
    @Query("SELECT * FROM invoices WHERE clientId = :clientId ORDER BY issueDate DESC")
    fun observeByClient(clientId: String): Flow<List<Invoice>>

    // Retrieves invoices belonging to a specific truck owner.
    @Query("SELECT * FROM invoices WHERE ownerId = :ownerId ORDER BY issueDate DESC")
    fun observeByOwner(ownerId: String): Flow<List<Invoice>>

    // Retrieves an individual invoice using its ID.
    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): Invoice?

    // Retrieves the invoice associated with a particular booking.
    // I also use this to check whether an invoice already exists.
    @Query("SELECT * FROM invoices WHERE bookingId = :bookingId LIMIT 1")
    suspend fun findByBooking(bookingId: String): Invoice?

    // Retrieves bookings assigned to the owner that are awaiting an invoice.
    // Only confirmed, in-transit and delivered bookings are eligible.
    // Bookings that already have an invoice are excluded.
    @Query("""
        SELECT * FROM bookings
        WHERE assignedOwnerId = :ownerId
          AND status IN ('CONFIRMED', 'IN_TRANSIT', 'DELIVERED')
          AND id NOT IN (SELECT bookingId FROM invoices)
        ORDER BY rowid DESC
    """)
    fun observeBookingsAwaitingInvoice(ownerId: String): Flow<List<com.griffith.truckflowapp.model.RecentBooking>>

    // Inserts a new invoice into the database.
    // I use ABORT to prevent existing invoices from being overwritten
    // when a primary key or unique index conflict occurs.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(invoice: Invoice)

    // Updates the total amount paid and the invoice's payment status.
    // Both values are updated together after a payment is recorded.
    @Query("UPDATE invoices SET paidCents = :paidCents, status = :status WHERE id = :id")
    suspend fun updatePaymentStatus(
        id: String,
        paidCents: Long,
        status: InvoiceStatus
    )

    // Calculates the client's total outstanding balance by subtracting
    // the amount already paid from the total invoice amount.
    // I use COALESCE to return zero when there are no matching invoices.
    @Query("SELECT COALESCE(SUM(totalCents - paidCents), 0) FROM invoices WHERE clientId = :clientId AND status != 'PAID'")
    fun observeOutstandingForClient(clientId: String): Flow<Long>

    // Calculates the total amount the client has paid across all invoices.
    // This will be used to display the client's actual spending.
    @Query("SELECT COALESCE(SUM(paidCents), 0) FROM invoices WHERE clientId = :clientId")
    fun observeTotalPaidForClient(clientId: String): Flow<Long>

    // Calculates the total outstanding amount owed to a truck owner.
    // Fully paid invoices are excluded from this calculation.
    @Query("SELECT COALESCE(SUM(totalCents - paidCents), 0) FROM invoices WHERE ownerId = :ownerId AND status != 'PAID'")
    fun observeOutstandingForOwner(ownerId: String): Flow<Long>
}
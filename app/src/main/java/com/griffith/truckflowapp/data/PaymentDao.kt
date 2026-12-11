package com.griffith.truckflowapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.griffith.truckflowapp.model.Payment
import kotlinx.coroutines.flow.Flow

// This interface defines the database operations for payment records.
// It allows me to retrieve payment history and calculate payment totals.
@Dao
interface PaymentDao {

    // Retrieves all payments associated with a particular invoice.
    // I display the most recent payments first.
    @Query("SELECT * FROM payments WHERE invoiceId = :invoiceId ORDER BY paidAt DESC")
    fun observeByInvoice(invoiceId: String): Flow<List<Payment>>

    // Calculates the total amount paid towards an invoice.
    // Returns zero if no payments have been recorded.
    @Query("SELECT COALESCE(SUM(amountCents), 0) FROM payments WHERE invoiceId = :invoiceId")
    suspend fun sumForInvoice(invoiceId: String): Long

    // Inserts a new payment without replacing an existing payment record.
    // I use ABORT to prevent duplicate payment IDs from being inserted.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: Payment)

    // Calculates the revenue received by a specific truck owner from a given starting date.
    // I join the payments and invoices tables using the invoice ID
    // to ensure only payments belonging to that owner are included.
    // This will replace the hardcoded monthly revenue on the owner dashboard.
    @Query("""
        SELECT COALESCE(SUM(p.amountCents), 0) FROM payments p
        INNER JOIN invoices i ON i.id = p.invoiceId
        WHERE i.ownerId = :ownerId AND p.paidAt >= :sinceMillis
    """)
    fun observeRevenueForOwnerSince(
        ownerId: String,
        sinceMillis: Long
    ): Flow<Long>
}
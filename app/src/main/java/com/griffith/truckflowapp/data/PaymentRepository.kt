package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.Payment
import kotlinx.coroutines.flow.Flow

// This interface defines the operations for managing payment records.
// I use it to separate payment management from the UI and database implementation.
interface PaymentRepository {

    // Observes all payments recorded against a specific invoice.
    fun observeByInvoice(invoiceId: String): Flow<List<Payment>>

    // Observes the revenue received by a truck owner from a given date.
    // I use this to calculate the owner's monthly revenue.
    fun observeRevenueForOwnerSince(
        ownerId: String,
        sinceMillis: Long
    ): Flow<Long>

    // Records a payment and updates the associated invoice balance and status.
    suspend fun recordPayment(payment: Payment)
}
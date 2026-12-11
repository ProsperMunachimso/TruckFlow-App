package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.Invoice
import com.griffith.truckflowapp.model.RecentBooking
import kotlinx.coroutines.flow.Flow

// This interface defines the operations for managing invoices.
// I use a repository to separate invoice management from the UI
// and the underlying Room database implementation.
interface InvoiceRepository {

    // Observes all invoices belonging to the logged-in client.
    fun observeByClient(clientId: String): Flow<List<Invoice>>

    // Observes all invoices belonging to the logged-in truck owner.
    fun observeByOwner(ownerId: String): Flow<List<Invoice>>

    // Retrieves the owner's eligible bookings that do not yet have an invoice.
    fun observeBookingsAwaitingInvoice(ownerId: String): Flow<List<RecentBooking>>

    // Retrieves a specific invoice using its unique ID.
    suspend fun findById(id: String): Invoice?

    // Generates an invoice using the accepted quote for a booking.
    // The owner ID will be used to verify ownership before generation.
    suspend fun generateInvoice(bookingId: String, ownerId: String): Invoice

    // Observes the total outstanding balance owed by the client.
    fun observeOutstandingForClient(clientId: String): Flow<Long>

    // Observes the total amount the client has paid across their invoices.
    fun observeTotalPaidForClient(clientId: String): Flow<Long>

    // Observes the total outstanding balance owed to the truck owner.
    fun observeOutstandingForOwner(ownerId: String): Flow<Long>
}
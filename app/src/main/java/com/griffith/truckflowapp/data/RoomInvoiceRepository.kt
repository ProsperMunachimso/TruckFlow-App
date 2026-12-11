package com.griffith.truckflowapp.data

import androidx.room.withTransaction
import com.griffith.truckflowapp.model.BookingStatus
import com.griffith.truckflowapp.model.Invoice
import com.griffith.truckflowapp.model.InvoiceStatus
import com.griffith.truckflowapp.model.RecentBooking
import kotlinx.coroutines.flow.Flow

// This class implements InvoiceRepository using the Room database.
// It handles invoice generation, retrieval and financial calculations.
class RoomInvoiceRepository(
    private val invoiceDao: InvoiceDao,
    private val bookingDao: BookingDao,
    private val quoteDao: QuoteDao,
    private val db: TruckFlowDatabase
) : InvoiceRepository {

    // Retrieves invoices belonging to a specific client.
    override fun observeByClient(clientId: String) =
        invoiceDao.observeByClient(clientId)

    // Retrieves invoices belonging to a specific truck owner.
    override fun observeByOwner(ownerId: String) =
        invoiceDao.observeByOwner(ownerId)

    // Retrieves bookings that are eligible for invoice generation.
    override fun observeBookingsAwaitingInvoice(ownerId: String) =
        invoiceDao.observeBookingsAwaitingInvoice(ownerId)

    // Retrieves an individual invoice using its ID.
    override suspend fun findById(id: String) =
        invoiceDao.findById(id)

    // Retrieves the total outstanding balance owed by the client.
    override fun observeOutstandingForClient(clientId: String) =
        invoiceDao.observeOutstandingForClient(clientId)

    // Retrieves the total amount the client has paid.
    override fun observeTotalPaidForClient(clientId: String) =
        invoiceDao.observeTotalPaidForClient(clientId)

    // Retrieves the total outstanding amount owed to the truck owner.
    override fun observeOutstandingForOwner(ownerId: String) =
        invoiceDao.observeOutstandingForOwner(ownerId)

    // This function generates an invoice using the accepted quote associated with a booking.
    override suspend fun generateInvoice(
        bookingId: String,
        ownerId: String
    ): Invoice {
        // I use a transaction to keep the validation and invoice insertion together as a single database operation.
        return db.withTransaction {

            // Prevents multiple invoices from being generated for one booking.
            if (invoiceDao.findByBooking(bookingId) != null) {
                throw IllegalStateException("Invoice already exists for this booking")
            }

            // Retrieves the booking associated with the invoice.
            val booking = bookingDao.findById(bookingId)
                ?: throw IllegalStateException("Booking not found")

            // Ensures that only the assigned truck owner can generate an invoice for this booking.
            if (booking.assignedOwnerId != ownerId) {
                throw IllegalStateException("You are not the assigned owner for this booking")
            }

            // I only allow invoice generation after a booking has been confirmed.
            // In-transit and delivered bookings are also eligible.
            if (booking.status != BookingStatus.CONFIRMED &&
                booking.status != BookingStatus.IN_TRANSIT &&
                booking.status != BookingStatus.DELIVERED
            ) {
                throw IllegalStateException("Booking is not yet confirmed")
            }
            // Retrieves the quote that was accepted by the client.
            // The invoice will use the prices agreed during negotiation.
            val quote = booking.acceptedQuoteId?.let { quoteDao.findById(it) }
                ?: throw IllegalStateException("No accepted quote found for this booking")
            // I use the current time as the invoice issue date.
            val now = System.currentTimeMillis()
            // Sets the payment deadline to 30 days after the issue date.
            val dueDate = now + 30L * 24 * 60 * 60 * 1000

            // Creates the invoice using the booking and accepted quote details.
            val invoice = Invoice(
                id = IdGenerator.newInvoiceId(),
                // I use the last six characters of the booking ID to create a readable invoice number.
                invoiceNumber = "INV-${bookingId.takeLast(6).uppercase()}",
                bookingId = bookingId,
                acceptedQuoteId = quote.id,
                // Identifies the client, owner and assigned truck.
                clientId = booking.clientId,
                ownerId = ownerId,
                truckId = quote.truckId,

                // I copy the agreed costs from the accepted quote so the invoice retains the original prices.
                transportCents = quote.transportCents,
                labourCents = quote.labourCents,
                additionalCents = quote.additionalCents,
                totalCents = quote.totalCents,
                issueDate = now,
                dueDate = dueDate,

                // Every newly generated invoice starts as unpaid with no payments recorded against it.
                status = InvoiceStatus.UNPAID,
                paidCents = 0L
            )
            // Saves the generated invoice in Room.
            invoiceDao.insert(invoice)

            // Returns the newly created invoice.
            invoice
        }
    }
}
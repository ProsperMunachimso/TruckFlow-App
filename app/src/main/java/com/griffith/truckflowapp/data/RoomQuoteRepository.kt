package com.griffith.truckflowapp.data

import com.griffith.truckflowapp.model.Quote
import com.griffith.truckflowapp.model.QuoteStatus
import kotlinx.coroutines.flow.Flow

// This class implements QuoteRepository using Room.
// I validate truck ownership and availability before saving quotes.
class RoomQuoteRepository(
    private val quoteDao: QuoteDao,
    private val truckDao: TruckDao
) : QuoteRepository {

    // Retrieves all quotes associated with a booking.
    override fun observeByBooking(bookingId: String): Flow<List<Quote>> =
        quoteDao.observeByBooking(bookingId)

    // Retrieves quotes belonging to the specified truck owner.
    override fun observeByOwner(ownerId: String): Flow<List<Quote>> =
        quoteDao.observeByOwner(ownerId)

    // Observes the number of pending quotes submitted by the owner.
    override fun countPendingByOwner(ownerId: String): Flow<Int> =
        quoteDao.countPendingByOwner(ownerId)

    // Retrieves an existing pending quote for the booking and owner.
    override suspend fun findPendingQuote(
        bookingId: String,
        ownerId: String
    ): Quote? =
        quoteDao.findPendingByBookingAndOwner(bookingId, ownerId)

    // This function handles both new quotes and quote revisions.
    override suspend fun submitQuote(quote: Quote) {

        // Retrieves the selected truck from the database.
        val truck = truckDao.findById(quote.truckId)
            ?: throw IllegalStateException("Truck not found")

        // Ensures the selected truck belongs to the owner submitting the quote.
        if (truck.ownerId != quote.ownerId) {
            throw IllegalStateException("Truck does not belong to this owner")
        }

        // Prevents unavailable trucks from being offered.
        if (!truck.isAvailable) {
            throw IllegalStateException("Truck is not available")
        }

        // I check whether the owner already has a pending quote for this booking.
        val existing = quoteDao.findPendingByBookingAndOwner(
            quote.bookingId,
            quote.ownerId
        )

        if (existing != null) {
            // Prevents changes to accepted or closed quotes.
            if (existing.status == QuoteStatus.ACCEPTED ||
                existing.status == QuoteStatus.CLOSED
            ) {
                throw IllegalStateException(
                    "Cannot resubmit a ${existing.status.name.lowercase()} quote"
                )
            }
            // I update the existing quote instead of creating a duplicate.
            quoteDao.update(
                existing.copy(
                    truckId = quote.truckId,
                    transportCents = quote.transportCents,
                    labourCents = quote.labourCents,
                    additionalCents = quote.additionalCents,
                    totalCents = quote.totalCents,
                    notes = quote.notes,

                    // Returns rejected or withdrawn quotes to pending so the client can review them again.
                    status = QuoteStatus.PENDING
                )
            )
        } else {
            // Creates a new quote if the owner has not quoted before.
            quoteDao.insert(quote)
        }
    }

    // Allows a truck owner to withdraw a pending quote.
    override suspend fun withdrawQuote(quoteId: String) {
        val existing = quoteDao.findById(quoteId) ?: return

        // Prevents quotes that are no longer pending from being withdrawn.
        if (existing.status != QuoteStatus.PENDING) {
            throw IllegalStateException("Only pending quotes can be withdrawn")
        }

        quoteDao.updateStatus(quoteId, QuoteStatus.WITHDRAWN)
    }

    // To implement quote acceptance and truck assignment.
    override suspend fun acceptQuote(quoteId: String, clientId: String) {
        throw NotImplementedError("acceptQuote lands in Session 6")
    }

    // To implement quote rejection.
    override suspend fun rejectQuote(quoteId: String) {
        throw NotImplementedError("rejectQuote lands in Session 6")
    }
}